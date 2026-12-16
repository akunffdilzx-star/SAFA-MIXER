package com.example

import com.example.audio.AnalyzerMode
import com.example.audio.EqxState
import com.example.audio.FftAnalyzer
import com.example.audio.MasterState
import com.example.audio.RackGearType
import com.example.audio.RackModuleItem
import com.example.audio.StereoBiquad
import com.example.audio.dbToLinear
import com.example.data.MixerPreferences
import com.example.data.MixerSnapshotCodec
import com.example.routing.PatchBayController
import com.example.routing.PatchBayState
import com.example.ui.components.dbToFaderNorm
import com.example.ui.components.faderNormToDb
import com.example.viewmodel.MixerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ExampleUnitTest {

    @Test
    fun patchBay_unplugAndRepatch_updatesResolvedRouting() {
        var state = PatchBayState()
        assertTrue(state.resolve().ch1Connected)

        // Tap connected pb_ch1 output to unplug it
        state = PatchBayController.tapPort(state, "pb_ch1")
        assertFalse(state.resolve().ch1Connected)

        // Patch pb_ch1 back to mix_ch1_in
        state = PatchBayController.tapPort(state, "pb_ch1")
        state = PatchBayController.tapPort(state, "mix_ch1_in")
        assertTrue(state.resolve().ch1Connected)
    }

    @Test
    fun patchBay_addingAndRemovingRackModules_updatesPortsAndCables() {
        val baseModule = RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = false)
        var state = PatchBayState()
        val initialPortCount = state.ports.size
        val initialCableCount = state.cables.size

        val dynModule = RackModuleItem("rack_ZQX_DYNAMICS_1", RackGearType.ZQX_DYNAMICS, bypassed = false)
        val modulesWithDyn = listOf(baseModule, dynModule)
        state = PatchBayController.syncWithRackModules(state, modulesWithDyn, newlyAddedModule = dynModule)

        assertEquals(initialPortCount + 4, state.ports.size)
        assertTrue(state.ports.any { it.id == "rack_ZQX_DYNAMICS_1_in_l" })
        assertTrue(state.ports.any { it.id == "rack_ZQX_DYNAMICS_1_out_r" })
        assertTrue(state.cables.size > initialCableCount)

        // Remove dynamics module and verify ports and cables clean up
        state = PatchBayController.syncWithRackModules(state, listOf(baseModule), newlyAddedModule = null)
        assertEquals(initialPortCount, state.ports.size)
        assertFalse(state.ports.any { it.id.startsWith("rack_ZQX_DYNAMICS_1") })
        assertFalse(state.cables.any { it.toPortId.startsWith("rack_ZQX_DYNAMICS_1") })
    }

    @Test
    fun snapshotCodec_roundTripExportAndImport_preservesAllMixerState() {
        val defaults = MixerUiState.defaultChannels()
        val customChannels = listOf(
            defaults[0].copy(gainDb = 6.5f, eqHighDb = 9.0f, pan = -0.75f, faderDb = -3.2f, muted = true),
            defaults[1].copy(aux1Db = -4.0f, aux2Db = 2.5f, soloed = true, shuffleEnabled = true)
        )
        val customMaster = MasterState(
            faderDb = -2.5f,
            outputLevelPercent = 82,
            limiterThresholdDb = -4.5f,
            driveAmount = 0.42f,
            enhancerExciter = 0.65f,
            enhancerSubDb = 5.5f
        )
        val customBands = MutableList(31) { idx -> if (idx == 4) 7.5f else 0f }
        val customEqx = EqxState(enabled = false, ch1BandsDb = customBands, ch1LevelDb = 3.0f, selectedPreset = "Custom")
        val modules = listOf(
            RackModuleItem("rack_eqx", RackGearType.EQX_GRAPHIC, bypassed = true),
            RackModuleItem("rack_ZQX_DYNAMICS_1", RackGearType.ZQX_DYNAMICS, bypassed = false)
        )
        val patch = PatchBayController.syncWithRackModules(PatchBayState(), modules, modules[1]).copy(showCables = false)
        val prefs = MixerPreferences(
            analyzerMode = AnalyzerMode.MIRROR,
            syncCh1Ch2 = true,
            backgroundPlayback = false,
            stageMode = true
        )

        val encoded = MixerSnapshotCodec.encode(
            MixerSnapshotCodec.fromState(customChannels, customMaster, customEqx, modules, patch, true, prefs)
        )
        val decoded = MixerSnapshotCodec.decode(encoded)
        assertNotNull(decoded)
        decoded!!

        val restoredChannels = MixerSnapshotCodec.applyToChannels(defaults, decoded.channels)
        val restoredMaster = MixerSnapshotCodec.applyToMaster(decoded.master)
        val restoredEqx = MixerSnapshotCodec.applyToEqx(decoded.eqx)
        val restoredModules = MixerSnapshotCodec.applyToRackModules(decoded.rackModules)
        val restoredPatch = MixerSnapshotCodec.applyToPatchBay(restoredModules, decoded.patchCables, decoded.showCables)

        assertEquals(6.5f, restoredChannels[0].gainDb, 0.01f)
        assertEquals(-0.75f, restoredChannels[0].pan, 0.01f)
        assertTrue(restoredChannels[0].muted)
        assertTrue(restoredChannels[1].soloed)
        assertEquals(82, restoredMaster.outputLevelPercent)
        assertEquals(5.5f, restoredMaster.enhancerSubDb, 0.01f)
        assertFalse(restoredEqx.enabled)
        assertEquals(7.5f, restoredEqx.ch1BandsDb[4], 0.01f)
        assertEquals(2, restoredModules.size)
        assertFalse(restoredPatch.showCables)
        assertTrue(restoredPatch.ports.any { it.id == "rack_ZQX_DYNAMICS_1_in_l" })
        assertTrue(decoded.forceSpeakerOutput)
        assertEquals(AnalyzerMode.MIRROR, decoded.preferences.analyzerMode)
        assertFalse(decoded.preferences.backgroundPlayback)
        assertTrue(decoded.preferences.stageMode)
    }

    @Test
    fun patchBay_supportsAll12OutboardRackGearTypes() {
        val allModules = RackGearType.entries.mapIndexed { idx, type ->
            val modId = if (type == RackGearType.EQX_GRAPHIC) "rack_eqx" else "rack_${type.name}_1"
            RackModuleItem(id = modId, type = type, bypassed = false, instanceNumber = idx + 1)
        }
        var state = PatchBayState()
        allModules.forEachIndexed { idx, mod ->
            state = PatchBayController.syncWithRackModules(state, allModules, newlyAddedModule = mod)
            val expectedPorts = PatchBayState.portsForModule(mod, slotNumber = idx + 3)
            assertEquals("Expected 4 ports for ${mod.type}", 4, expectedPorts.size)
            expectedPorts.forEach { expected ->
                assertTrue("Missing port ${expected.id} for ${mod.type}", state.ports.any { it.id == expected.id })
            }
        }
        assertEquals(12, allModules.size)
    }

    @Test
    fun snapshotCodec_invalidJson_returnsNullSafely() {
        assertNull(MixerSnapshotCodec.decode("not json at all"))
        assertNull(MixerSnapshotCodec.decode("{\"hello\": \"world\"}"))
    }

    @Test
    fun faderMapping_unityZeroDb_roundTripsAccurately() {
        val norm = dbToFaderNorm(0f)
        assertEquals(0.75f, norm, 0.001f)
        assertEquals(0f, faderNormToDb(norm), 0.01f)
        assertEquals(1f, dbToLinear(0f), 0.001f)
        assertEquals(0f, dbToLinear(-60f), 0.0001f)
    }

    @Test
    fun fftAnalyzer_detects1kHzTonePeakInMidrange() {
        val analyzer = FftAnalyzer(1024, 44100f)
        val samples = FloatArray(1024) { i ->
            sin(2.0 * PI * 1000.0 * i / 44100.0).toFloat() * 0.8f
        }
        val bands = analyzer.computeBands(samples)
        assertEquals(32, bands.size)
        val peakBand = bands.indices.maxByOrNull { bands[it] } ?: -1
        assertTrue("Expected midrange peak near 1kHz, got band $peakBand", peakBand in 14..22)
    }

    @Test
    fun stereoBiquad_remainsFiniteUnderBoost() {
        val eq = StereoBiquad()
        eq.setPeaking(44100f, 1000f, 1.4f, 12f)
        var out = 0f
        for (i in 0 until 256) {
            out = eq.processLeft(sin(i * 0.1).toFloat())
        }
        assertTrue(out.isFinite())
    }

    @Test
    fun wavDecoder_parsesStereo16BitPcmWavAccurately() {
        val sampleRate = 44100
        val frames = 44100 // 1 second
        val dataBytes = frames * 4
        val bb = java.nio.ByteBuffer.allocate(44 + dataBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36 + dataBytes)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1) // PCM
        bb.putShort(2) // Stereo
        bb.putInt(sampleRate)
        bb.putInt(sampleRate * 4)
        bb.putShort(4)
        bb.putShort(16)
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataBytes)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * 440.0 * i / sampleRate) * 16000.0).toInt().toShort()
            bb.putShort(s)
            bb.putShort(s)
        }
        val tmpFile = java.io.File.createTempFile("safa_test_", ".wav")
        try {
            tmpFile.writeBytes(bb.array())
            val decoded = com.example.audio.AudioDecoder.decodeFile(tmpFile, "Test WAV")
            assertEquals("Test WAV", decoded.title)
            assertEquals(frames, decoded.left.size)
            assertEquals(1000L, decoded.durationMs)
            assertTrue(decoded.left.maxOf { kotlin.math.abs(it) } > 0.4f)
        } finally {
            tmpFile.delete()
        }
    }
}
