package com.example.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

data class DecodedAudio(
    val title: String,
    val left: FloatArray,
    val right: FloatArray,
    val durationMs: Long
)

data class OfflineImportedAudio(
    val title: String,
    val localFile: File,
    val decoded: DecodedAudio
)

object AudioDecoder {
    private const val TARGET_RATE = SynthGenerators.SAMPLE_RATE
    // Cap decoded PCM at 240 seconds (4 minutes) per track for safe RAM across all phones
    private const val MAX_OUTPUT_FRAMES = TARGET_RATE * 240

    private fun offlineDir(context: Context): File {
        return File(context.filesDir, "offline_tracks").apply { mkdirs() }
    }

    fun deleteOfflineTrackFile(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                uri.path?.let { path ->
                    val f = File(path)
                    if (f.exists() && f.parentFile?.name == "offline_tracks") {
                        f.delete()
                    }
                }
            }
        }
    }

    fun clearAllOfflineTracks(context: Context) {
        runCatching {
            offlineDir(context).listFiles()?.forEach { it.delete() }
        }
    }

    fun resolveQuickMetadata(context: Context, uri: Uri): Pair<String, Long> {
        val (title, _) = resolveFileNameAndExt(context, uri)
        val durationMs = runCatching {
            val mmr = android.media.MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            } finally {
                runCatching { mmr.release() }
            }
        }.getOrNull()?.takeIf { it > 0L } ?: 180_000L
        return title to durationMs
    }

    suspend fun copyUriInBackground(context: Context, uri: Uri, trackId: String): File? = withContext(Dispatchers.IO) {
        val (_, ext) = resolveFileNameAndExt(context, uri)
        val localFile = File(offlineDir(context), "${trackId}.$ext")
        if (copyUriToFile(context, uri, localFile) && localFile.exists() && localFile.length() > 0L) {
            localFile
        } else {
            localFile.delete()
            null
        }
    }

    suspend fun importAndDecodeUri(
        context: Context,
        uri: Uri,
        trackId: String
    ): OfflineImportedAudio = withContext(Dispatchers.IO) {
        val (title, ext) = resolveFileNameAndExt(context, uri)
        val localFile = File(offlineDir(context), "${trackId}.$ext")

        // Copy file locally so playback is 100% offline and survives reboot/SAF permission expiry
        val copied = copyUriToFile(context, uri, localFile)
        if (!copied || !localFile.exists() || localFile.length() == 0L) {
            localFile.delete()
            // Fallback: try decoding directly from URI if stream copy failed
            val direct = decodeUri(context, uri, title)
            return@withContext OfflineImportedAudio(title = direct.title, localFile = localFile, decoded = direct)
        }

        val decoded = try {
            decodeFile(localFile, title)
        } catch (t: Throwable) {
            localFile.delete()
            throw t
        }
        OfflineImportedAudio(title = decoded.title, localFile = localFile, decoded = decoded)
    }

    suspend fun decodeUri(
        context: Context,
        uri: Uri,
        overrideTitle: String? = null
    ): DecodedAudio = withContext(Dispatchers.IO) {
        val displayName = overrideTitle ?: resolveFileNameAndExt(context, uri).first

        if (uri.scheme == "file" || uri.scheme.isNullOrBlank()) {
            val filePath = uri.path
            if (!filePath.isNullOrBlank()) {
                val file = File(filePath)
                if (file.exists() && file.length() > 0L) {
                    return@withContext decodeFile(file, displayName)
                }
            }
        }

        // Copy content:// URI into temp file first when possible for maximum OEM compatibility
        val ext = resolveFileNameAndExt(context, uri).second
        val tempFile = File(context.cacheDir, "tmp_decode_${System.nanoTime()}.$ext")
        try {
            if (copyUriToFile(context, uri, tempFile) && tempFile.length() > 0L) {
                return@withContext decodeFile(tempFile, displayName)
            }
        } finally {
            tempFile.delete()
        }

        // Direct FileDescriptor / Context URI fallback
        val extractor = MediaExtractor()
        try {
            val afd = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r") }.getOrNull()
            if (afd != null) {
                afd.use {
                    if (it.declaredLength < 0) {
                        extractor.setDataSource(it.fileDescriptor)
                    } else {
                        extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                }
            } else {
                extractor.setDataSource(context, uri, null)
            }
            decodeFromExtractor(extractor, displayName, rawWavBytes = null)
        } finally {
            runCatching { extractor.release() }
        }
    }

    fun decodeFile(file: File, displayName: String): DecodedAudio {
        require(file.exists() && file.length() > 0L) { "File audio tidak ditemukan atau kosong" }

        // Direct RIFF/WAV parser handles uncompressed WAV files (where MediaCodec audio/raw crashes)
        tryDecodeWavFile(file, displayName)?.let { return it }

        val extractor = MediaExtractor()
        try {
            FileInputStream(file).use { fis ->
                extractor.setDataSource(fis.fd)
            }
            return decodeFromExtractor(extractor, displayName, rawWavBytes = null)
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun decodeFromExtractor(
        extractor: MediaExtractor,
        displayName: String,
        rawWavBytes: ByteArray?
    ): DecodedAudio {
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        require(trackIndex >= 0 && format != null) { "Track audio tidak ditemukan di file ini" }

        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        var srcSampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        } else TARGET_RATE
        var srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        } else 2
        var pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }

        // If container reports raw PCM directly, read samples without creating a MediaCodec
        if (mime.equals("audio/raw", ignoreCase = true)) {
            val rawLeft = ArrayList<Float>(TARGET_RATE * 15)
            val rawRight = ArrayList<Float>(TARGET_RATE * 15)
            val buf = ByteBuffer.allocateDirect(64 * 1024)
            var srcFracPos = 0.0
            while (rawLeft.size < MAX_OUTPUT_FRAMES) {
                buf.clear()
                val read = extractor.readSampleData(buf, 0)
                if (read <= 0) break
                buf.limit(read)
                buf.position(0)
                srcFracPos = appendPcmSamples(
                    outBuf = buf,
                    byteLen = read,
                    srcSampleRate = srcSampleRate,
                    srcChannels = srcChannels,
                    pcmEncoding = pcmEncoding,
                    startPos = srcFracPos,
                    rawLeft = rawLeft,
                    rawRight = rawRight
                )
                if (!extractor.advance()) break
            }
            require(rawLeft.isNotEmpty()) { "Data audio PCM kosong" }
            val leftArr = rawLeft.toFloatArray()
            val rightArr = rawRight.toFloatArray()
            val durationMs = (leftArr.size.toLong() * 1000L) / TARGET_RATE
            return DecodedAudio(displayName, leftArr, rightArr, maxOf(durationMs, 1000L))
        }

        val codec = createDecoderForMime(mime)
        var started = false
        try {
            codec.configure(format, null, null, 0)
            codec.start()
            started = true

            val bufferInfo = MediaCodec.BufferInfo()
            val rawLeft = ArrayList<Float>(TARGET_RATE * 30)
            val rawRight = ArrayList<Float>(TARGET_RATE * 30)

            var inputDone = false
            var outputDone = false
            var idleCount = 0

            while (!outputDone && rawLeft.size < MAX_OUTPUT_FRAMES && idleCount < 600) {
                var didWork = false

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        didWork = true
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        didWork = true
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        didWork = true
                        val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (!isConfig && outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            appendPcmSamples(
                                outBuf = outBuf,
                                byteLen = bufferInfo.size,
                                srcSampleRate = srcSampleRate,
                                srcChannels = srcChannels,
                                pcmEncoding = pcmEncoding,
                                startPos = 0.0,
                                rawLeft = rawLeft,
                                rawRight = rawRight
                            )
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }

                if (didWork) {
                    idleCount = 0
                } else {
                    idleCount++
                }
            }

            require(rawLeft.isNotEmpty()) { "Format audio ($mime) tidak menghasilkan audio PCM" }

            val leftArr = rawLeft.toFloatArray()
            val rightArr = rawRight.toFloatArray()
            val durationMs = (leftArr.size.toLong() * 1000L) / TARGET_RATE
            return DecodedAudio(
                title = displayName,
                left = leftArr,
                right = rightArr,
                durationMs = maxOf(durationMs, 1000L)
            )
        } finally {
            if (started) runCatching { codec.stop() }
            runCatching { codec.release() }
        }
    }

    private fun createDecoderForMime(mime: String): MediaCodec {
        return try {
            MediaCodec.createDecoderByType(mime)
        } catch (primaryErr: Throwable) {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            val match = list.codecInfos.firstOrNull { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
            } ?: throw primaryErr
            MediaCodec.createByCodecName(match.name)
        }
    }

    private fun appendPcmSamples(
        outBuf: ByteBuffer,
        byteLen: Int,
        srcSampleRate: Int,
        srcChannels: Int,
        pcmEncoding: Int,
        startPos: Double,
        rawLeft: ArrayList<Float>,
        rawRight: ArrayList<Float>
    ): Double {
        val chCount = maxOf(1, srcChannels)
        val ratio = srcSampleRate.coerceAtLeast(8000).toDouble() / TARGET_RATE.toDouble()
        val leBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN)

        when (pcmEncoding) {
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val fBuf = leBuf.asFloatBuffer()
                val floats = FloatArray(fBuf.remaining())
                fBuf.get(floats)
                val totalSrcFrames = floats.size / chCount
                if (totalSrcFrames <= 0) return 0.0
                var pos = startPos
                while (pos < totalSrcFrames && rawLeft.size < MAX_OUTPUT_FRAMES) {
                    val idx0 = pos.toInt().coerceIn(0, totalSrcFrames - 1)
                    val idx1 = min(idx0 + 1, totalSrcFrames - 1)
                    val frac = (pos - idx0).toFloat()
                    val b0 = idx0 * chCount
                    val b1 = idx1 * chCount
                    val l = floats[b0] + (floats[b1] - floats[b0]) * frac
                    val r = if (chCount >= 2) floats[b0 + 1] + (floats[b1 + 1] - floats[b0 + 1]) * frac else l
                    rawLeft.add(l.coerceIn(-1f, 1f))
                    rawRight.add(r.coerceIn(-1f, 1f))
                    pos += ratio
                }
                return pos - totalSrcFrames
            }
            AudioFormat.ENCODING_PCM_8BIT -> {
                val bytes = ByteArray(byteLen)
                leBuf.get(bytes)
                val totalSrcFrames = bytes.size / chCount
                if (totalSrcFrames <= 0) return 0.0
                var pos = startPos
                while (pos < totalSrcFrames && rawLeft.size < MAX_OUTPUT_FRAMES) {
                    val idx0 = pos.toInt().coerceIn(0, totalSrcFrames - 1)
                    val base = idx0 * chCount
                    val l = ((bytes[base].toInt() and 0xFF) - 128) / 128f
                    val r = if (chCount >= 2) ((bytes[base + 1].toInt() and 0xFF) - 128) / 128f else l
                    rawLeft.add(l)
                    rawRight.add(r)
                    pos += ratio
                }
                return pos - totalSrcFrames
            }
            else -> {
                val shortBuf = leBuf.asShortBuffer()
                val shorts = ShortArray(shortBuf.remaining())
                shortBuf.get(shorts)
                val totalSrcFrames = shorts.size / chCount
                if (totalSrcFrames <= 0) return 0.0
                var pos = startPos
                while (pos < totalSrcFrames && rawLeft.size < MAX_OUTPUT_FRAMES) {
                    val idx0 = pos.toInt().coerceIn(0, totalSrcFrames - 1)
                    val idx1 = min(idx0 + 1, totalSrcFrames - 1)
                    val frac = (pos - idx0).toFloat()
                    val b0 = idx0 * chCount
                    val b1 = idx1 * chCount
                    val l0 = shorts[b0] / 32768f
                    val l1 = shorts[b1] / 32768f
                    val l = l0 + (l1 - l0) * frac
                    val r = if (chCount >= 2) {
                        val r0 = shorts[b0 + 1] / 32768f
                        val r1 = shorts[b1 + 1] / 32768f
                        r0 + (r1 - r0) * frac
                    } else l
                    rawLeft.add(l)
                    rawRight.add(r)
                    pos += ratio
                }
                return pos - totalSrcFrames
            }
        }
    }

    /**
     * Parses uncompressed RIFF/WAVE (.wav) files directly in pure Kotlin (8/16/24/32-bit PCM & 32-bit IEEE Float)
     * because MediaCodec.createDecoderByType("audio/raw") is unsupported on most Android handsets.
     */
    private fun tryDecodeWavFile(file: File, displayName: String): DecodedAudio? {
        if (file.length() < 44L || file.length() > 80L * 1024L * 1024L) return null
        val header = ByteArray(12)
        FileInputStream(file).use { fis ->
            if (fis.read(header) < 12) return null
        }
        val riff = String(header, 0, 4, Charsets.US_ASCII)
        val wave = String(header, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        val bytes = file.readBytes()
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var audioFormat = -1
        var channels = 2
        var sampleRate = TARGET_RATE
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4).coerceAtLeast(0)
            val chunkDataStart = pos + 8
            if (chunkId == "fmt " && chunkDataStart + 16 <= bytes.size) {
                audioFormat = bb.getShort(chunkDataStart).toInt() and 0xFFFF
                channels = (bb.getShort(chunkDataStart + 2).toInt() and 0xFFFF).coerceAtLeast(1)
                sampleRate = bb.getInt(chunkDataStart + 4).coerceAtLeast(8000)
                bitsPerSample = (bb.getShort(chunkDataStart + 14).toInt() and 0xFFFF)
            } else if (chunkId == "data") {
                dataOffset = chunkDataStart
                dataSize = min(chunkSize, bytes.size - chunkDataStart).coerceAtLeast(0)
                break
            }
            val padded = chunkSize + (chunkSize and 1)
            pos = chunkDataStart + padded
        }

        // Support standard PCM (1) and IEEE float (3)
        if ((audioFormat != 1 && audioFormat != 3) || dataOffset < 0 || dataSize <= 0) {
            return null
        }

        val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
        val blockAlign = bytesPerSample * channels
        val totalSrcFrames = dataSize / blockAlign
        if (totalSrcFrames <= 0) return null

        val ratio = sampleRate.toDouble() / TARGET_RATE.toDouble()
        val outFrames = min(MAX_OUTPUT_FRAMES, (totalSrcFrames / ratio).toInt().coerceAtLeast(1))
        val left = FloatArray(outFrames)
        val right = FloatArray(outFrames)

        fun readSample(frameIdx: Int, ch: Int): Float {
            val off = dataOffset + frameIdx * blockAlign + ch * bytesPerSample
            if (off + bytesPerSample > bytes.size) return 0f
            return when {
                audioFormat == 3 && bitsPerSample == 32 -> bb.getFloat(off).coerceIn(-1f, 1f)
                bitsPerSample == 8 -> ((bytes[off].toInt() and 0xFF) - 128) / 128f
                bitsPerSample == 16 -> bb.getShort(off) / 32768f
                bitsPerSample == 24 -> {
                    val b0 = bytes[off].toInt() and 0xFF
                    val b1 = bytes[off + 1].toInt() and 0xFF
                    val b2 = bytes[off + 2].toInt() // signed high byte
                    val v = (b2 shl 16) or (b1 shl 8) or b0
                    v / 8388608f
                }
                bitsPerSample == 32 -> bb.getInt(off) / 2147483648f
                else -> 0f
            }
        }

        for (i in 0 until outFrames) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, totalSrcFrames - 1)
            val idx1 = min(idx0 + 1, totalSrcFrames - 1)
            val frac = (srcPos - idx0).toFloat()
            val l = readSample(idx0, 0) + (readSample(idx1, 0) - readSample(idx0, 0)) * frac
            val r = if (channels >= 2) {
                readSample(idx0, 1) + (readSample(idx1, 1) - readSample(idx0, 1)) * frac
            } else l
            left[i] = l
            right[i] = r
        }

        val durationMs = (left.size.toLong() * 1000L) / TARGET_RATE
        return DecodedAudio(displayName, left, right, maxOf(durationMs, 1000L))
    }

    private fun copyUriToFile(context: Context, uri: Uri, dest: File): Boolean {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: context.contentResolver.openAssetFileDescriptor(uri, "r")?.createInputStream()
                ?: return false
            input.use { ins ->
                FileOutputStream(dest).use { out ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val n = ins.read(buffer)
                        if (n <= 0) break
                        out.write(buffer, 0, n)
                    }
                    out.flush()
                }
            }
            dest.exists() && dest.length() > 0L
        }.getOrDefault(false)
    }

    private fun resolveFileNameAndExt(context: Context, uri: Uri): Pair<String, String> {
        var rawName: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) rawName = cursor.getString(idx)
                }
            }
        }
        val cleanFull = rawName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Audio Track"

        val baseTitle = cleanFull.substringBeforeLast('.').ifBlank { cleanFull }
        val extFromName = cleanFull.substringAfterLast('.', "").lowercase()
            .takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }

        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase()
        val extFromMime = when {
            mime == null -> null
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("wav") || mime.contains("x-wav") -> "wav"
            mime.contains("mp4") || mime.contains("aac") || mime.contains("m4a") -> "m4a"
            mime.contains("ogg") || mime.contains("vorbis") || mime.contains("opus") -> "ogg"
            mime.contains("flac") -> "flac"
            else -> null
        }

        val finalExt = extFromName ?: extFromMime ?: "audio"
        return baseTitle to finalExt
    }
}
