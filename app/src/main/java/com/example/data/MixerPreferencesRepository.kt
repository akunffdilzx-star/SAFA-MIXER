package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.AnalyzerMode
import com.example.audio.FaderSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mixerDataStore: DataStore<Preferences> by preferencesDataStore(name = "safa_mixer_prefs")

data class MixerPreferences(
    val faderSkin: FaderSkin = FaderSkin.TITANIUM,
    val analyzerMode: AnalyzerMode = AnalyzerMode.BARS,
    val peakHoldEnabled: Boolean = true,
    val bufferFrames: Int = 384,
    val syncCh1Ch2: Boolean = false,
    val repeatCh1: Boolean = true,
    val repeatCh2: Boolean = true,
    val pauseOnHeadsetUnplug: Boolean = true,
    val keepScreenOn: Boolean = false,
    val maxBrightness: Boolean = false,
    val fullscreenMode: Boolean = false,
    val openOnPlayback: Boolean = false,
    val confirmBeforeExit: Boolean = true,
    val stageMode: Boolean = false,
    val backgroundPlayback: Boolean = true
)

class MixerPreferencesRepository(private val context: Context) {

    private object Keys {
        val FADER_SKIN = stringPreferencesKey("fader_skin")
        val ANALYZER_MODE = stringPreferencesKey("analyzer_mode")
        val PEAK_HOLD = booleanPreferencesKey("peak_hold")
        val BUFFER_FRAMES = intPreferencesKey("buffer_frames")
        val SYNC_CH1_CH2 = booleanPreferencesKey("sync_ch1_ch2")
        val REPEAT_CH1 = booleanPreferencesKey("repeat_ch1")
        val REPEAT_CH2 = booleanPreferencesKey("repeat_ch2")
        val PAUSE_UNPLUG = booleanPreferencesKey("pause_unplug")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val MAX_BRIGHTNESS = booleanPreferencesKey("max_brightness")
        val FULLSCREEN = booleanPreferencesKey("fullscreen")
        val OPEN_PLAYBACK = booleanPreferencesKey("open_playback")
        val CONFIRM_EXIT = booleanPreferencesKey("confirm_exit")
        val STAGE_MODE = booleanPreferencesKey("stage_mode")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val MIXER_SNAPSHOT_JSON = stringPreferencesKey("mixer_snapshot_json")
    }

    val preferencesFlow: Flow<MixerPreferences> = context.mixerDataStore.data.map { p ->
        parsePreferences(p)
    }

    private fun parsePreferences(p: Preferences): MixerPreferences {
        return MixerPreferences(
            faderSkin = p[Keys.FADER_SKIN]?.let { runCatching { FaderSkin.valueOf(it) }.getOrNull() }
                ?: FaderSkin.TITANIUM,
            analyzerMode = p[Keys.ANALYZER_MODE]?.let { runCatching { AnalyzerMode.valueOf(it) }.getOrNull() }
                ?: AnalyzerMode.BARS,
            peakHoldEnabled = p[Keys.PEAK_HOLD] ?: true,
            bufferFrames = p[Keys.BUFFER_FRAMES] ?: 384,
            syncCh1Ch2 = p[Keys.SYNC_CH1_CH2] ?: false,
            repeatCh1 = p[Keys.REPEAT_CH1] ?: true,
            repeatCh2 = p[Keys.REPEAT_CH2] ?: true,
            pauseOnHeadsetUnplug = p[Keys.PAUSE_UNPLUG] ?: true,
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: false,
            maxBrightness = p[Keys.MAX_BRIGHTNESS] ?: false,
            fullscreenMode = p[Keys.FULLSCREEN] ?: false,
            openOnPlayback = p[Keys.OPEN_PLAYBACK] ?: false,
            confirmBeforeExit = p[Keys.CONFIRM_EXIT] ?: true,
            stageMode = p[Keys.STAGE_MODE] ?: false,
            backgroundPlayback = p[Keys.BACKGROUND_PLAYBACK] ?: true
        )
    }

    suspend fun updateBoolean(keyName: String, value: Boolean) {
        val key = when (keyName) {
            "peak_hold" -> Keys.PEAK_HOLD
            "sync_ch1_ch2" -> Keys.SYNC_CH1_CH2
            "repeat_ch1" -> Keys.REPEAT_CH1
            "repeat_ch2" -> Keys.REPEAT_CH2
            "pause_unplug" -> Keys.PAUSE_UNPLUG
            "keep_screen_on" -> Keys.KEEP_SCREEN_ON
            "max_brightness" -> Keys.MAX_BRIGHTNESS
            "fullscreen" -> Keys.FULLSCREEN
            "open_playback" -> Keys.OPEN_PLAYBACK
            "confirm_exit" -> Keys.CONFIRM_EXIT
            "stage_mode" -> Keys.STAGE_MODE
            "background_playback" -> Keys.BACKGROUND_PLAYBACK
            else -> return
        }
        context.mixerDataStore.edit { it[key] = value }
    }

    suspend fun applyPreferences(prefs: MixerPreferences) {
        context.mixerDataStore.edit {
            it[Keys.FADER_SKIN] = prefs.faderSkin.name
            it[Keys.ANALYZER_MODE] = prefs.analyzerMode.name
            it[Keys.PEAK_HOLD] = prefs.peakHoldEnabled
            it[Keys.BUFFER_FRAMES] = prefs.bufferFrames
            it[Keys.SYNC_CH1_CH2] = prefs.syncCh1Ch2
            it[Keys.REPEAT_CH1] = prefs.repeatCh1
            it[Keys.REPEAT_CH2] = prefs.repeatCh2
            it[Keys.PAUSE_UNPLUG] = prefs.pauseOnHeadsetUnplug
            it[Keys.KEEP_SCREEN_ON] = prefs.keepScreenOn
            it[Keys.MAX_BRIGHTNESS] = prefs.maxBrightness
            it[Keys.FULLSCREEN] = prefs.fullscreenMode
            it[Keys.OPEN_PLAYBACK] = prefs.openOnPlayback
            it[Keys.CONFIRM_EXIT] = prefs.confirmBeforeExit
            it[Keys.STAGE_MODE] = prefs.stageMode
            it[Keys.BACKGROUND_PLAYBACK] = prefs.backgroundPlayback
        }
    }

    suspend fun setAnalyzerMode(mode: AnalyzerMode) {
        context.mixerDataStore.edit { it[Keys.ANALYZER_MODE] = mode.name }
    }

    suspend fun setBufferFrames(frames: Int) {
        context.mixerDataStore.edit { it[Keys.BUFFER_FRAMES] = frames }
    }

    suspend fun saveSnapshotJson(json: String) {
        context.mixerDataStore.edit { it[Keys.MIXER_SNAPSHOT_JSON] = json }
    }

    suspend fun loadInitialState(): Pair<MixerPreferences, String?> {
        val prefs = context.mixerDataStore.data.first()
        return parsePreferences(prefs) to prefs[Keys.MIXER_SNAPSHOT_JSON]
    }

    suspend fun resetAll() {
        context.mixerDataStore.edit { it.clear() }
    }
}
