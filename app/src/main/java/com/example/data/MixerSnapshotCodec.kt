package com.example.data

import com.example.audio.AnalyzerMode
import com.example.audio.ChannelSourceType
import com.example.audio.ChannelState
import com.example.audio.EqxState
import com.example.audio.FaderSkin
import com.example.audio.InputSourceOption
import com.example.audio.MasterState
import com.example.audio.OutputMasterOption
import com.example.audio.ParametricBand
import com.example.audio.RackGearType
import com.example.audio.RackModuleItem
import com.example.audio.TrackItem
import com.example.routing.PatchBayState
import com.example.routing.PatchCable

data class ImportedTrackSnapshot(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationMs: Long,
    val uriString: String
)

data class ChannelSnapshot(
    val id: Int,
    val selectedInputSource: String,
    val sourceType: String,
    val faderDb: Float,
    val gainDb: Float,
    val pan: Float,
    val eqHighDb: Float,
    val eqMidDb: Float,
    val eqLowDb: Float,
    val aux1Db: Float,
    val aux2Db: Float,
    val muted: Boolean,
    val soloed: Boolean,
    val shuffleEnabled: Boolean,
    val repeatEnabled: Boolean,
    val currentTrackIndex: Int,
    val importedTracks: List<ImportedTrackSnapshot> = emptyList()
)

data class MasterSnapshot(
    val faderDb: Float,
    val outputLevelPercent: Int,
    val selectedOutput: String,
    val limiterEnabled: Boolean,
    val limiterThresholdDb: Float,
    val compThresholdDb: Float = -14.0f,
    val compRatio: Float = 4.0f,
    val compMakeupDb: Float = 2.0f,
    val driveAmount: Float,
    val stereoWidth: Float,
    val gateThresholdDb: Float = -48.0f,
    val gateAttenDb: Float = -40.0f,
    val aux1DelayMs: Float,
    val aux2ReverbDecay: Float,
    val mfxChorusMix: Float = 0.25f,
    val mfxPreset: String = "Hall + Echo",
    val enhancerExciter: Float,
    val enhancerSubDb: Float,
    val subHarmonicMix: Float = 0.35f,
    val subHarmonicFreqHz: Float = 56f,
    val xoverLowHz: Float = 110f,
    val xoverHighHz: Float = 2800f,
    val xoverSubGainDb: Float = 1.5f,
    val dlmsSubDelayMs: Float = 0f,
    val dlmsHighGainDb: Float = 0f,
    val dlmsPhaseInvert: Boolean = false,
    val zoneFohPercent: Int = 100,
    val zoneMonitorPercent: Int = 80,
    val zoneSideFillPercent: Int = 75,
    val zoneLobbyPercent: Int = 60,
    val stageboxPhantom48v: Boolean = false,
    val stageboxPad20db: Boolean = false,
    val stageboxSampleRate: String = "48kHz AES50"
)

data class ParametricBandSnapshot(
    val freqHz: Float,
    val q: Float,
    val gainDb: Float
)

data class EqxSnapshot(
    val enabled: Boolean,
    val ch1BandsDb: List<Float>,
    val ch2BandsDb: List<Float>,
    val ch1LevelDb: Float,
    val ch2LevelDb: Float,
    val selectedPreset: String,
    val parametricEnabled: Boolean = true,
    val parametricBands: List<ParametricBandSnapshot> = emptyList()
)

data class RackModuleSnapshot(
    val id: String,
    val type: String,
    val bypassed: Boolean,
    val instanceNumber: Int
)

data class PatchCableSnapshot(
    val id: String,
    val fromPortId: String,
    val toPortId: String,
    val colorIndex: Int
)

data class MixerSnapshot(
    val version: Int = 1,
    val channels: List<ChannelSnapshot>,
    val master: MasterSnapshot,
    val eqx: EqxSnapshot,
    val rackModules: List<RackModuleSnapshot>,
    val patchCables: List<PatchCableSnapshot>,
    val showCables: Boolean,
    val forceSpeakerOutput: Boolean,
    val preferences: MixerPreferences
)

object MixerSnapshotCodec {

    fun fromState(
        channels: List<ChannelState>,
        master: MasterState,
        eqx: EqxState,
        rackModules: List<RackModuleItem>,
        patchBay: PatchBayState,
        forceSpeakerOutput: Boolean,
        preferences: MixerPreferences
    ): MixerSnapshot {
        return MixerSnapshot(
            version = 1,
            channels = channels.take(2).map { ch ->
                ChannelSnapshot(
                    id = ch.id,
                    selectedInputSource = ch.selectedInputSource.name,
                    sourceType = ch.sourceType.name,
                    faderDb = ch.faderDb,
                    gainDb = ch.gainDb,
                    pan = ch.pan,
                    eqHighDb = ch.eqHighDb,
                    eqMidDb = ch.eqMidDb,
                    eqLowDb = ch.eqLowDb,
                    aux1Db = ch.aux1Db,
                    aux2Db = ch.aux2Db,
                    muted = ch.muted,
                    soloed = ch.soloed,
                    shuffleEnabled = ch.shuffleEnabled,
                    repeatEnabled = ch.repeatEnabled,
                    currentTrackIndex = ch.currentTrackIndex,
                    importedTracks = ch.queue.mapNotNull { t ->
                        if (t.sourceType == ChannelSourceType.AUDIO_FILE && !t.uriString.isNullOrBlank()) {
                            ImportedTrackSnapshot(t.id, t.title, t.subtitle, t.durationMs, t.uriString)
                        } else null
                    }
                )
            },
            master = MasterSnapshot(
                faderDb = master.faderDb,
                outputLevelPercent = master.outputLevelPercent,
                selectedOutput = master.selectedOutput.name,
                limiterEnabled = master.limiterEnabled,
                limiterThresholdDb = master.limiterThresholdDb,
                compThresholdDb = master.compThresholdDb,
                compRatio = master.compRatio,
                compMakeupDb = master.compMakeupDb,
                driveAmount = master.driveAmount,
                stereoWidth = master.stereoWidth,
                gateThresholdDb = master.gateThresholdDb,
                gateAttenDb = master.gateAttenDb,
                aux1DelayMs = master.aux1DelayMs,
                aux2ReverbDecay = master.aux2ReverbDecay,
                mfxChorusMix = master.mfxChorusMix,
                mfxPreset = master.mfxPreset,
                enhancerExciter = master.enhancerExciter,
                enhancerSubDb = master.enhancerSubDb,
                subHarmonicMix = master.subHarmonicMix,
                subHarmonicFreqHz = master.subHarmonicFreqHz,
                xoverLowHz = master.xoverLowHz,
                xoverHighHz = master.xoverHighHz,
                xoverSubGainDb = master.xoverSubGainDb,
                dlmsSubDelayMs = master.dlmsSubDelayMs,
                dlmsHighGainDb = master.dlmsHighGainDb,
                dlmsPhaseInvert = master.dlmsPhaseInvert,
                zoneFohPercent = master.zoneFohPercent,
                zoneMonitorPercent = master.zoneMonitorPercent,
                zoneSideFillPercent = master.zoneSideFillPercent,
                zoneLobbyPercent = master.zoneLobbyPercent,
                stageboxPhantom48v = master.stageboxPhantom48v,
                stageboxPad20db = master.stageboxPad20db,
                stageboxSampleRate = master.stageboxSampleRate
            ),
            eqx = EqxSnapshot(
                enabled = eqx.enabled,
                ch1BandsDb = eqx.ch1BandsDb,
                ch2BandsDb = eqx.ch2BandsDb,
                ch1LevelDb = eqx.ch1LevelDb,
                ch2LevelDb = eqx.ch2LevelDb,
                selectedPreset = eqx.selectedPreset,
                parametricEnabled = eqx.parametricEnabled,
                parametricBands = eqx.parametricBands.map { ParametricBandSnapshot(it.freqHz, it.q, it.gainDb) }
            ),
            rackModules = rackModules.map {
                RackModuleSnapshot(it.id, it.type.name, it.bypassed, it.instanceNumber)
            },
            patchCables = patchBay.cables.map {
                PatchCableSnapshot(it.id, it.fromPortId, it.toPortId, it.colorIndex)
            },
            showCables = patchBay.showCables,
            forceSpeakerOutput = forceSpeakerOutput,
            preferences = preferences
        )
    }

    fun applyToChannels(
        baseChannels: List<ChannelState>,
        snapshots: List<ChannelSnapshot>
    ): List<ChannelState> {
        return baseChannels.mapIndexed { idx, base ->
            val snap = snapshots.firstOrNull { it.id == base.id } ?: snapshots.getOrNull(idx) ?: return@mapIndexed base
            val importedItems = snap.importedTracks.map {
                TrackItem(
                    id = it.id,
                    title = it.title,
                    subtitle = it.subtitle,
                    durationMs = it.durationMs.coerceAtLeast(1000L),
                    sourceType = ChannelSourceType.AUDIO_FILE,
                    uriString = it.uriString
                )
            }
            val mergedQueue = base.queue + importedItems.filter { imp ->
                base.queue.none { it.uriString == imp.uriString }
            }
            val safeTrackIdx = snap.currentTrackIndex.coerceIn(0, (mergedQueue.size - 1).coerceAtLeast(0))
            val parsedInput = runCatching { InputSourceOption.valueOf(snap.selectedInputSource) }
                .getOrDefault(base.selectedInputSource)
            val parsedSource = runCatching { ChannelSourceType.valueOf(snap.sourceType) }
                .getOrDefault(base.sourceType)
            val trackDur = mergedQueue.getOrNull(safeTrackIdx)?.durationMs ?: base.durationMs

            base.copy(
                selectedInputSource = parsedInput,
                sourceType = parsedSource,
                faderDb = snap.faderDb.coerceIn(-60f, 10f),
                gainDb = snap.gainDb.coerceIn(-60f, 20f),
                pan = snap.pan.coerceIn(-1f, 1f),
                eqHighDb = snap.eqHighDb.coerceIn(-15f, 15f),
                eqMidDb = snap.eqMidDb.coerceIn(-15f, 15f),
                eqLowDb = snap.eqLowDb.coerceIn(-15f, 15f),
                aux1Db = snap.aux1Db.coerceIn(-60f, 10f),
                aux2Db = snap.aux2Db.coerceIn(-60f, 10f),
                muted = snap.muted,
                soloed = snap.soloed,
                shuffleEnabled = snap.shuffleEnabled,
                repeatEnabled = snap.repeatEnabled,
                queue = mergedQueue,
                currentTrackIndex = safeTrackIdx,
                durationMs = trackDur
            )
        }
    }

    fun applyToMaster(snap: MasterSnapshot): MasterState {
        val outputOpt = runCatching { OutputMasterOption.valueOf(snap.selectedOutput) }
            .getOrDefault(OutputMasterOption.SPEAKER_INTERNAL)
        return MasterState(
            faderDb = snap.faderDb.coerceIn(-60f, 10f),
            outputLevelPercent = snap.outputLevelPercent.coerceIn(0, 100),
            selectedOutput = outputOpt,
            limiterEnabled = snap.limiterEnabled,
            limiterThresholdDb = snap.limiterThresholdDb.coerceIn(-18f, 0f),
            compThresholdDb = snap.compThresholdDb.coerceIn(-36f, 0f),
            compRatio = snap.compRatio.coerceIn(1f, 12f),
            compMakeupDb = snap.compMakeupDb.coerceIn(0f, 12f),
            driveAmount = snap.driveAmount.coerceIn(0f, 1f),
            stereoWidth = snap.stereoWidth.coerceIn(0f, 2f),
            gateThresholdDb = snap.gateThresholdDb.coerceIn(-70f, -15f),
            gateAttenDb = snap.gateAttenDb.coerceIn(-60f, 0f),
            aux1DelayMs = snap.aux1DelayMs.coerceIn(60f, 800f),
            aux2ReverbDecay = snap.aux2ReverbDecay.coerceIn(0.1f, 0.9f),
            mfxChorusMix = snap.mfxChorusMix.coerceIn(0f, 1f),
            mfxPreset = snap.mfxPreset.ifBlank { "Hall + Echo" },
            enhancerExciter = snap.enhancerExciter.coerceIn(0f, 1f),
            enhancerSubDb = snap.enhancerSubDb.coerceIn(0f, 12f),
            subHarmonicMix = snap.subHarmonicMix.coerceIn(0f, 1f),
            subHarmonicFreqHz = snap.subHarmonicFreqHz.coerceIn(32f, 90f),
            xoverLowHz = snap.xoverLowHz.coerceIn(60f, 250f),
            xoverHighHz = snap.xoverHighHz.coerceIn(1200f, 6000f),
            xoverSubGainDb = snap.xoverSubGainDb.coerceIn(-6f, 9f),
            dlmsSubDelayMs = snap.dlmsSubDelayMs.coerceIn(0f, 40f),
            dlmsHighGainDb = snap.dlmsHighGainDb.coerceIn(-6f, 6f),
            dlmsPhaseInvert = snap.dlmsPhaseInvert,
            zoneFohPercent = snap.zoneFohPercent.coerceIn(0, 100),
            zoneMonitorPercent = snap.zoneMonitorPercent.coerceIn(0, 100),
            zoneSideFillPercent = snap.zoneSideFillPercent.coerceIn(0, 100),
            zoneLobbyPercent = snap.zoneLobbyPercent.coerceIn(0, 100),
            stageboxPhantom48v = snap.stageboxPhantom48v,
            stageboxPad20db = snap.stageboxPad20db,
            stageboxSampleRate = snap.stageboxSampleRate.ifBlank { "48kHz AES50" }
        )
    }

    fun applyToEqx(snap: EqxSnapshot): EqxState {
        val ch1 = List(31) { i -> snap.ch1BandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f) }
        val ch2 = List(31) { i -> snap.ch2BandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f) }
        val defaultsP = EqxState.defaultParametricBands()
        val pBands = defaultsP.mapIndexed { idx, def ->
            val saved = snap.parametricBands.getOrNull(idx)
            if (saved != null) {
                ParametricBand(
                    freqHz = saved.freqHz.coerceIn(25f, 18000f),
                    q = saved.q.coerceIn(0.4f, 6.0f),
                    gainDb = saved.gainDb.coerceIn(-12f, 12f)
                )
            } else def
        }
        return EqxState(
            enabled = snap.enabled,
            ch1BandsDb = ch1,
            ch2BandsDb = ch2,
            ch1LevelDb = snap.ch1LevelDb.coerceIn(-12f, 12f),
            ch2LevelDb = snap.ch2LevelDb.coerceIn(-12f, 12f),
            selectedPreset = snap.selectedPreset.ifBlank { "Custom" },
            parametricEnabled = snap.parametricEnabled,
            parametricBands = pBands
        )
    }

    fun applyToRackModules(snaps: List<RackModuleSnapshot>): List<RackModuleItem> {
        val parsed = snaps.take(12).mapNotNull { item ->
            val gear = runCatching { RackGearType.valueOf(item.type) }.getOrNull() ?: return@mapNotNull null
            RackModuleItem(
                id = item.id.ifBlank { "rack_${gear.name}_${item.instanceNumber}" },
                type = gear,
                bypassed = item.bypassed,
                instanceNumber = item.instanceNumber.coerceAtLeast(1)
            )
        }
        return if (parsed.isEmpty()) {
            listOf(RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = false))
        } else {
            parsed
        }
    }

    fun applyToPatchBay(
        modules: List<RackModuleItem>,
        cableSnaps: List<PatchCableSnapshot>,
        showCables: Boolean
    ): PatchBayState {
        val ports = PatchBayState.portsForModules(modules)
        val validIds = ports.map { it.id }.toSet()
        val cables = cableSnaps.mapNotNull { c ->
            if (c.fromPortId in validIds && c.toPortId in validIds) {
                PatchCable(
                    id = c.id.ifBlank { "c_${c.fromPortId}_${c.toPortId}" },
                    fromPortId = c.fromPortId,
                    toPortId = c.toPortId,
                    colorIndex = c.colorIndex.coerceAtLeast(0)
                )
            } else null
        }
        return PatchBayState(
            ports = ports,
            cables = cables,
            showCables = showCables
        )
    }

    fun encode(snapshot: MixerSnapshot): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"app\": \"SafaProMixer\",\n")
        sb.append("  \"version\": ").append(snapshot.version).append(",\n")
        sb.append("  \"forceSpeakerOutput\": ").append(snapshot.forceSpeakerOutput).append(",\n")
        sb.append("  \"showCables\": ").append(snapshot.showCables).append(",\n")

        // Channels
        sb.append("  \"channels\": [\n")
        snapshot.channels.forEachIndexed { idx, ch ->
            sb.append("    {\n")
            sb.append("      \"id\": ").append(ch.id).append(",\n")
            sb.append("      \"selectedInputSource\": ").append(jsonStr(ch.selectedInputSource)).append(",\n")
            sb.append("      \"sourceType\": ").append(jsonStr(ch.sourceType)).append(",\n")
            sb.append("      \"faderDb\": ").append(ch.faderDb).append(",\n")
            sb.append("      \"gainDb\": ").append(ch.gainDb).append(",\n")
            sb.append("      \"pan\": ").append(ch.pan).append(",\n")
            sb.append("      \"eqHighDb\": ").append(ch.eqHighDb).append(",\n")
            sb.append("      \"eqMidDb\": ").append(ch.eqMidDb).append(",\n")
            sb.append("      \"eqLowDb\": ").append(ch.eqLowDb).append(",\n")
            sb.append("      \"aux1Db\": ").append(ch.aux1Db).append(",\n")
            sb.append("      \"aux2Db\": ").append(ch.aux2Db).append(",\n")
            sb.append("      \"muted\": ").append(ch.muted).append(",\n")
            sb.append("      \"soloed\": ").append(ch.soloed).append(",\n")
            sb.append("      \"shuffleEnabled\": ").append(ch.shuffleEnabled).append(",\n")
            sb.append("      \"repeatEnabled\": ").append(ch.repeatEnabled).append(",\n")
            sb.append("      \"currentTrackIndex\": ").append(ch.currentTrackIndex).append(",\n")
            sb.append("      \"importedTracks\": [")
            ch.importedTracks.forEachIndexed { tIdx, tr ->
                if (tIdx > 0) sb.append(", ")
                sb.append("{")
                sb.append("\"id\":").append(jsonStr(tr.id)).append(",")
                sb.append("\"title\":").append(jsonStr(tr.title)).append(",")
                sb.append("\"subtitle\":").append(jsonStr(tr.subtitle)).append(",")
                sb.append("\"durationMs\":").append(tr.durationMs).append(",")
                sb.append("\"uriString\":").append(jsonStr(tr.uriString))
                sb.append("}")
            }
            sb.append("]\n")
            sb.append("    }").append(if (idx < snapshot.channels.lastIndex) "," else "").append("\n")
        }
        sb.append("  ],\n")

        // Master
        val m = snapshot.master
        sb.append("  \"master\": {\n")
        sb.append("    \"faderDb\": ").append(m.faderDb).append(",\n")
        sb.append("    \"outputLevelPercent\": ").append(m.outputLevelPercent).append(",\n")
        sb.append("    \"selectedOutput\": ").append(jsonStr(m.selectedOutput)).append(",\n")
        sb.append("    \"limiterEnabled\": ").append(m.limiterEnabled).append(",\n")
        sb.append("    \"limiterThresholdDb\": ").append(m.limiterThresholdDb).append(",\n")
        sb.append("    \"compThresholdDb\": ").append(m.compThresholdDb).append(",\n")
        sb.append("    \"compRatio\": ").append(m.compRatio).append(",\n")
        sb.append("    \"compMakeupDb\": ").append(m.compMakeupDb).append(",\n")
        sb.append("    \"driveAmount\": ").append(m.driveAmount).append(",\n")
        sb.append("    \"stereoWidth\": ").append(m.stereoWidth).append(",\n")
        sb.append("    \"gateThresholdDb\": ").append(m.gateThresholdDb).append(",\n")
        sb.append("    \"gateAttenDb\": ").append(m.gateAttenDb).append(",\n")
        sb.append("    \"aux1DelayMs\": ").append(m.aux1DelayMs).append(",\n")
        sb.append("    \"aux2ReverbDecay\": ").append(m.aux2ReverbDecay).append(",\n")
        sb.append("    \"mfxChorusMix\": ").append(m.mfxChorusMix).append(",\n")
        sb.append("    \"mfxPreset\": ").append(jsonStr(m.mfxPreset)).append(",\n")
        sb.append("    \"enhancerExciter\": ").append(m.enhancerExciter).append(",\n")
        sb.append("    \"enhancerSubDb\": ").append(m.enhancerSubDb).append(",\n")
        sb.append("    \"subHarmonicMix\": ").append(m.subHarmonicMix).append(",\n")
        sb.append("    \"subHarmonicFreqHz\": ").append(m.subHarmonicFreqHz).append(",\n")
        sb.append("    \"xoverLowHz\": ").append(m.xoverLowHz).append(",\n")
        sb.append("    \"xoverHighHz\": ").append(m.xoverHighHz).append(",\n")
        sb.append("    \"xoverSubGainDb\": ").append(m.xoverSubGainDb).append(",\n")
        sb.append("    \"dlmsSubDelayMs\": ").append(m.dlmsSubDelayMs).append(",\n")
        sb.append("    \"dlmsHighGainDb\": ").append(m.dlmsHighGainDb).append(",\n")
        sb.append("    \"dlmsPhaseInvert\": ").append(m.dlmsPhaseInvert).append(",\n")
        sb.append("    \"zoneFohPercent\": ").append(m.zoneFohPercent).append(",\n")
        sb.append("    \"zoneMonitorPercent\": ").append(m.zoneMonitorPercent).append(",\n")
        sb.append("    \"zoneSideFillPercent\": ").append(m.zoneSideFillPercent).append(",\n")
        sb.append("    \"zoneLobbyPercent\": ").append(m.zoneLobbyPercent).append(",\n")
        sb.append("    \"stageboxPhantom48v\": ").append(m.stageboxPhantom48v).append(",\n")
        sb.append("    \"stageboxPad20db\": ").append(m.stageboxPad20db).append(",\n")
        sb.append("    \"stageboxSampleRate\": ").append(jsonStr(m.stageboxSampleRate)).append("\n")
        sb.append("  },\n")

        // EQX
        val eq = snapshot.eqx
        sb.append("  \"eqx\": {\n")
        sb.append("    \"enabled\": ").append(eq.enabled).append(",\n")
        sb.append("    \"ch1BandsDb\": [").append(eq.ch1BandsDb.joinToString(",")).append("],\n")
        sb.append("    \"ch2BandsDb\": [").append(eq.ch2BandsDb.joinToString(",")).append("],\n")
        sb.append("    \"ch1LevelDb\": ").append(eq.ch1LevelDb).append(",\n")
        sb.append("    \"ch2LevelDb\": ").append(eq.ch2LevelDb).append(",\n")
        sb.append("    \"selectedPreset\": ").append(jsonStr(eq.selectedPreset)).append(",\n")
        sb.append("    \"parametricEnabled\": ").append(eq.parametricEnabled).append(",\n")
        sb.append("    \"parametricBands\": [")
        eq.parametricBands.forEachIndexed { bIdx, pb ->
            if (bIdx > 0) sb.append(", ")
            sb.append("{\"freqHz\":").append(pb.freqHz)
                .append(",\"q\":").append(pb.q)
                .append(",\"gainDb\":").append(pb.gainDb)
                .append("}")
        }
        sb.append("]\n")
        sb.append("  },\n")

        // Rack Modules
        sb.append("  \"rackModules\": [\n")
        snapshot.rackModules.forEachIndexed { idx, r ->
            sb.append("    {\"id\":").append(jsonStr(r.id))
                .append(",\"type\":").append(jsonStr(r.type))
                .append(",\"bypassed\":").append(r.bypassed)
                .append(",\"instanceNumber\":").append(r.instanceNumber)
                .append("}").append(if (idx < snapshot.rackModules.lastIndex) "," else "").append("\n")
        }
        sb.append("  ],\n")

        // Patch Cables
        sb.append("  \"patchCables\": [\n")
        snapshot.patchCables.forEachIndexed { idx, c ->
            sb.append("    {\"id\":").append(jsonStr(c.id))
                .append(",\"fromPortId\":").append(jsonStr(c.fromPortId))
                .append(",\"toPortId\":").append(jsonStr(c.toPortId))
                .append(",\"colorIndex\":").append(c.colorIndex)
                .append("}").append(if (idx < snapshot.patchCables.lastIndex) "," else "").append("\n")
        }
        sb.append("  ],\n")

        // Preferences
        val p = snapshot.preferences
        sb.append("  \"preferences\": {\n")
        sb.append("    \"faderSkin\": ").append(jsonStr(p.faderSkin.name)).append(",\n")
        sb.append("    \"analyzerMode\": ").append(jsonStr(p.analyzerMode.name)).append(",\n")
        sb.append("    \"peakHoldEnabled\": ").append(p.peakHoldEnabled).append(",\n")
        sb.append("    \"bufferFrames\": ").append(p.bufferFrames).append(",\n")
        sb.append("    \"syncCh1Ch2\": ").append(p.syncCh1Ch2).append(",\n")
        sb.append("    \"repeatCh1\": ").append(p.repeatCh1).append(",\n")
        sb.append("    \"repeatCh2\": ").append(p.repeatCh2).append(",\n")
        sb.append("    \"pauseOnHeadsetUnplug\": ").append(p.pauseOnHeadsetUnplug).append(",\n")
        sb.append("    \"keepScreenOn\": ").append(p.keepScreenOn).append(",\n")
        sb.append("    \"maxBrightness\": ").append(p.maxBrightness).append(",\n")
        sb.append("    \"fullscreenMode\": ").append(p.fullscreenMode).append(",\n")
        sb.append("    \"openOnPlayback\": ").append(p.openOnPlayback).append(",\n")
        sb.append("    \"confirmBeforeExit\": ").append(p.confirmBeforeExit).append(",\n")
        sb.append("    \"stageMode\": ").append(p.stageMode).append(",\n")
        sb.append("    \"backgroundPlayback\": ").append(p.backgroundPlayback).append("\n")
        sb.append("  }\n")

        sb.append("}")
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(rawJson: String): MixerSnapshot? {
        return runCatching {
            val root = MiniJsonParser(rawJson).parseValue() as? Map<String, Any?> ?: return null
            val hasAppMarker = root["app"] == "SafaProMixer" || root["channels"] is List<*> || root["master"] is Map<*, *>
            if (!hasAppMarker) return null

            val version = (root["version"] as? Number)?.toInt() ?: 1
            val forceSpeaker = root["forceSpeakerOutput"] as? Boolean ?: false
            val showCables = root["showCables"] as? Boolean ?: true

            val channelsList = (root["channels"] as? List<*>)?.mapNotNull { item ->
                val obj = item as? Map<String, Any?> ?: return@mapNotNull null
                val imported = (obj["importedTracks"] as? List<*>)?.mapNotNull { tItem ->
                    val tObj = tItem as? Map<String, Any?> ?: return@mapNotNull null
                    ImportedTrackSnapshot(
                        id = tObj["id"] as? String ?: return@mapNotNull null,
                        title = tObj["title"] as? String ?: "Audio Track",
                        subtitle = tObj["subtitle"] as? String ?: "Audio File",
                        durationMs = (tObj["durationMs"] as? Number)?.toLong() ?: 4000L,
                        uriString = tObj["uriString"] as? String ?: return@mapNotNull null
                    )
                }.orEmpty()
                ChannelSnapshot(
                    id = (obj["id"] as? Number)?.toInt() ?: 0,
                    selectedInputSource = obj["selectedInputSource"] as? String ?: InputSourceOption.MUSIC_INTERNAL.name,
                    sourceType = obj["sourceType"] as? String ?: ChannelSourceType.DRUM_GROOVE.name,
                    faderDb = (obj["faderDb"] as? Number)?.toFloat() ?: 0f,
                    gainDb = (obj["gainDb"] as? Number)?.toFloat() ?: 0f,
                    pan = (obj["pan"] as? Number)?.toFloat() ?: 0f,
                    eqHighDb = (obj["eqHighDb"] as? Number)?.toFloat() ?: 0f,
                    eqMidDb = (obj["eqMidDb"] as? Number)?.toFloat() ?: 0f,
                    eqLowDb = (obj["eqLowDb"] as? Number)?.toFloat() ?: 0f,
                    aux1Db = (obj["aux1Db"] as? Number)?.toFloat() ?: -28f,
                    aux2Db = (obj["aux2Db"] as? Number)?.toFloat() ?: -14f,
                    muted = obj["muted"] as? Boolean ?: false,
                    soloed = obj["soloed"] as? Boolean ?: false,
                    shuffleEnabled = obj["shuffleEnabled"] as? Boolean ?: false,
                    repeatEnabled = obj["repeatEnabled"] as? Boolean ?: true,
                    currentTrackIndex = (obj["currentTrackIndex"] as? Number)?.toInt() ?: 0,
                    importedTracks = imported
                )
            }.orEmpty()

            val mObj = root["master"] as? Map<String, Any?> ?: emptyMap()
            val masterSnap = MasterSnapshot(
                faderDb = (mObj["faderDb"] as? Number)?.toFloat() ?: 0f,
                outputLevelPercent = (mObj["outputLevelPercent"] as? Number)?.toInt() ?: 100,
                selectedOutput = mObj["selectedOutput"] as? String ?: OutputMasterOption.SPEAKER_INTERNAL.name,
                limiterEnabled = mObj["limiterEnabled"] as? Boolean ?: true,
                limiterThresholdDb = (mObj["limiterThresholdDb"] as? Number)?.toFloat() ?: -1.0f,
                compThresholdDb = (mObj["compThresholdDb"] as? Number)?.toFloat() ?: -14.0f,
                compRatio = (mObj["compRatio"] as? Number)?.toFloat() ?: 4.0f,
                compMakeupDb = (mObj["compMakeupDb"] as? Number)?.toFloat() ?: 2.0f,
                driveAmount = (mObj["driveAmount"] as? Number)?.toFloat() ?: 0.08f,
                stereoWidth = (mObj["stereoWidth"] as? Number)?.toFloat() ?: 1.0f,
                gateThresholdDb = (mObj["gateThresholdDb"] as? Number)?.toFloat() ?: -48.0f,
                gateAttenDb = (mObj["gateAttenDb"] as? Number)?.toFloat() ?: -40.0f,
                aux1DelayMs = (mObj["aux1DelayMs"] as? Number)?.toFloat() ?: 260f,
                aux2ReverbDecay = (mObj["aux2ReverbDecay"] as? Number)?.toFloat() ?: 0.52f,
                mfxChorusMix = (mObj["mfxChorusMix"] as? Number)?.toFloat() ?: 0.25f,
                mfxPreset = mObj["mfxPreset"] as? String ?: "Hall + Echo",
                enhancerExciter = (mObj["enhancerExciter"] as? Number)?.toFloat() ?: 0.25f,
                enhancerSubDb = (mObj["enhancerSubDb"] as? Number)?.toFloat() ?: 0f,
                subHarmonicMix = (mObj["subHarmonicMix"] as? Number)?.toFloat() ?: 0.35f,
                subHarmonicFreqHz = (mObj["subHarmonicFreqHz"] as? Number)?.toFloat() ?: 56f,
                xoverLowHz = (mObj["xoverLowHz"] as? Number)?.toFloat() ?: 110f,
                xoverHighHz = (mObj["xoverHighHz"] as? Number)?.toFloat() ?: 2800f,
                xoverSubGainDb = (mObj["xoverSubGainDb"] as? Number)?.toFloat() ?: 1.5f,
                dlmsSubDelayMs = (mObj["dlmsSubDelayMs"] as? Number)?.toFloat() ?: 0f,
                dlmsHighGainDb = (mObj["dlmsHighGainDb"] as? Number)?.toFloat() ?: 0f,
                dlmsPhaseInvert = mObj["dlmsPhaseInvert"] as? Boolean ?: false,
                zoneFohPercent = (mObj["zoneFohPercent"] as? Number)?.toInt() ?: 100,
                zoneMonitorPercent = (mObj["zoneMonitorPercent"] as? Number)?.toInt() ?: 80,
                zoneSideFillPercent = (mObj["zoneSideFillPercent"] as? Number)?.toInt() ?: 75,
                zoneLobbyPercent = (mObj["zoneLobbyPercent"] as? Number)?.toInt() ?: 60,
                stageboxPhantom48v = mObj["stageboxPhantom48v"] as? Boolean ?: false,
                stageboxPad20db = mObj["stageboxPad20db"] as? Boolean ?: false,
                stageboxSampleRate = mObj["stageboxSampleRate"] as? String ?: "48kHz AES50"
            )

            val eqObj = root["eqx"] as? Map<String, Any?> ?: emptyMap()
            val ch1Bands = (eqObj["ch1BandsDb"] as? List<*>)?.map { (it as? Number)?.toFloat() ?: 0f } ?: List(31) { 0f }
            val ch2Bands = (eqObj["ch2BandsDb"] as? List<*>)?.map { (it as? Number)?.toFloat() ?: 0f } ?: List(31) { 0f }
            val pBands = (eqObj["parametricBands"] as? List<*>)?.mapNotNull { item ->
                val obj = item as? Map<String, Any?> ?: return@mapNotNull null
                ParametricBandSnapshot(
                    freqHz = (obj["freqHz"] as? Number)?.toFloat() ?: 1000f,
                    q = (obj["q"] as? Number)?.toFloat() ?: 1.2f,
                    gainDb = (obj["gainDb"] as? Number)?.toFloat() ?: 0f
                )
            }.orEmpty()
            val eqxSnap = EqxSnapshot(
                enabled = eqObj["enabled"] as? Boolean ?: true,
                ch1BandsDb = ch1Bands,
                ch2BandsDb = ch2Bands,
                ch1LevelDb = (eqObj["ch1LevelDb"] as? Number)?.toFloat() ?: 0f,
                ch2LevelDb = (eqObj["ch2LevelDb"] as? Number)?.toFloat() ?: 0f,
                selectedPreset = eqObj["selectedPreset"] as? String ?: "Flat",
                parametricEnabled = eqObj["parametricEnabled"] as? Boolean ?: true,
                parametricBands = pBands
            )

            val rackSnaps = (root["rackModules"] as? List<*>)?.mapNotNull { item ->
                val obj = item as? Map<String, Any?> ?: return@mapNotNull null
                RackModuleSnapshot(
                    id = obj["id"] as? String ?: return@mapNotNull null,
                    type = obj["type"] as? String ?: return@mapNotNull null,
                    bypassed = obj["bypassed"] as? Boolean ?: false,
                    instanceNumber = (obj["instanceNumber"] as? Number)?.toInt() ?: 1
                )
            }.orEmpty()

            val cableSnaps = (root["patchCables"] as? List<*>)?.mapNotNull { item ->
                val obj = item as? Map<String, Any?> ?: return@mapNotNull null
                PatchCableSnapshot(
                    id = obj["id"] as? String ?: return@mapNotNull null,
                    fromPortId = obj["fromPortId"] as? String ?: return@mapNotNull null,
                    toPortId = obj["toPortId"] as? String ?: return@mapNotNull null,
                    colorIndex = (obj["colorIndex"] as? Number)?.toInt() ?: 0
                )
            }.orEmpty()

            val pObj = root["preferences"] as? Map<String, Any?> ?: emptyMap()
            val prefs = MixerPreferences(
                faderSkin = (pObj["faderSkin"] as? String)?.let { runCatching { FaderSkin.valueOf(it) }.getOrNull() }
                    ?: FaderSkin.TITANIUM,
                analyzerMode = (pObj["analyzerMode"] as? String)?.let { runCatching { AnalyzerMode.valueOf(it) }.getOrNull() }
                    ?: AnalyzerMode.BARS,
                peakHoldEnabled = pObj["peakHoldEnabled"] as? Boolean ?: true,
                bufferFrames = (pObj["bufferFrames"] as? Number)?.toInt()?.coerceIn(256, 2048) ?: 384,
                syncCh1Ch2 = pObj["syncCh1Ch2"] as? Boolean ?: false,
                repeatCh1 = pObj["repeatCh1"] as? Boolean ?: true,
                repeatCh2 = pObj["repeatCh2"] as? Boolean ?: true,
                pauseOnHeadsetUnplug = pObj["pauseOnHeadsetUnplug"] as? Boolean ?: true,
                keepScreenOn = pObj["keepScreenOn"] as? Boolean ?: false,
                maxBrightness = pObj["maxBrightness"] as? Boolean ?: false,
                fullscreenMode = pObj["fullscreenMode"] as? Boolean ?: false,
                openOnPlayback = pObj["openOnPlayback"] as? Boolean ?: false,
                confirmBeforeExit = pObj["confirmBeforeExit"] as? Boolean ?: true,
                stageMode = pObj["stageMode"] as? Boolean ?: false,
                backgroundPlayback = pObj["backgroundPlayback"] as? Boolean ?: true
            )

            MixerSnapshot(
                version = version,
                channels = channelsList,
                master = masterSnap,
                eqx = eqxSnap,
                rackModules = rackSnaps,
                patchCables = cableSnaps,
                showCables = showCables,
                forceSpeakerOutput = forceSpeaker,
                preferences = prefs
            )
        }.getOrNull()
    }

    private fun jsonStr(raw: String): String {
        val sb = StringBuilder(raw.length + 4)
        sb.append('"')
        for (c in raw) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) {
                    sb.append("\\u%04x".format(c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }
}

private class MiniJsonParser(private val src: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) error("Unexpected EOF")
        return when (val c = src[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected char '$c' at $idx")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // {
        skipWs()
        val map = LinkedHashMap<String, Any?>()
        if (idx < src.length && src[idx] == '}') {
            idx++
            return map
        }
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx >= src.length || src[idx] != ':') error("Expected ':'")
            idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            if (idx >= src.length) error("Unterminated object")
            when (src[idx]) {
                ',' -> idx++
                '}' -> {
                    idx++
                    return map
                }
                else -> error("Expected ',' or '}'")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        idx++ // [
        skipWs()
        val list = ArrayList<Any?>()
        if (idx < src.length && src[idx] == ']') {
            idx++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWs()
            if (idx >= src.length) error("Unterminated array")
            when (src[idx]) {
                ',' -> idx++
                ']' -> {
                    idx++
                    return list
                }
                else -> error("Expected ',' or ']'")
            }
        }
    }

    private fun parseString(): String {
        if (src[idx] != '"') error("Expected '\"'")
        idx++
        val sb = StringBuilder()
        while (idx < src.length) {
            val c = src[idx++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (idx >= src.length) error("Unterminated escape")
                    when (val esc = src[idx++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(idx, idx + 4)
                            sb.append(hex.toInt(16).toChar())
                            idx += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        error("Unterminated string")
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", idx)) {
            idx += 4
            true
        } else if (src.startsWith("false", idx)) {
            idx += 5
            false
        } else {
            error("Invalid boolean")
        }
    }

    private fun parseNull(): Any? {
        if (src.startsWith("null", idx)) {
            idx += 4
            return null
        }
        error("Invalid null")
    }

    private fun parseNumber(): Number {
        val start = idx
        while (idx < src.length) {
            val c = src[idx]
            if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                idx++
            } else {
                break
            }
        }
        val token = src.substring(start, idx)
        return if (token.contains('.') || token.contains('e') || token.contains('E')) {
            token.toDouble()
        } else {
            token.toLongOrNull() ?: token.toDouble()
        }
    }

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }
}
