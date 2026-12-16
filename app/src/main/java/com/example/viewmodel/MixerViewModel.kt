package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AnalyzerMode
import com.example.audio.AudioDecoder
import com.example.audio.AudioMixerEngine
import com.example.audio.ChannelSourceType
import com.example.audio.ChannelState
import com.example.audio.EqxState
import com.example.audio.HardwareAudioMetrics
import com.example.audio.InputSourceOption
import com.example.audio.MasterState
import com.example.audio.MixerBackgroundService
import com.example.audio.OutputDeviceSummary
import com.example.audio.OutputMasterOption
import com.example.audio.RackGearType
import com.example.audio.RackModuleItem
import com.example.audio.TrackItem
import com.example.data.MixerPreferences
import com.example.data.MixerPreferencesRepository
import com.example.data.MixerSnapshot
import com.example.data.MixerSnapshotCodec
import com.example.routing.PatchBayController
import com.example.routing.PatchBayState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class MixerUiState(
    val channels: List<ChannelState> = defaultChannels(),
    val master: MasterState = MasterState(),
    val eqx: EqxState = EqxState(),
    val rackModules: List<RackModuleItem> = listOf(
        RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = false)
    ),
    val patchBay: PatchBayState = PatchBayState(),
    val preferences: MixerPreferences = MixerPreferences(),
    val spectrumBands: List<Float> = List(24) { 0f },
    val isEngineRunning: Boolean = false,
    val isMicActive: Boolean = false,
    val hasMicPermission: Boolean = false,
    val outputDevices: List<OutputDeviceSummary> = emptyList(),
    val hwMetrics: HardwareAudioMetrics = HardwareAudioMetrics(),
    val mediaVolume: Int = 10,
    val mediaMaxVolume: Int = 15,
    val forceSpeakerOutput: Boolean = false,
    val isImportingAudio: Boolean = false,
    val isStateLoaded: Boolean = false,
    val statusBanner: String? = null
) {
    companion object {
        fun defaultChannels(): List<ChannelState> = listOf(
            ChannelState(
                id = 0,
                name = "CH 1",
                subtitle = "DECK A",
                selectedInputSource = InputSourceOption.MUSIC_INTERNAL,
                sourceType = ChannelSourceType.DRUM_GROOVE,
                faderDb = 0f,
                gainDb = 0f,
                eqHighDb = 4.0f,
                eqMidDb = 4.8f,
                eqLowDb = 6.5f,
                aux1Db = -28.0f,
                aux2Db = -13.5f,
                durationMs = 9600L,
                queue = listOf(
                    TrackItem("b_drums", "Full Koploin Groove (100 BPM)", "Internal Beat • 48.0 kHz • 320 kbps", 9600L, ChannelSourceType.DRUM_GROOVE),
                    TrackItem("b_pad", "Warm Analog Pad (Cm9)", "Internal Synth • 48.0 kHz", 9600L, ChannelSourceType.WARM_PAD),
                    TrackItem("b_noise", "Pink Noise Reference", "Calibration • 48.0 kHz", 4000L, ChannelSourceType.PINK_NOISE)
                )
            ),
            ChannelState(
                id = 1,
                name = "CH 2",
                subtitle = "DECK B",
                selectedInputSource = InputSourceOption.MUSIC_INTERNAL,
                sourceType = ChannelSourceType.BASS_SYNTH,
                faderDb = -1.5f,
                gainDb = 0f,
                eqHighDb = 3.4f,
                eqMidDb = 3.3f,
                eqLowDb = 9.5f,
                aux1Db = -10.7f,
                aux2Db = -11.6f,
                durationMs = 9600L,
                queue = listOf(
                    TrackItem("b_bass", "Deep Sub Bassline (Cm)", "Internal Synth • 48.0 kHz • 320 kbps", 9600L, ChannelSourceType.BASS_SYNTH),
                    TrackItem("b_tone", "440Hz Reference Sine", "Calibration • 48.0 kHz", 4000L, ChannelSourceType.TEST_TONE_440)
                )
            )
        )
    }
}

class MixerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val engine = AudioMixerEngine.getInstance(appContext)
    private val prefsRepo = MixerPreferencesRepository(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var saveDebounceJob: Job? = null

    private val _uiState = MutableStateFlow(
        MixerUiState(
            hasMicPermission = checkMicPermission(),
            outputDevices = engine.queryOutputDevices(),
            hwMetrics = engine.queryHardwareMetrics(),
            mediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
            mediaMaxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        )
    )
    val uiState: StateFlow<MixerUiState> = _uiState.asStateFlow()

    init {
        engine.onTrackFinishedCallback = { chIdx ->
            viewModelScope.launch { advanceTrack(chIdx) }
        }
        engine.onPlaybackErrorCallback = { chIdx, msg ->
            viewModelScope.launch {
                _uiState.update { it.copy(statusBanner = "CH ${chIdx + 1}: $msg") }
            }
        }
        MixerBackgroundService.onStopRequestedCallback = {
            viewModelScope.launch {
                _uiState.update { s ->
                    s.copy(
                        channels = s.channels.map { it.copy(isPlaying = false) },
                        statusBanner = "Layanan latar belakang dihentikan"
                    )
                }
            }
        }

        engine.start()

        viewModelScope.launch {
            val (initialPrefs, savedJson) = prefsRepo.loadInitialState()
            val decodedSnap = savedJson?.let { MixerSnapshotCodec.decode(it) }
            if (decodedSnap != null) {
                applySnapshotToUi(decodedSnap, overridePrefs = initialPrefs)
                resolveOfflineTrackUrisOnStartup()
            } else {
                _uiState.update {
                    it.copy(
                        preferences = initialPrefs,
                        isStateLoaded = true
                    )
                }
            }
            syncEngine()
            syncBackgroundService()

            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
                syncEngine()
                syncBackgroundService()
                schedulePersist()
            }
        }

        viewModelScope.launch {
            engine.telemetry.collect { t ->
                _uiState.update { state ->
                    val updatedChannels = state.channels.mapIndexed { idx, ch ->
                        val engineDur = t.channelDurationMs.getOrElse(idx) { 0L }
                        ch.copy(
                            peakLevelL = t.channelPeakL.getOrElse(idx) { 0f },
                            peakLevelR = t.channelPeakR.getOrElse(idx) { 0f },
                            clipped = t.channelClipped.getOrElse(idx) { false },
                            positionMs = t.channelPositionMs.getOrElse(idx) { 0L },
                            durationMs = if (engineDur > 0L) engineDur else ch.durationMs
                        )
                    }
                    state.copy(
                        channels = updatedChannels,
                        master = state.master.copy(
                            peakLevelL = t.masterPeakL,
                            peakLevelR = t.masterPeakR,
                            clippedL = t.masterClippedL,
                            clippedR = t.masterClippedR,
                            gainReductionDb = t.gainReductionDb
                        ),
                        spectrumBands = t.spectrumBands,
                        isEngineRunning = t.isEngineRunning,
                        isMicActive = t.isMicActive
                    )
                }
            }
        }
    }

    private fun applySnapshotToUi(snap: MixerSnapshot, overridePrefs: MixerPreferences? = null) {
        val nextRack = MixerSnapshotCodec.applyToRackModules(snap.rackModules)
        val nextPatch = MixerSnapshotCodec.applyToPatchBay(nextRack, snap.patchCables, snap.showCables)
        val nextChannels = MixerSnapshotCodec.applyToChannels(MixerUiState.defaultChannels(), snap.channels)
        val nextMaster = MixerSnapshotCodec.applyToMaster(snap.master)
        val nextEqx = MixerSnapshotCodec.applyToEqx(snap.eqx)
        val nextPrefs = overridePrefs ?: snap.preferences

        _uiState.update { state ->
            state.copy(
                channels = nextChannels,
                master = nextMaster,
                eqx = nextEqx,
                rackModules = nextRack,
                patchBay = nextPatch,
                forceSpeakerOutput = snap.forceSpeakerOutput,
                preferences = nextPrefs,
                isStateLoaded = true
            )
        }
    }

    private fun resolveOfflineTrackUrisOnStartup() {
        val offlineDir = java.io.File(appContext.filesDir, "offline_tracks")
        if (!offlineDir.exists()) return
        val localFiles = offlineDir.listFiles().orEmpty()
        if (localFiles.isEmpty()) return
        _uiState.update { s ->
            s.copy(
                channels = s.channels.map { ch ->
                    ch.copy(
                        queue = ch.queue.map { item ->
                            if (item.sourceType == ChannelSourceType.AUDIO_FILE) {
                                val cached = localFiles.firstOrNull { it.nameWithoutExtension == item.id && it.length() > 0L }
                                if (cached != null) item.copy(uriString = Uri.fromFile(cached).toString()) else item
                            } else item
                        }
                    )
                }
            )
        }
    }

    private fun buildCurrentSnapshot(): MixerSnapshot {
        val s = _uiState.value
        return MixerSnapshotCodec.fromState(
            channels = s.channels,
            master = s.master,
            eqx = s.eqx,
            rackModules = s.rackModules,
            patchBay = s.patchBay,
            forceSpeakerOutput = s.forceSpeakerOutput,
            preferences = s.preferences
        )
    }

    private fun schedulePersist() {
        if (!_uiState.value.isStateLoaded) return
        saveDebounceJob?.cancel()
        saveDebounceJob = viewModelScope.launch {
            delay(300)
            persistNowInternal()
        }
    }

    fun persistNow() {
        if (!_uiState.value.isStateLoaded) return
        persistScope.launch {
            persistNowInternal()
        }
    }

    private suspend fun persistNowInternal() {
        runCatching {
            val json = MixerSnapshotCodec.encode(buildCurrentSnapshot())
            prefsRepo.saveSnapshotJson(json)
        }
    }

    private fun syncBackgroundService() {
        val s = _uiState.value
        if (!s.isStateLoaded) return
        if (s.preferences.backgroundPlayback) {
            val activeCount = s.channels.count { it.isPlaying || it.selectedInputSource == InputSourceOption.MICROPHONE }
            val statusText = if (activeCount > 0) {
                "Playback aktif • Berjalan di latar belakang"
            } else {
                "Mixer siap • Berjalan di latar belakang"
            }
            MixerBackgroundService.startOrUpdate(appContext, statusText)
        } else {
            MixerBackgroundService.stop(appContext)
        }
    }

    private fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun onMicPermissionResult(channelId: Int, granted: Boolean) {
        _uiState.update { state ->
            val updatedChannels = if (granted) {
                state.channels.map {
                    if (it.id == channelId) it.copy(selectedInputSource = InputSourceOption.MICROPHONE, isPlaying = true)
                    else it
                }
            } else state.channels
            state.copy(
                hasMicPermission = granted,
                channels = updatedChannels,
                statusBanner = if (granted) "Microphone aktif di CH ${channelId + 1}" else "Izin microphone ditolak"
            )
        }
        syncEngine()
        syncBackgroundService()
        schedulePersist()
    }

    fun selectChannelInputSource(channelId: Int, option: InputSourceOption) {
        updateChannel(channelId) { ch ->
            when (option) {
                InputSourceOption.MUSIC_INTERNAL -> {
                    val internalIdx = ch.queue.indexOfFirst { it.sourceType != ChannelSourceType.AUDIO_FILE }
                        .takeIf { it >= 0 } ?: ch.currentTrackIndex
                    val item = ch.queue.getOrNull(internalIdx)
                    ch.copy(
                        selectedInputSource = option,
                        sourceType = item?.sourceType ?: ChannelSourceType.DRUM_GROOVE,
                        currentTrackIndex = internalIdx,
                        durationMs = item?.durationMs ?: ch.durationMs,
                        positionMs = 0L
                    )
                }
                InputSourceOption.FILE_LAGU -> {
                    val fileIdx = ch.queue.indexOfFirst { it.sourceType == ChannelSourceType.AUDIO_FILE }
                    if (fileIdx >= 0) {
                        val item = ch.queue[fileIdx]
                        engine.resetChannelPlayHead(channelId)
                        ch.copy(
                            selectedInputSource = option,
                            sourceType = ChannelSourceType.AUDIO_FILE,
                            currentTrackIndex = fileIdx,
                            durationMs = item.durationMs,
                            positionMs = 0L,
                            isPlaying = true
                        )
                    } else {
                        ch.copy(selectedInputSource = option, sourceType = ChannelSourceType.AUDIO_FILE)
                    }
                }
                InputSourceOption.MICROPHONE -> ch.copy(selectedInputSource = option, sourceType = ChannelSourceType.MICROPHONE)
                InputSourceOption.EXT_IN -> ch.copy(selectedInputSource = option, sourceType = ChannelSourceType.PINK_NOISE)
            }
        }
        syncBackgroundService()
    }

    fun selectOutputMaster(option: OutputMasterOption) {
        _uiState.update { it.copy(master = it.master.copy(selectedOutput = option)) }
        refreshDeviceStatus()
        schedulePersist()
    }

    fun setOutputLevelPercent(percent: Int) {
        _uiState.update { it.copy(master = it.master.copy(outputLevelPercent = percent.coerceIn(0, 100))) }
        syncEngine()
        schedulePersist()
    }

    fun setChannelGain(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(gainDb = db.coerceIn(-60f, 20f)) }
    fun setChannelHigh(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(eqHighDb = db.coerceIn(-15f, 15f)) }
    fun setChannelMid(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(eqMidDb = db.coerceIn(-15f, 15f)) }
    fun setChannelLow(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(eqLowDb = db.coerceIn(-15f, 15f)) }
    fun setChannelAux1(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(aux1Db = db.coerceIn(-60f, 10f)) }
    fun setChannelAux2(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(aux2Db = db.coerceIn(-60f, 10f)) }
    fun setChannelPan(channelId: Int, pan: Float) = updateChannel(channelId) { it.copy(pan = pan.coerceIn(-1f, 1f)) }
    fun setChannelFader(channelId: Int, db: Float) = updateChannel(channelId) { it.copy(faderDb = db.coerceIn(-60f, 10f)) }
    fun toggleMute(channelId: Int) = updateChannel(channelId) { it.copy(muted = !it.muted) }
    fun toggleSolo(channelId: Int) = updateChannel(channelId) { it.copy(soloed = !it.soloed) }

    fun setMasterFader(db: Float) {
        _uiState.update { it.copy(master = it.master.copy(faderDb = db.coerceIn(-60f, 10f))) }
        syncEngine()
        schedulePersist()
    }

    fun togglePlay(channelId: Int) {
        updateChannel(channelId) { it.copy(isPlaying = !it.isPlaying) }
        if (!_uiState.value.isEngineRunning) engine.start()
        syncBackgroundService()
    }

    fun pauseChannel(channelId: Int) {
        updateChannel(channelId) { it.copy(isPlaying = false) }
        syncBackgroundService()
    }

    fun pauseAllOnUnplug() {
        if (!_uiState.value.preferences.pauseOnHeadsetUnplug) return
        _uiState.update { state ->
            state.copy(
                channels = state.channels.map { it.copy(isPlaying = false) },
                statusBanner = "Headset dicabut — playback dijeda otomatis"
            )
        }
        syncEngine()
        syncBackgroundService()
    }

    fun stopChannel(channelId: Int) {
        engine.resetChannelPlayHead(channelId)
        updateChannel(channelId) { it.copy(isPlaying = false, positionMs = 0L) }
        syncBackgroundService()
    }

    fun seekChannel(channelId: Int, posMs: Long) {
        engine.seekChannel(channelId, posMs)
        updateChannel(channelId) { it.copy(positionMs = posMs) }
    }

    fun nextTrack(channelId: Int) {
        val ch = _uiState.value.channels.getOrNull(channelId) ?: return
        if (ch.queue.isEmpty()) return
        val next = if (ch.shuffleEnabled && ch.queue.size > 1) {
            (ch.queue.indices - ch.currentTrackIndex).random()
        } else {
            (ch.currentTrackIndex + 1) % ch.queue.size
        }
        selectTrackInQueue(channelId, next)
    }

    fun prevTrack(channelId: Int) {
        val ch = _uiState.value.channels.getOrNull(channelId) ?: return
        if (ch.queue.isEmpty()) return
        val prev = if (ch.currentTrackIndex > 0) ch.currentTrackIndex - 1 else ch.queue.lastIndex
        selectTrackInQueue(channelId, prev)
    }

    fun toggleShuffle(channelId: Int) = updateChannel(channelId) { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    fun toggleRepeat(channelId: Int) = updateChannel(channelId) { it.copy(repeatEnabled = !it.repeatEnabled) }

    fun selectTrackInQueue(channelId: Int, index: Int) {
        val ch = _uiState.value.channels.getOrNull(channelId) ?: return
        val item = ch.queue.getOrNull(index) ?: return
        engine.resetChannelPlayHead(channelId)
        updateChannel(channelId) {
            it.copy(
                currentTrackIndex = index,
                sourceType = item.sourceType,
                selectedInputSource = if (item.sourceType == ChannelSourceType.AUDIO_FILE) {
                    InputSourceOption.FILE_LAGU
                } else {
                    InputSourceOption.MUSIC_INTERNAL
                },
                durationMs = item.durationMs,
                positionMs = 0L,
                isPlaying = true
            )
        }
        syncBackgroundService()
    }

    fun importAudioFiles(channelId: Int, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val added = uris.map { uri ->
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val id = "file_${UUID.randomUUID()}"
            val (title, durationMs) = AudioDecoder.resolveQuickMetadata(appContext, uri)
            // Cache locally in background without interrupting or delaying immediate playback
            persistScope.launch {
                AudioDecoder.copyUriInBackground(appContext, uri, id)
            }
            TrackItem(
                id = id,
                title = title,
                subtitle = "Lokal Offline • Siap Putar",
                durationMs = durationMs,
                sourceType = ChannelSourceType.AUDIO_FILE,
                uriString = uri.toString()
            )
        }

        engine.resetChannelPlayHead(channelId)
        updateChannel(channelId) { ch ->
            val idx = ch.queue.size
            val nextQ = ch.queue + added
            ch.copy(
                selectedInputSource = InputSourceOption.FILE_LAGU,
                sourceType = ChannelSourceType.AUDIO_FILE,
                queue = nextQ,
                currentTrackIndex = idx,
                durationMs = added.first().durationMs,
                positionMs = 0L,
                isPlaying = true
            )
        }
        _uiState.update {
            it.copy(
                isImportingAudio = false,
                statusBanner = if (added.size == 1) {
                    "${added.first().title} langsung diputar di CH ${channelId + 1}"
                } else {
                    "${added.size} file lagu langsung diputar di CH ${channelId + 1}"
                }
            )
        }
        if (!_uiState.value.isEngineRunning) engine.start()
        syncBackgroundService()
        schedulePersist()
    }

    fun removeTrackFromQueue(channelId: Int, trackId: String) {
        val ch = _uiState.value.channels.getOrNull(channelId) ?: return
        val target = ch.queue.firstOrNull { it.id == trackId } ?: return
        if (target.sourceType != ChannelSourceType.AUDIO_FILE) return
        AudioDecoder.deleteOfflineTrackFile(target.uriString)
        updateChannel(channelId) { current ->
            val newQueue = current.queue.filterNot { it.id == trackId }
            val safeIdx = current.currentTrackIndex.coerceIn(0, (newQueue.size - 1).coerceAtLeast(0))
            val active = newQueue.getOrNull(safeIdx)
            current.copy(
                queue = newQueue,
                currentTrackIndex = safeIdx,
                sourceType = active?.sourceType ?: ChannelSourceType.DRUM_GROOVE,
                selectedInputSource = if (active?.sourceType == ChannelSourceType.AUDIO_FILE) {
                    InputSourceOption.FILE_LAGU
                } else {
                    InputSourceOption.MUSIC_INTERNAL
                },
                durationMs = active?.durationMs ?: 9600L,
                positionMs = 0L
            )
        }
        engine.resetChannelPlayHead(channelId)
    }

    private fun advanceTrack(channelId: Int) {
        val ch = _uiState.value.channels.getOrNull(channelId) ?: return
        if (ch.queue.isEmpty()) return
        val repeatThis = if (channelId == 0) _uiState.value.preferences.repeatCh1 else _uiState.value.preferences.repeatCh2
        if (ch.repeatEnabled || repeatThis) {
            if (ch.queue.size > 1) {
                nextTrack(channelId)
            }
        } else {
            stopChannel(channelId)
        }
    }

    // Virtual Rack & EQX-31
    fun toggleEqxBypass() {
        _uiState.update { s ->
            val nextEnabled = !s.eqx.enabled
            s.copy(
                eqx = s.eqx.copy(enabled = nextEnabled),
                rackModules = s.rackModules.map {
                    if (it.type == RackGearType.EQX_GRAPHIC) it.copy(bypassed = !nextEnabled) else it
                }
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun setEqxBand(channel: Int, bandIdx: Int, db: Float) {
        _uiState.update { s ->
            val clamped = db.coerceIn(-12f, 12f)
            val eqx = if (channel == 0) {
                val list = s.eqx.ch1BandsDb.toMutableList().apply { if (bandIdx in indices) set(bandIdx, clamped) }
                s.eqx.copy(ch1BandsDb = list, selectedPreset = "Custom")
            } else {
                val list = s.eqx.ch2BandsDb.toMutableList().apply { if (bandIdx in indices) set(bandIdx, clamped) }
                s.eqx.copy(ch2BandsDb = list, selectedPreset = "Custom")
            }
            s.copy(eqx = eqx)
        }
        syncEngine()
        schedulePersist()
    }

    fun setEqxLevel(channel: Int, db: Float) {
        _uiState.update { s ->
            val c = db.coerceIn(-12f, 12f)
            s.copy(
                eqx = if (channel == 0) s.eqx.copy(ch1LevelDb = c) else s.eqx.copy(ch2LevelDb = c)
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun toggleParametricEq() {
        _uiState.update { s ->
            s.copy(eqx = s.eqx.copy(parametricEnabled = !s.eqx.parametricEnabled))
        }
        syncEngine()
        schedulePersist()
    }

    fun setParametricBand(bandIdx: Int, freqHz: Float? = null, q: Float? = null, gainDb: Float? = null) {
        _uiState.update { s ->
            val bands = s.eqx.parametricBands.toMutableList()
            val cur = bands.getOrNull(bandIdx) ?: return@update s
            bands[bandIdx] = cur.copy(
                freqHz = (freqHz ?: cur.freqHz).coerceIn(25f, 18000f),
                q = (q ?: cur.q).coerceIn(0.4f, 6.0f),
                gainDb = (gainDb ?: cur.gainDb).coerceIn(-12f, 12f)
            )
            s.copy(eqx = s.eqx.copy(parametricBands = bands))
        }
        syncEngine()
        schedulePersist()
    }

    fun resetEqx() {
        _uiState.update { s ->
            s.copy(
                eqx = EqxState(enabled = s.eqx.enabled, parametricEnabled = s.eqx.parametricEnabled),
                statusBanner = "Graphic & Parametric EQ di-reset ke 0 dB"
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun addRackModule(type: RackGearType) {
        _uiState.update { s ->
            if (s.rackModules.size >= 12) return@update s.copy(statusBanner = "Rack penuh (maksimal 12 ACC)")
            val countOfType = s.rackModules.count { it.type == type }
            val nextInst = countOfType + 1
            val newId = if (type == RackGearType.EQX_GRAPHIC && countOfType == 0) {
                "rack_eqx"
            } else {
                "rack_${type.name}_$nextInst"
            }
            val newItem = RackModuleItem(
                id = newId,
                type = type,
                bypassed = false,
                instanceNumber = nextInst
            )
            val nextModules = s.rackModules + newItem
            val nextPatchBay = PatchBayController.syncWithRackModules(
                state = s.patchBay,
                modules = nextModules,
                newlyAddedModule = newItem
            )
            s.copy(
                rackModules = nextModules,
                patchBay = nextPatchBay,
                statusBanner = "${newItem.displayTitle} + slot kabel ditambahkan ke Panel Belakang"
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun removeRackModule(id: String) {
        _uiState.update { s ->
            val nextModules = s.rackModules.filterNot { it.id == id }
            val nextPatchBay = PatchBayController.syncWithRackModules(
                state = s.patchBay,
                modules = nextModules,
                newlyAddedModule = null
            )
            s.copy(
                rackModules = nextModules,
                patchBay = nextPatchBay
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun toggleRackModuleBypass(id: String) {
        val target = _uiState.value.rackModules.find { it.id == id } ?: return
        if (target.id == "rack_eqx") {
            toggleEqxBypass()
            return
        }
        _uiState.update { s ->
            val next = s.rackModules.map { if (it.id == id) it.copy(bypassed = !it.bypassed) else it }
            val dynOrLimActive = next.any {
                (it.type == RackGearType.ZQX_DYNAMICS || it.type == RackGearType.BRICKWALL_LIMITER) && !it.bypassed
            }
            val enhBypassed = next.filter { it.type == RackGearType.SAFA_ENHANCER }.all { it.bypassed }
            s.copy(
                rackModules = next,
                master = s.master.copy(
                    limiterEnabled = if (next.any { it.type == RackGearType.ZQX_DYNAMICS || it.type == RackGearType.BRICKWALL_LIMITER }) {
                        dynOrLimActive
                    } else s.master.limiterEnabled,
                    enhancerExciter = if (enhBypassed && next.any { it.type == RackGearType.SAFA_ENHANCER }) 0f else s.master.enhancerExciter
                )
            )
        }
        syncEngine()
        schedulePersist()
    }

    fun updateMasterProcessor(transform: (MasterState) -> MasterState) {
        _uiState.update { s -> s.copy(master = transform(s.master)) }
        syncEngine()
        schedulePersist()
    }

    fun setZqxParams(
        threshDb: Float? = null,
        drive: Float? = null,
        width: Float? = null,
        delayMs: Float? = null,
        reverb: Float? = null,
        exciter: Float? = null,
        subDb: Float? = null
    ) {
        _uiState.update { s ->
            s.copy(
                master = s.master.copy(
                    limiterThresholdDb = (threshDb ?: s.master.limiterThresholdDb).coerceIn(-18f, 0f),
                    driveAmount = (drive ?: s.master.driveAmount).coerceIn(0f, 1f),
                    stereoWidth = (width ?: s.master.stereoWidth).coerceIn(0f, 2f),
                    aux1DelayMs = (delayMs ?: s.master.aux1DelayMs).coerceIn(60f, 800f),
                    aux2ReverbDecay = (reverb ?: s.master.aux2ReverbDecay).coerceIn(0.1f, 0.9f),
                    enhancerExciter = (exciter ?: s.master.enhancerExciter).coerceIn(0f, 1f),
                    enhancerSubDb = (subDb ?: s.master.enhancerSubDb).coerceIn(0f, 12f)
                )
            )
        }
        syncEngine()
        schedulePersist()
    }

    // Rear Panel Patch Bay
    fun tapPatchPort(portId: String) {
        _uiState.update { it.copy(patchBay = PatchBayController.tapPort(it.patchBay, portId)) }
        syncEngine()
        schedulePersist()
    }

    fun toggleShowCables() {
        _uiState.update { it.copy(patchBay = it.patchBay.copy(showCables = !it.patchBay.showCables)) }
        schedulePersist()
    }

    fun unplugAllCables() {
        _uiState.update { s ->
            val currentPorts = PatchBayState.portsForModules(s.rackModules)
            if (s.patchBay.cables.isEmpty()) {
                s.copy(
                    patchBay = PatchBayState(
                        ports = currentPorts,
                        cables = PatchBayState.defaultCablesForModules(s.rackModules),
                        statusMessage = "Semua kabel standar disambung ulang"
                    )
                )
            } else {
                s.copy(
                    patchBay = s.patchBay.copy(
                        ports = currentPorts,
                        cables = emptyList(),
                        selectedPortId = null,
                        statusMessage = "Semua kabel dilepas. Sentuh 2 jack untuk menyambung lagi."
                    )
                )
            }
        }
        syncEngine()
        schedulePersist()
    }

    // Reset, Export & Import Settings
    fun resetAllSettings() {
        saveDebounceJob?.cancel()
        viewModelScope.launch {
            AudioDecoder.clearAllOfflineTracks(appContext)
            prefsRepo.resetAll()
            engine.resetChannelPlayHead(0)
            engine.resetChannelPlayHead(1)
            engine.clearClips()
            val defaultRack = listOf(RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = false))
            val defaultPrefs = MixerPreferences()
            _uiState.update { s ->
                s.copy(
                    channels = MixerUiState.defaultChannels(),
                    master = MasterState(),
                    eqx = EqxState(),
                    rackModules = defaultRack,
                    patchBay = PatchBayState(),
                    preferences = defaultPrefs,
                    forceSpeakerOutput = false,
                    isStateLoaded = true,
                    statusBanner = "Semua settingan berhasil di-reset ke bawaan pabrik"
                )
            }
            persistNowInternal()
            syncEngine()
            syncBackgroundService()
        }
    }

    fun exportSettingsToUri(uri: Uri) {
        viewModelScope.launch {
            val json = MixerSnapshotCodec.encode(buildCurrentSnapshot())
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("OutputStream null")
                }.isSuccess
            }
            _uiState.update {
                it.copy(
                    statusBanner = if (ok) "Settingan berhasil di-export ke file JSON" else "Gagal meng-export settingan"
                )
            }
        }
    }

    fun importSettingsFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawText = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val snap = rawText?.let { MixerSnapshotCodec.decode(it) }
            if (snap == null) {
                _uiState.update { it.copy(statusBanner = "File settingan tidak valid atau rusak") }
                return@launch
            }
            prefsRepo.applyPreferences(snap.preferences)
            applySnapshotToUi(snap, overridePrefs = snap.preferences)
            resolveOfflineTrackUrisOnStartup()
            persistNowInternal()
            syncEngine()
            syncBackgroundService()
            _uiState.update { it.copy(statusBanner = "Settingan berhasil di-import!") }
        }
    }

    // Settings & Hardware Controls
    fun restartAudioEngine() {
        engine.restart()
        syncEngine()
        syncBackgroundService()
        refreshDeviceStatus()
        _uiState.update { it.copy(statusBanner = "Audio Engine berhasil di-restart") }
    }

    fun refreshDeviceStatus() {
        _uiState.update {
            it.copy(
                outputDevices = engine.queryOutputDevices(),
                hwMetrics = engine.queryHardwareMetrics(),
                mediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
                mediaMaxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            )
        }
    }

    fun setMediaVolume(vol: Int) {
        val clamped = vol.coerceIn(0, _uiState.value.mediaMaxVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        _uiState.update { it.copy(mediaVolume = clamped) }
    }

    fun toggleForceSpeakerOutput() {
        val next = !_uiState.value.forceSpeakerOutput
        _uiState.update {
            it.copy(
                forceSpeakerOutput = next,
                master = it.master.copy(
                    selectedOutput = if (next) OutputMasterOption.SPEAKER_INTERNAL else it.master.selectedOutput
                ),
                statusBanner = if (next) "Output diarahkan ke Speaker HP" else "Mengikuti routing audio sistem"
            )
        }
        schedulePersist()
    }

    fun setBooleanPref(keyName: String, value: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateBoolean(keyName, value)
        }
    }

    fun setAnalyzerMode(mode: AnalyzerMode) {
        viewModelScope.launch { prefsRepo.setAnalyzerMode(mode) }
    }

    fun clearClips() = engine.clearClips()
    fun dismissBanner() = _uiState.update { it.copy(statusBanner = null) }

    fun stopBackgroundAndEngine() {
        persistNow()
        MixerBackgroundService.stop(appContext)
        engine.stop()
    }

    private fun updateChannel(channelId: Int, transform: (ChannelState) -> ChannelState) {
        _uiState.update { s ->
            s.copy(channels = s.channels.map { if (it.id == channelId) transform(it) else it })
        }
        syncEngine()
        schedulePersist()
    }

    private fun syncEngine() {
        val s = _uiState.value
        engine.updateState(
            channels = s.channels,
            master = s.master,
            eqx = s.eqx,
            routing = s.patchBay.resolve(),
            bufferFrames = s.preferences.bufferFrames,
            syncCh1Ch2 = s.preferences.syncCh1Ch2,
            rackModules = s.rackModules
        )
    }

    override fun onCleared() {
        super.onCleared()
        persistNow()
        if (!_uiState.value.preferences.backgroundPlayback) {
            MixerBackgroundService.stop(appContext)
            engine.stop()
        }
    }
}
