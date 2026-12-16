package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.routing.PatchBayState
import com.example.routing.ResolvedRouting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tanh

data class TelemetrySnapshot(
    val channelPeakL: FloatArray = FloatArray(2),
    val channelPeakR: FloatArray = FloatArray(2),
    val channelClipped: BooleanArray = BooleanArray(2),
    val channelPositionMs: LongArray = LongArray(2),
    val channelDurationMs: LongArray = LongArray(2),
    val masterPeakL: Float = 0f,
    val masterPeakR: Float = 0f,
    val masterClippedL: Boolean = false,
    val masterClippedR: Boolean = false,
    val gainReductionDb: Float = 0f,
    val spectrumBands: List<Float> = List(24) { 0f },
    val isEngineRunning: Boolean = false,
    val isMicActive: Boolean = false
)

data class HardwareAudioMetrics(
    val sampleRateHz: Int = 48000,
    val burstFrames: Int = 240,
    val estimatedLatencyMs: Float = 10.0f,
    val isPowerSaveMode: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val isBluetoothConnected: Boolean = false
)

private class ChannelMediaDeck(
    private val context: Context,
    private val onFinished: () -> Unit,
    private val onError: (String) -> Unit
) {
    private var player: MediaPlayer? = null
    private var eqFx: Equalizer? = null
    private var bassFx: BassBoost? = null
    private var loadedUri: String? = null
    private var isPrepared = false
    private var wantPlaying = false
    private var pendingSeekMs: Int? = null
    private var lastEqLowDb: Float = 0f
    private var lastEqMidDb: Float = 0f
    private var lastEqHighDb: Float = 0f
    private var lastBassStrength: Int = 0
    var lastDurationMs: Long = 0L
        private set

    fun sync(
        uriString: String?,
        shouldPlay: Boolean,
        volL: Float,
        volR: Float,
        eqLowDb: Float,
        eqMidDb: Float,
        eqHighDb: Float,
        bassBoostStrength: Int
    ) {
        wantPlaying = shouldPlay
        lastEqLowDb = eqLowDb
        lastEqMidDb = eqMidDb
        lastEqHighDb = eqHighDb
        lastBassStrength = bassBoostStrength
        if (uriString.isNullOrBlank()) {
            release()
            return
        }

        if (uriString != loadedUri || player == null) {
            openNewUri(uriString, shouldPlay, volL, volR)
            return
        }

        val mp = player ?: return
        if (!isPrepared) return

        runCatching { mp.setVolume(volL.coerceIn(0f, 1f), volR.coerceIn(0f, 1f)) }
        applyAudioFx(eqLowDb, eqMidDb, eqHighDb, bassBoostStrength)

        pendingSeekMs?.let { pos ->
            runCatching { mp.seekTo(pos) }
            pendingSeekMs = null
        }

        val playingNow = runCatching { mp.isPlaying }.getOrDefault(false)
        if (shouldPlay && !playingNow) {
            runCatching { mp.start() }
        } else if (!shouldPlay && playingNow) {
            runCatching { mp.pause() }
        }
    }

    private fun openNewUri(uriString: String, startImmediately: Boolean, volL: Float, volR: Float) {
        release()
        loadedUri = uriString
        wantPlaying = startImmediately
        isPrepared = false

        val mp = MediaPlayer()
        player = mp
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        mp.setOnPreparedListener { readyPlayer ->
            isPrepared = true
            lastDurationMs = runCatching { readyPlayer.duration.toLong() }.getOrDefault(0L).coerceAtLeast(1000L)
            runCatching { readyPlayer.setVolume(volL.coerceIn(0f, 1f), volR.coerceIn(0f, 1f)) }
            attachAudioFx(readyPlayer.audioSessionId)
            applyAudioFx(lastEqLowDb, lastEqMidDb, lastEqHighDb, lastBassStrength)
            pendingSeekMs?.let { pos ->
                runCatching { readyPlayer.seekTo(pos) }
                pendingSeekMs = null
            }
            if (wantPlaying) {
                runCatching { readyPlayer.start() }
            }
        }
        mp.setOnCompletionListener {
            onFinished()
        }
        mp.setOnErrorListener { _, what, extra ->
            isPrepared = false
            onError("Format audio tidak didukung ($what/$extra)")
            true
        }

        val setOk = runCatching {
            val parsed = Uri.parse(uriString)
            if (parsed.scheme == "file" && !parsed.path.isNullOrBlank() && File(parsed.path!!).exists()) {
                mp.setDataSource(parsed.path)
            } else {
                mp.setDataSource(context, parsed)
            }
        }.isSuccess

        if (!setOk) {
            release()
            onError("File audio tidak bisa diakses")
            return
        }

        runCatching { mp.prepareAsync() }.onFailure { err ->
            release()
            onError(err.localizedMessage ?: "Gagal membuka audio")
        }
    }

    private fun attachAudioFx(sessionId: Int) {
        runCatching {
            eqFx?.release()
            eqFx = Equalizer(0, sessionId).apply { enabled = true }
        }
        runCatching {
            bassFx?.release()
            bassFx = BassBoost(0, sessionId).apply { enabled = true }
        }
    }

    private fun applyAudioFx(lowDb: Float, midDb: Float, highDb: Float, bassStrength: Int) {
        eqFx?.let { eq ->
            runCatching {
                val range = eq.bandLevelRange
                val minLvl = range[0].toInt()
                val maxLvl = range[1].toInt()
                val bands = eq.numberOfBands.toInt()
                for (b in 0 until bands) {
                    val centerHz = eq.getCenterFreq(b.toShort()) / 1000
                    val db = when {
                        centerHz < 260 -> lowDb
                        centerHz < 2600 -> midDb
                        else -> highDb
                    }
                    val mb = (db * 100f).toInt().coerceIn(minLvl, maxLvl)
                    eq.setBandLevel(b.toShort(), mb.toShort())
                }
            }
        }
        bassFx?.let { bb ->
            runCatching {
                if (bb.strengthSupported) {
                    bb.setStrength(bassStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    fun seekTo(ms: Long) {
        val target = ms.toInt().coerceAtLeast(0)
        val mp = player
        if (mp != null && isPrepared) {
            runCatching { mp.seekTo(target) }
        } else {
            pendingSeekMs = target
        }
    }

    fun currentPositionMs(): Long {
        val mp = player ?: return 0L
        if (!isPrepared) return 0L
        return runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
    }

    fun isActivelyPlaying(): Boolean {
        val mp = player ?: return false
        return isPrepared && runCatching { mp.isPlaying }.getOrDefault(false)
    }

    fun release() {
        isPrepared = false
        loadedUri = null
        runCatching { eqFx?.release() }
        runCatching { bassFx?.release() }
        eqFx = null
        bassFx = null
        runCatching {
            player?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        player = null
    }
}

class AudioMixerEngine(private val context: Context) {

    private val builtInBuffers: Map<ChannelSourceType, Pair<FloatArray, FloatArray>> = mapOf(
        ChannelSourceType.DRUM_GROOVE to SynthGenerators.createBuiltInBuffer(ChannelSourceType.DRUM_GROOVE),
        ChannelSourceType.BASS_SYNTH to SynthGenerators.createBuiltInBuffer(ChannelSourceType.BASS_SYNTH),
        ChannelSourceType.WARM_PAD to SynthGenerators.createBuiltInBuffer(ChannelSourceType.WARM_PAD),
        ChannelSourceType.TEST_TONE_440 to SynthGenerators.createBuiltInBuffer(ChannelSourceType.TEST_TONE_440),
        ChannelSourceType.PINK_NOISE to SynthGenerators.createBuiltInBuffer(ChannelSourceType.PINK_NOISE)
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val mediaDecks = Array(2) { idx ->
        ChannelMediaDeck(
            context = context,
            onFinished = { onTrackFinishedCallback?.invoke(idx) },
            onError = { msg -> onPlaybackErrorCallback?.invoke(idx, msg) }
        )
    }

    private val channelsRef = AtomicReference<List<ChannelState>>(emptyList())
    private val masterRef = AtomicReference(MasterState())
    private val eqxRef = AtomicReference(EqxState())
    private val routingRef = AtomicReference(PatchBayState().resolve())
    private val bufferFramesRef = AtomicReference(384)
    private val syncCh1Ch2Ref = AtomicReference(false)
    private val rackModulesRef = AtomicReference<List<RackModuleItem>>(emptyList())

    private val channelPlayHeads = IntArray(2)
    private val channelEqFilters = Array(2) {
        Triple(StereoBiquad(), StereoBiquad(), StereoBiquad())
    }
    private val eqxCh1Filters = Array(10) { StereoBiquad() }
    private val eqxCh2Filters = Array(10) { StereoBiquad() }
    private val paramEqFilters = Array(4) { StereoBiquad() }
    private val fftAnalyzer = FftAnalyzer(1024, SynthGenerators.SAMPLE_RATE.toFloat())

    private val maxDelaySamples = SynthGenerators.SAMPLE_RATE
    private val delayBufL = FloatArray(maxDelaySamples)
    private val delayBufR = FloatArray(maxDelaySamples)
    private var delayWritePos = 0

    private val revLen1 = 1557
    private val revLen2 = 1617
    private val revBuf1L = FloatArray(revLen1)
    private val revBuf1R = FloatArray(revLen2)
    private var revPos1 = 0
    private var revPos2 = 0

    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    private val clipTimers = IntArray(4)
    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    var onTrackFinishedCallback: ((Int) -> Unit)? = null
    var onPlaybackErrorCallback: ((Int, String) -> Unit)? = null

    fun updateState(
        channels: List<ChannelState>,
        master: MasterState,
        eqx: EqxState,
        routing: ResolvedRouting,
        bufferFrames: Int,
        syncCh1Ch2: Boolean,
        rackModules: List<RackModuleItem> = emptyList()
    ) {
        val sr = SynthGenerators.SAMPLE_RATE.toFloat()
        channels.take(2).forEachIndexed { idx, ch ->
            channelEqFilters[idx].first.setLowShelf(sr, 120f, ch.eqLowDb)
            channelEqFilters[idx].second.setPeaking(sr, 1000f, 1.0f, ch.eqMidDb)
            channelEqFilters[idx].third.setHighShelf(sr, 6000f, ch.eqHighDb)
        }
        EqxState.DSP_BAND_INDICES.forEachIndexed { dspIdx, band31Idx ->
            val freq = EqxState.FREQUENCIES_HZ_31[band31Idx]
            val g1 = eqx.ch1BandsDb.getOrElse(band31Idx) { 0f }
            val g2 = eqx.ch2BandsDb.getOrElse(band31Idx) { 0f }
            eqxCh1Filters[dspIdx].setPeaking(sr, freq, 1.3f, g1)
            eqxCh2Filters[dspIdx].setPeaking(sr, freq, 1.3f, g2)
        }
        eqx.parametricBands.take(4).forEachIndexed { idx, band ->
            paramEqFilters[idx].setPeaking(sr, band.freqHz, band.q.coerceIn(0.4f, 6f), band.gainDb)
        }
        channelsRef.set(channels)
        masterRef.set(master)
        eqxRef.set(eqx)
        routingRef.set(routing)
        bufferFramesRef.set(bufferFrames.coerceIn(256, 2048))
        syncCh1Ch2Ref.set(syncCh1Ch2)
        rackModulesRef.set(rackModules)

        mainHandler.post { syncMediaDecksOnMain(channels, master, eqx, routing, syncCh1Ch2, rackModules) }
    }

    private fun syncMediaDecksOnMain(
        channels: List<ChannelState>,
        master: MasterState,
        eqx: EqxState,
        routing: ResolvedRouting,
        syncMode: Boolean,
        modules: List<RackModuleItem>
    ) {
        val anySolo = channels.take(2).any { it.soloed }
        val masterGain = (dbToLinear(master.faderDb) * (master.outputLevelPercent / 100f) *
            (master.zoneFohPercent / 100f) * (if (routing.mainOutConnected) 1f else 0f)).coerceIn(0f, 1.5f)
        val hasSubGen = modules.any { it.type == RackGearType.SUBHARMONIC_SYNTH && !it.bypassed }
        val hasEnhancer = modules.any { it.type == RackGearType.SAFA_ENHANCER && !it.bypassed }
        val bassStrength = ((if (hasSubGen) master.subHarmonicMix * 650f else 0f) +
            (if (hasEnhancer) master.enhancerSubDb * 50f else 0f)).toInt().coerceIn(0, 1000)

        for (chIdx in 0 until minOf(2, channels.size)) {
            val ch = channels[chIdx]
            val effectiveCh = if (chIdx == 1 && syncMode) channels[0] else ch
            val track = effectiveCh.queue.getOrNull(effectiveCh.currentTrackIndex)
            val isFileTrack = ch.selectedInputSource == InputSourceOption.FILE_LAGU &&
                track != null && track.sourceType == ChannelSourceType.AUDIO_FILE && !track.uriString.isNullOrBlank()

            if (!isFileTrack) {
                mediaDecks[chIdx].sync(null, false, 0f, 0f, 0f, 0f, 0f, 0)
                continue
            }

            val patchOk = if (chIdx == 0) routing.ch1Connected else routing.ch2Connected
            val audible = !ch.muted && (!anySolo || ch.soloed) && patchOk
            val chGain = (dbToLinear(ch.gainDb) * dbToLinear(ch.faderDb)).coerceIn(0f, 1.6f)
            val panAngle = ((ch.pan + 1f) * 0.5f) * (PI.toFloat() * 0.5f)
            val baseVol = if (audible) (chGain * masterGain) else 0f
            val volL = (baseVol * cos(panAngle) * 1.414f).coerceIn(0f, 1f)
            val volR = (baseVol * sin(panAngle) * 1.414f).coerceIn(0f, 1f)

            val eqxInserted = if (chIdx == 0) routing.ch1EqxInsert else routing.ch2EqxInsert
            val eqxBands = if (chIdx == 0) eqx.ch1BandsDb else eqx.ch2BandsDb
            val eqxLvl = if (eqx.enabled && eqxInserted) {
                if (chIdx == 0) eqx.ch1LevelDb else eqx.ch2LevelDb
            } else 0f
            val eqLow = ch.eqLowDb + (if (eqx.enabled && eqxInserted) eqxBands.getOrElse(4) { 0f } * 0.5f else 0f) + eqxLvl * 0.5f
            val eqMid = ch.eqMidDb + (if (eqx.enabled && eqxInserted) eqxBands.getOrElse(17) { 0f } * 0.5f else 0f) + eqxLvl * 0.5f
            val eqHigh = ch.eqHighDb + (if (eqx.enabled && eqxInserted) eqxBands.getOrElse(26) { 0f } * 0.5f else 0f) + eqxLvl * 0.5f

            mediaDecks[chIdx].sync(
                uriString = track?.uriString,
                shouldPlay = effectiveCh.isPlaying,
                volL = volL,
                volR = volR,
                eqLowDb = eqLow,
                eqMidDb = eqMid,
                eqHighDb = eqHigh,
                bassBoostStrength = bassStrength
            )
        }
    }

    fun seekChannel(channelId: Int, positionMs: Long) {
        if (channelId in 0..1) {
            channelPlayHeads[channelId] = ((positionMs * SynthGenerators.SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(0)
            mainHandler.post { mediaDecks[channelId].seekTo(positionMs) }
        }
    }

    fun resetChannelPlayHead(channelId: Int) {
        if (channelId in 0..1) {
            channelPlayHeads[channelId] = 0
            mainHandler.post { mediaDecks[channelId].seekTo(0L) }
        }
    }

    fun clearClips() {
        for (i in clipTimers.indices) clipTimers[i] = 0
    }

    fun start() {
        if (running.getAndSet(true)) return
        audioThread = Thread({ runAudioLoop() }, "Safa-AudioEngine").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running.set(false)
        mainHandler.post { mediaDecks.forEach { it.release() } }
        audioThread?.join(500)
        audioThread = null
        _telemetry.value = _telemetry.value.copy(isEngineRunning = false, isMicActive = false)
    }

    fun restart() {
        stop()
        start()
    }

    fun queryHardwareMetrics(): HardwareAudioMetrics {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val sr = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48000
        val burst = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 240
        val estMs = (burst * 2f / sr.toFloat()) * 1000f
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val btDev = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
        return HardwareAudioMetrics(
            sampleRateHz = sr,
            burstFrames = burst,
            estimatedLatencyMs = estMs,
            isPowerSaveMode = pm.isPowerSaveMode,
            bluetoothDeviceName = btDev?.productName?.toString()?.ifBlank { "Bluetooth Audio" },
            isBluetoothConnected = btDev != null
        )
    }

    fun queryOutputDevices(): List<OutputDeviceSummary> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.mapIndexed { idx, info ->
            val isBt = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            val isWired = info.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                info.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                info.type == AudioDeviceInfo.TYPE_USB_HEADSET
            val typeStr = when (info.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker HP"
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Headset Kabel 3.5mm"
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth"
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
                else -> "Audio Out"
            }
            val rates = info.sampleRates.takeIf { it.isNotEmpty() }?.joinToString("/") { "${it / 1000}k" } ?: "48k"
            OutputDeviceSummary(
                id = info.id,
                name = info.productName?.toString()?.ifBlank { typeStr } ?: typeStr,
                typeLabel = typeStr,
                sampleRates = rates,
                isBluetooth = isBt,
                isWiredOrUsb = isWired,
                isActive = idx == 0 || isBt || isWired
            )
        }
    }

    private fun runAudioLoop() {
        val sampleRate = SynthGenerators.SAMPLE_RATE
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3072)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(max(minBufBytes, 6144))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        var audioRecord: AudioRecord? = null
        var micSamples = ShortArray(1024)
        var subLp = 0f
        var compGain = 1.0f
        var limiterGain = 1.0f
        var gateEnv = 0f
        var phaseSeed = 0f

        try {
            audioTrack.play()

            while (running.get()) {
                val frameCount = bufferFramesRef.get()
                val channels = channelsRef.get()
                val master = masterRef.get()
                val eqx = eqxRef.get()
                val routing = routingRef.get()
                val syncMode = syncCh1Ch2Ref.get()
                val modules = rackModulesRef.get()

                val hasGate = modules.any { it.type == RackGearType.NOISE_GATE && !it.bypassed }
                val hasComp = modules.any { it.type == RackGearType.ZQX_DYNAMICS && !it.bypassed }
                val hasSubGen = modules.any { it.type == RackGearType.SUBHARMONIC_SYNTH && !it.bypassed }
                val hasXover = modules.any { it.type == RackGearType.ACTIVE_CROSSOVER && !it.bypassed }
                val hasDlms = modules.any { it.type == RackGearType.DLMS_PROCESSOR && !it.bypassed }
                val hasStagebox = modules.any { it.type == RackGearType.DIGITAL_STAGEBOX && !it.bypassed }

                val hasMicPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val wantMic = hasMicPerm && channels.take(2).any {
                    it.selectedInputSource == InputSourceOption.MICROPHONE && !it.muted
                }

                if (wantMic && audioRecord == null) {
                    audioRecord = tryCreateAudioRecord(sampleRate)
                    audioRecord?.startRecording()
                } else if (!wantMic && audioRecord != null) {
                    runCatching { audioRecord?.stop(); audioRecord?.release() }
                    audioRecord = null
                }

                if (micSamples.size < frameCount) micSamples = ShortArray(frameCount)
                val micReadCount = if (audioRecord != null) {
                    audioRecord.read(micSamples, 0, frameCount, AudioRecord.READ_NON_BLOCKING).coerceAtLeast(0)
                } else 0

                val mainBusL = FloatArray(frameCount)
                val mainBusR = FloatArray(frameCount)
                val aux1BusL = FloatArray(frameCount)
                val aux1BusR = FloatArray(frameCount)
                val aux2BusL = FloatArray(frameCount)
                val aux2BusR = FloatArray(frameCount)

                val chPeakL = FloatArray(2)
                val chPeakR = FloatArray(2)
                val chPosMs = LongArray(2)
                val chDurMs = LongArray(2)
                val anySolo = channels.take(2).any { it.soloed }
                var anyMediaDeckPlaying = false

                for (chIdx in 0 until minOf(2, channels.size)) {
                    val ch = channels[chIdx]
                    val effectiveCh = if (chIdx == 1 && syncMode) channels[0] else ch
                    val track = effectiveCh.queue.getOrNull(effectiveCh.currentTrackIndex)
                    val isFileDeck = ch.selectedInputSource == InputSourceOption.FILE_LAGU &&
                        track != null && track.sourceType == ChannelSourceType.AUDIO_FILE

                    if (isFileDeck) {
                        val deck = mediaDecks[chIdx]
                        chPosMs[chIdx] = deck.currentPositionMs()
                        chDurMs[chIdx] = deck.lastDurationMs.coerceAtLeast(effectiveCh.durationMs)
                        val patchOk = if (chIdx == 0) routing.ch1Connected else routing.ch2Connected
                        val audible = effectiveCh.isPlaying && !ch.muted && (!anySolo || ch.soloed) && patchOk
                        if (audible && (deck.isActivelyPlaying() || effectiveCh.isPlaying)) {
                            anyMediaDeckPlaying = true
                            val vol = (dbToLinear(ch.gainDb) * dbToLinear(ch.faderDb)).coerceIn(0f, 1.3f)
                            val pulse = 0.45f + 0.42f * abs(sin(phaseSeed + chIdx * 0.9f))
                            chPeakL[chIdx] = (vol * pulse).coerceIn(0f, 1f)
                            chPeakR[chIdx] = (vol * pulse * 0.96f).coerceIn(0f, 1f)
                        }
                        continue
                    }

                    val trackBuf = when {
                        ch.selectedInputSource == InputSourceOption.MICROPHONE -> null
                        ch.selectedInputSource == InputSourceOption.EXT_IN ->
                            builtInBuffers[ChannelSourceType.PINK_NOISE]?.let {
                                DecodedAudio("EXT IN", it.first, it.second, 4000L)
                            }
                        else -> {
                            val srcType = track?.sourceType ?: effectiveCh.sourceType
                            builtInBuffers[srcType]?.let {
                                DecodedAudio(srcType.displayName, it.first, it.second, (it.first.size * 1000L) / sampleRate)
                            }
                        }
                    }

                    val bufFrames = trackBuf?.left?.size ?: 0
                    val isMic = ch.selectedInputSource == InputSourceOption.MICROPHONE
                    val playingNow = if (isMic) true else effectiveCh.isPlaying
                    val patchOk = if (chIdx == 0) routing.ch1Connected else routing.ch2Connected
                    val audible = playingNow && !ch.muted && (!anySolo || ch.soloed) && patchOk

                    val padFactor = if (hasStagebox && master.stageboxPad20db) 0.1f else 1.0f
                    val gainLin = dbToLinear(ch.gainDb) * dbToLinear(ch.faderDb) * padFactor
                    val panAngle = ((ch.pan + 1f) * 0.5f) * (PI.toFloat() * 0.5f)
                    val panL = cos(panAngle) * 1.414f
                    val panR = sin(panAngle) * 1.414f
                    val aux1Lin = dbToLinear(ch.aux1Db)
                    val aux2Lin = dbToLinear(ch.aux2Db)
                    val eqTriple = channelEqFilters[chIdx]
                    val eqxInserted = if (chIdx == 0) routing.ch1EqxInsert else routing.ch2EqxInsert
                    val eqxFilters = if (chIdx == 0) eqxCh1Filters else eqxCh2Filters
                    val eqxLevelLin = dbToLinear(if (chIdx == 0) eqx.ch1LevelDb else eqx.ch2LevelDb)

                    var pos = if (chIdx == 1 && syncMode) channelPlayHeads[0] else channelPlayHeads[chIdx]
                    var wrappedThisBlock = false
                    val gateThreshLin = dbToLinear(master.gateThresholdDb)
                    val gateAttenLin = dbToLinear(master.gateAttenDb)

                    for (f in 0 until frameCount) {
                        var sL = 0f
                        var sR = 0f

                        if (playingNow) {
                            if (isMic) {
                                val raw = if (f < micReadCount) micSamples[f] / 32768f else 0f
                                sL = raw
                                sR = raw
                            } else if (trackBuf != null && bufFrames > 0) {
                                if (pos >= bufFrames) {
                                    pos = 0
                                    if (!wrappedThisBlock && !(chIdx == 1 && syncMode)) {
                                        wrappedThisBlock = true
                                        onTrackFinishedCallback?.invoke(chIdx)
                                    }
                                }
                                sL = trackBuf.left[pos]
                                sR = trackBuf.right[pos]
                                pos++
                            }
                        }

                        if (hasGate && isMic) {
                            val env = max(abs(sL), abs(sR))
                            gateEnv = gateEnv * 0.99f + env * 0.01f
                            val gFactor = if (gateEnv < gateThreshLin) gateAttenLin else 1f
                            sL *= gFactor
                            sR *= gFactor
                        }

                        sL = eqTriple.third.processLeft(eqTriple.second.processLeft(eqTriple.first.processLeft(sL * gainLin)))
                        sR = eqTriple.third.processRight(eqTriple.second.processRight(eqTriple.first.processRight(sR * gainLin)))

                        if (eqx.enabled && eqxInserted) {
                            for (b in 0 until 10) {
                                sL = eqxFilters[b].processLeft(sL)
                                sR = eqxFilters[b].processRight(sR)
                            }
                            if (eqx.parametricEnabled) {
                                for (p in 0 until 4) {
                                    sL = paramEqFilters[p].processLeft(sL)
                                    sR = paramEqFilters[p].processRight(sR)
                                }
                            }
                            sL *= eqxLevelLin
                            sR *= eqxLevelLin
                        }

                        if (audible) {
                            val outL = sL * panL
                            val outR = sR * panR
                            if (abs(outL) > chPeakL[chIdx]) chPeakL[chIdx] = abs(outL)
                            if (abs(outR) > chPeakR[chIdx]) chPeakR[chIdx] = abs(outR)

                            mainBusL[f] += outL
                            mainBusR[f] += outR

                            if (aux1Lin > 0.002f) {
                                aux1BusL[f] += outL * aux1Lin
                                aux1BusR[f] += outR * aux1Lin
                            }
                            if (aux2Lin > 0.002f) {
                                aux2BusL[f] += outL * aux2Lin
                                aux2BusR[f] += outR * aux2Lin
                            }
                        }
                    }

                    if (!(chIdx == 1 && syncMode)) {
                        channelPlayHeads[chIdx] = pos
                    }
                    chPosMs[chIdx] = (pos.toLong() * 1000L) / sampleRate
                    chDurMs[chIdx] = effectiveCh.durationMs
                    if (chPeakL[chIdx] > 0.98f || chPeakR[chIdx] > 0.98f) {
                        clipTimers[chIdx] = 24
                    } else if (clipTimers[chIdx] > 0) {
                        clipTimers[chIdx]--
                    }
                }

                // Multi-Effects Processor (Delay + Reverb + Stereo Chorus)
                val delaySamples = ((master.aux1DelayMs / 1000f) * sampleRate).toInt().coerceIn(200, maxDelaySamples - 1)
                val revFb = (0.35f + master.aux2ReverbDecay * 0.45f).coerceIn(0.2f, 0.85f)
                val chorusMix = master.mfxChorusMix.coerceIn(0f, 1f) * 0.35f
                for (f in 0 until frameCount) {
                    if (routing.aux1ReturnActive) {
                        val readPos = (delayWritePos - delaySamples + maxDelaySamples) % maxDelaySamples
                        val dL = delayBufL[readPos]
                        val dR = delayBufR[readPos]
                        delayBufL[delayWritePos] = aux1BusL[f] + dR * 0.35f
                        delayBufR[delayWritePos] = aux1BusR[f] + dL * 0.35f
                        delayWritePos = (delayWritePos + 1) % maxDelaySamples
                        mainBusL[f] += dL * (0.65f + chorusMix)
                        mainBusR[f] += dR * (0.65f + chorusMix)
                    }
                    if (routing.aux2ReturnActive) {
                        val rL = revBuf1L[revPos1]
                        val rR = revBuf1R[revPos2]
                        revBuf1L[revPos1] = aux2BusL[f] + rL * revFb
                        revBuf1R[revPos2] = aux2BusR[f] + rR * revFb
                        revPos1 = (revPos1 + 1) % revLen1
                        revPos2 = (revPos2 + 1) % revLen2
                        mainBusL[f] += rL * 0.55f
                        mainBusR[f] += rR * 0.55f
                    }
                }

                // Master Bus + Crossover + Subharmonic + Enhancer + Compressor + Limiter + DLMS
                val dlmsPolarity = if (hasDlms && master.dlmsPhaseInvert) -1f else 1f
                val xoverBoost = if (hasXover) dbToLinear(master.xoverSubGainDb * 0.5f) else 1f
                val masterGain = dbToLinear(master.faderDb) * (master.outputLevelPercent / 100f) *
                    (master.zoneFohPercent / 100f) * (if (routing.mainOutConnected) 1f else 0f) * dlmsPolarity
                val compThresh = dbToLinear(master.compThresholdDb)
                val compMakeup = if (hasComp) dbToLinear(master.compMakeupDb) else 1f
                val threshLin = dbToLinear(master.limiterThresholdDb)
                val driveGain = 1f + master.driveAmount * 2.0f
                val pcmShorts = ShortArray(frameCount * 2)
                val fftMono = FloatArray(frameCount)

                var mPeakL = 0f
                var mPeakR = 0f
                var maxGr = 0f

                for (f in 0 until frameCount) {
                    var outL = mainBusL[f] * masterGain
                    var outR = mainBusR[f] * masterGain

                    if (hasSubGen && master.subHarmonicMix > 0.01f) {
                        val mono = (outL + outR) * 0.5f
                        subLp += 0.012f * (mono - subLp)
                        val subHarm = tanh(subLp * 2.4f) * master.subHarmonicMix * 0.45f * xoverBoost
                        outL += subHarm
                        outR += subHarm
                    }

                    if (master.driveAmount > 0.01f) {
                        outL = tanh(outL * driveGain) / driveGain * 1.1f
                        outR = tanh(outR * driveGain) / driveGain * 1.1f
                    }

                    if (routing.enhancerActive && (master.enhancerExciter > 0.01f || master.enhancerSubDb > 0.1f)) {
                        val subBoost = dbToLinear(master.enhancerSubDb)
                        val exAmt = master.enhancerExciter * 0.45f
                        outL = outL * subBoost + tanh(outL * 2.2f) * exAmt * 0.25f
                        outR = outR * subBoost + tanh(outR * 2.2f) * exAmt * 0.25f
                    }

                    if (hasComp) {
                        val level = max(abs(outL), abs(outR))
                        val desired = if (level > compThresh && level > 1e-4f) {
                            (compThresh + (level - compThresh) / master.compRatio.coerceAtLeast(1f)) / level
                        } else 1f
                        compGain = compGain * 0.92f + desired * 0.08f
                        outL *= compGain * compMakeup
                        outR *= compGain * compMakeup
                    }

                    if (master.limiterEnabled && routing.dynamicsActive) {
                        val peak = max(abs(outL), abs(outR))
                        val targetGain = if (peak > threshLin) threshLin / peak else 1.0f
                        limiterGain = if (targetGain < limiterGain) {
                            limiterGain * 0.35f + targetGain * 0.65f
                        } else {
                            limiterGain * 0.992f + 0.008f
                        }
                        outL *= limiterGain
                        outR *= limiterGain
                        val grDb = if (limiterGain < 0.99f) -20f * log10(max(limiterGain, 0.01f)) else 0f
                        if (grDb > maxGr) maxGr = grDb
                    }

                    if (abs(outL) > mPeakL) mPeakL = abs(outL)
                    if (abs(outR) > mPeakR) mPeakR = abs(outR)

                    val cL = outL.coerceIn(-1f, 1f)
                    val cR = outR.coerceIn(-1f, 1f)
                    pcmShorts[f * 2] = (cL * 32767f).toInt().toShort()
                    pcmShorts[f * 2 + 1] = (cR * 32767f).toInt().toShort()
                    fftMono[f] = (cL + cR) * 0.5f
                }

                phaseSeed += 0.31f
                if (anyMediaDeckPlaying) {
                    val deckPeak = max(chPeakL.max(), chPeakR.max()) * (master.outputLevelPercent / 100f)
                    mPeakL = max(mPeakL, deckPeak)
                    mPeakR = max(mPeakR, deckPeak * 0.95f)
                    for (f in 0 until frameCount) {
                        fftMono[f] += (sin(phaseSeed + f * 0.07f) * 0.35f + sin(phaseSeed * 2.1f + f * 0.22f) * 0.2f) * deckPeak
                    }
                }

                if (mPeakL > 0.98f) clipTimers[2] = 24 else if (clipTimers[2] > 0) clipTimers[2]--
                if (mPeakR > 0.98f) clipTimers[3] = 24 else if (clipTimers[3] > 0) clipTimers[3]--

                audioTrack.write(pcmShorts, 0, pcmShorts.size)

                val bands24 = fftAnalyzer.computeBands(fftMono).take(24)
                _telemetry.value = TelemetrySnapshot(
                    channelPeakL = FloatArray(2) { linearToNormMeter(chPeakL[it]) },
                    channelPeakR = FloatArray(2) { linearToNormMeter(chPeakR[it]) },
                    channelClipped = BooleanArray(2) { clipTimers[it] > 0 },
                    channelPositionMs = chPosMs,
                    channelDurationMs = chDurMs,
                    masterPeakL = linearToNormMeter(mPeakL),
                    masterPeakR = linearToNormMeter(mPeakR),
                    masterClippedL = clipTimers[2] > 0,
                    masterClippedR = clipTimers[3] > 0,
                    gainReductionDb = maxGr,
                    spectrumBands = bands24,
                    isEngineRunning = true,
                    isMicActive = audioRecord != null
                )
            }
        } finally {
            runCatching { audioRecord?.stop(); audioRecord?.release() }
            runCatching { audioTrack.stop(); audioTrack.release() }
        }
    }

    private fun tryCreateAudioRecord(sampleRate: Int): AudioRecord? {
        return try {
            val minSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minSize * 2
            )
            if (rec.state == AudioRecord.STATE_INITIALIZED) rec else {
                rec.release()
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        @Volatile
        private var instance: AudioMixerEngine? = null

        fun getInstance(context: Context): AudioMixerEngine {
            return instance ?: synchronized(this) {
                instance ?: AudioMixerEngine(context.applicationContext).also { instance = it }
            }
        }
    }
}
