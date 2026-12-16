package com.example.audio

enum class ChannelSourceType(val displayName: String, val shortTag: String) {
    DRUM_GROOVE("Full Koploin • Internal Beat", "DRUMS"),
    BASS_SYNTH("Deep Sub Bass • Internal Synth", "BASS"),
    WARM_PAD("Warm Pad • Internal Synth", "PAD"),
    TEST_TONE_440("440Hz Calibration Tone", "440Hz"),
    PINK_NOISE("Pink Noise Generator", "NOISE"),
    AUDIO_FILE("File Lagu Lokal", "FILE"),
    MICROPHONE("Microphone Live", "MIC")
}

enum class InputSourceOption(val label: String) {
    MUSIC_INTERNAL("Music Internal"),
    FILE_LAGU("File Lagu"),
    MICROPHONE("Microphone"),
    EXT_IN("EXT IN")
}

enum class OutputMasterOption(val label: String) {
    SPEAKER_INTERNAL("Speaker Internal"),
    HEADPHONE_JACK("Headphone / Jack 3.5mm"),
    USB_AUDIO("USB Audio")
}

enum class LoopMode(val label: String) {
    OFF("No Loop"),
    REPEAT_ONE("Loop 1"),
    REPEAT_ALL("Ulang")
}

enum class FaderSkin(val displayName: String) {
    GOLD("Cobalt Blue"),
    CRIMSON("Studio Crimson"),
    TITANIUM("Brushed Silver")
}

enum class AnalyzerMode(val displayName: String) {
    BARS("RTA Bars"),
    CURVE("Spectrum Curve"),
    MIRROR("Mirror Stereo")
}

enum class RackGearType(val title: String, val subtitle: String) {
    EQX_GRAPHIC("EQX-31 PRO", "GRAPHIC 31-BAND & PARAMETRIC EQ"),
    ACTIVE_CROSSOVER("XOVER-3W", "ACTIVE 3-WAY CROSSOVER"),
    SAFA_ENHANCER("SONIC-B", "SONIC MAXIMIZER & EXCITER"),
    ZQX_DYNAMICS("COMP-PRO", "STUDIO VCA COMPRESSOR"),
    BRICKWALL_LIMITER("LIMIT-X1", "BRICKWALL PEAK LIMITER"),
    NOISE_GATE("GATE-PRO", "DYNAMIC NOISE GATE"),
    DLMS_PROCESSOR("DLMS-48", "DIGITAL LOUDSPEAKER MANAGEMENT"),
    ZQ_REVERB_DELAY("MFX-DSP", "MULTI-EFFECTS PROCESSOR"),
    SUBHARMONIC_SYNTH("SUB-GEN", "SUBHARMONIC BASS SYNTHESIZER"),
    MATRIX_ZONE_MIXER("MTX-4Z", "MATRIX & ZONE MIXER"),
    DIGITAL_STAGEBOX("STAGE-D16", "DIGITAL SNAKE / STAGEBOX"),
    RTA_ANALYZER("RTA-32", "REAL-TIME SPECTRUM ANALYZER")
}

data class RackModuleItem(
    val id: String,
    val type: RackGearType,
    val bypassed: Boolean = false,
    val instanceNumber: Int = 1
) {
    val displayTitle: String
        get() = if (instanceNumber <= 1) type.title else "${type.title} #$instanceNumber"
}

data class TrackItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationMs: Long,
    val sourceType: ChannelSourceType,
    val uriString: String? = null
)

data class ChannelState(
    val id: Int,
    val name: String,
    val subtitle: String,
    val selectedInputSource: InputSourceOption = InputSourceOption.MUSIC_INTERNAL,
    val sourceType: ChannelSourceType,
    val faderDb: Float = 0f,
    val gainDb: Float = 0f,
    val pan: Float = 0f,
    val eqHighDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqLowDb: Float = 0f,
    val aux1Db: Float = -28f,
    val aux2Db: Float = -14f,
    val muted: Boolean = false,
    val soloed: Boolean = false,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = true,
    val positionMs: Long = 0L,
    val durationMs: Long = 9600L,
    val queue: List<TrackItem> = emptyList(),
    val currentTrackIndex: Int = 0,
    val peakLevelL: Float = 0f,
    val peakLevelR: Float = 0f,
    val clipped: Boolean = false
)

data class ParametricBand(
    val freqHz: Float,
    val q: Float,
    val gainDb: Float
)

data class MasterState(
    val faderDb: Float = 0f,
    val outputLevelPercent: Int = 100,
    val selectedOutput: OutputMasterOption = OutputMasterOption.SPEAKER_INTERNAL,
    // Compressor & Limiter
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -1.0f,
    val compThresholdDb: Float = -14.0f,
    val compRatio: Float = 4.0f,
    val compMakeupDb: Float = 2.0f,
    val driveAmount: Float = 0.08f,
    val stereoWidth: Float = 1.0f,
    // Noise Gate
    val gateThresholdDb: Float = -48.0f,
    val gateAttenDb: Float = -40.0f,
    // Multi-Effects Processor
    val aux1DelayMs: Float = 260f,
    val aux2ReverbDecay: Float = 0.52f,
    val mfxChorusMix: Float = 0.25f,
    val mfxPreset: String = "Hall + Echo",
    // Sonic Maximizer & Subharmonic Synth
    val enhancerExciter: Float = 0.25f,
    val enhancerSubDb: Float = 0f,
    val subHarmonicMix: Float = 0.35f,
    val subHarmonicFreqHz: Float = 56f,
    // Active Crossover
    val xoverLowHz: Float = 110f,
    val xoverHighHz: Float = 2800f,
    val xoverSubGainDb: Float = 1.5f,
    // DLMS 4-Way Speaker Management
    val dlmsSubDelayMs: Float = 0f,
    val dlmsHighGainDb: Float = 0f,
    val dlmsPhaseInvert: Boolean = false,
    // Matrix / Zone Mixer
    val zoneFohPercent: Int = 100,
    val zoneMonitorPercent: Int = 80,
    val zoneSideFillPercent: Int = 75,
    val zoneLobbyPercent: Int = 60,
    // Digital Snake / Stagebox
    val stageboxPhantom48v: Boolean = false,
    val stageboxPad20db: Boolean = false,
    val stageboxSampleRate: String = "48kHz AES50",
    // Live Telemetry
    val peakLevelL: Float = 0f,
    val peakLevelR: Float = 0f,
    val clippedL: Boolean = false,
    val clippedR: Boolean = false,
    val gainReductionDb: Float = 0f
)

data class EqxState(
    val enabled: Boolean = true,
    val ch1BandsDb: List<Float> = List(31) { 0f },
    val ch2BandsDb: List<Float> = List(31) { 0f },
    val ch1LevelDb: Float = 0f,
    val ch2LevelDb: Float = 0f,
    val selectedPreset: String = "Flat",
    val parametricEnabled: Boolean = true,
    val parametricBands: List<ParametricBand> = defaultParametricBands()
) {
    companion object {
        fun defaultParametricBands(): List<ParametricBand> = listOf(
            ParametricBand(freqHz = 80f, q = 1.1f, gainDb = 0f),
            ParametricBand(freqHz = 360f, q = 1.4f, gainDb = 0f),
            ParametricBand(freqHz = 2400f, q = 1.4f, gainDb = 0f),
            ParametricBand(freqHz = 9500f, q = 1.0f, gainDb = 0f)
        )

        val FREQ_LABELS_31 = listOf(
            "20", "25", "31.5", "40", "50", "63", "80", "100", "125", "160",
            "200", "250", "315", "400", "500", "630", "800", "1K", "1.25K", "1.6K",
            "2K", "2.5K", "3.15K", "4K", "5K", "6.3K", "8K", "10K", "12.5K", "16K", "20K"
        )
        val FREQUENCIES_HZ_31 = floatArrayOf(
            20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
            200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
            2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
        )
        val DSP_BAND_INDICES = intArrayOf(1, 4, 7, 10, 13, 17, 20, 23, 26, 29)
    }
}

data class OutputDeviceSummary(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val sampleRates: String,
    val isBluetooth: Boolean,
    val isWiredOrUsb: Boolean,
    val isActive: Boolean
)
