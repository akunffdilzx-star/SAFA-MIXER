package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MasterState
import com.example.audio.RackGearType
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.PhillipsScrew3D
import com.example.ui.components.XlrComboJack3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.roundToInt

internal fun RackGearType.catalogFullName(): String = when (this) {
    RackGearType.EQX_GRAPHIC -> "EQUALIZER (GRAPHIC & PARAMETRIC EQ)"
    RackGearType.ACTIVE_CROSSOVER -> "CROSSOVER (ACTIVE CROSSOVER)"
    RackGearType.SAFA_ENHANCER -> "SONIC MAXIMIZER / EXCITER (ENHANCER)"
    RackGearType.ZQX_DYNAMICS -> "COMPRESSOR"
    RackGearType.BRICKWALL_LIMITER -> "LIMITER"
    RackGearType.NOISE_GATE -> "NOISE GATE"
    RackGearType.DLMS_PROCESSOR -> "DLMS (DIGITAL LOUDSPEAKER MANAGEMENT SYSTEM)"
    RackGearType.ZQ_REVERB_DELAY -> "MULTI-EFFECTS PROCESSOR (VOKAL & INSTRUMEN)"
    RackGearType.SUBHARMONIC_SYNTH -> "SUBHARMONIC SYNTHESIZER (BASS ENHANCER)"
    RackGearType.MATRIX_ZONE_MIXER -> "MATRIX MIXER / ZONE MIXER"
    RackGearType.DIGITAL_STAGEBOX -> "DIGITAL SNAKE / STAGEBOX"
    RackGearType.RTA_ANALYZER -> "RTA (REAL-TIME ANALYZER)"
}

@Composable
internal fun DlmsProcessorFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    RackFaceplate1UShell(
        textureRes = R.drawable.img_navy_rack_panel_1797355113759,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x441E3A8A), Color(0x660F172A), Color(0x88090D16))
        ),
        heightDp = 104
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Left: Cobalt-Blue Backlit LCD Screen (DLMS Telemetry + Phase Toggle)
            Column(
                modifier = Modifier
                    .weight(1.12f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A101B))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF1E3A8A))
                            )
                        )
                        .border(0.8.dp, Color(0xFF93C5FD).copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "DLMS-48 DSP",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.5.sp,
                            color = Color(0xFFE0F2FE),
                            maxLines = 1
                        )
                        Text(
                            text = "XO ${master.xoverLowHz.roundToInt()}Hz | DLY ${"%.1f".format(master.dlmsSubDelayMs)}ms",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 6.sp,
                            color = Color(0xFFDBEAFE),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "HI ${if (master.dlmsHighGainDb >= 0) "+" else ""}${"%.1f".format(master.dlmsHighGainDb)}dB • Ø${if (master.dlmsPhaseInvert) "180°" else "0°"}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.sp,
                            color = if (master.dlmsPhaseInvert) Color(0xFFFDE047) else Color(0xFFBAE6FD),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (master.dlmsPhaseInvert) Color(0xFF450A0A) else Color(0xFF111827))
                        .border(
                            0.8.dp,
                            if (master.dlmsPhaseInvert) StudioColors.CrimsonClip else Color(0xFF3B82F6),
                            RoundedCornerShape(3.dp)
                        )
                        .clickable { onUpdateMaster { it.copy(dlmsPhaseInvert = !it.dlmsPhaseInvert) } }
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PHASE Ø",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        color = Color(0xFFE2E8F0)
                    )
                    Text(
                        text = if (master.dlmsPhaseInvert) "180° INV" else "0° NORM",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        color = if (master.dlmsPhaseInvert) Color(0xFFFCA5A5) else StudioColors.EmeraldSignal
                    )
                }
            }

            // Center: 2 Precision Rotary Knobs (SUB DELAY & HI TRIM)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x660B111D))
                    .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RackPanelKnob(
                    label = "SUB DLY",
                    valueText = "${"%.1f".format(master.dlmsSubDelayMs)}ms",
                    normalized = master.dlmsSubDelayMs / 40f,
                    defaultNormalized = 0f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(dlmsSubDelayMs = (n * 40f).coerceIn(0f, 40f)) } },
                    accentColor = StudioColors.KnobAux1Cyan,
                    knobSize = 27.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "HI TRIM",
                    valueText = "${if (master.dlmsHighGainDb >= 0) "+" else ""}${"%.1f".format(master.dlmsHighGainDb)}dB",
                    normalized = (master.dlmsHighGainDb + 6f) / 12f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(dlmsHighGainDb = (-6f + n * 12f).coerceIn(-6f, 6f)) } },
                    accentColor = StudioColors.BlueElectric,
                    knobSize = 27.dp,
                    modifier = Modifier.weight(1f)
                )
            }

            // Right: 4 Vertical Speaker Output LED Meters (SUB, LO, MID, HI)
            val baseLvl = maxOf(master.peakLevelL, master.peakLevelR)
            val hiBoost = ((master.dlmsHighGainDb + 6f) / 12f).coerceIn(0.4f, 1.3f)
            RackVerticalMeterBank(
                levels = listOf(
                    (baseLvl * 0.96f).coerceIn(0f, 1f),
                    baseLvl.coerceIn(0f, 1f),
                    (baseLvl * 0.88f).coerceIn(0f, 1f),
                    (baseLvl * 0.78f * hiBoost).coerceIn(0f, 1f)
                ),
                labels = listOf("1", "2", "3", "4"),
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
internal fun MultiEffectsFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    RackFaceplate1UShell(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x551E293B), Color(0x880B1018), Color(0xAA06090F))
        ),
        heightDp = 104
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Left: Ice-Blue OLED Program Screen + 3 Backlit Preset Buttons
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A0D14))
                    .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0EA5E9), Color(0xFF0284C7), Color(0xFF0369A1))
                            )
                        )
                        .border(0.8.dp, Color(0xFFBAE6FD), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "MFX-DSP PRO",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.5.sp,
                            color = Color(0xFFF0F9FF)
                        )
                        Text(
                            text = master.mfxPreset.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.5.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${master.aux1DelayMs.roundToInt()}ms • ${(master.aux2ReverbDecay * 100).roundToInt()}% REV",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 6.sp,
                            color = Color(0xFFE0F2FE),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(
                        "HALL" to "Hall + Echo",
                        "PLATE" to "Plate + Chorus",
                        "ROOM" to "Room + Slap"
                    ).forEach { (shortLbl, fullPreset) ->
                        val active = master.mfxPreset == fullPreset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) StudioColors.BluePrimary else Color(0xFF151B26))
                                .border(
                                    0.8.dp,
                                    if (active) StudioColors.BlueElectric else Color(0xFF334155),
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { onUpdateMaster { it.copy(mfxPreset = fullPreset) } }
                                .padding(vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shortLbl,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 6.sp,
                                color = if (active) Color.White else StudioColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right: 3 Effect Knobs (DELAY, REVERB, CHORUS)
            Row(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x660B0F17))
                    .border(0.8.dp, Color(0xFF2B3544), RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RackPanelKnob(
                    label = "DELAY",
                    valueText = "${master.aux1DelayMs.roundToInt()}ms",
                    normalized = (master.aux1DelayMs - 60f) / 740f,
                    defaultNormalized = 200f / 740f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(aux1DelayMs = (60f + n * 740f).coerceIn(60f, 800f)) } },
                    accentColor = StudioColors.KnobAux1Cyan,
                    knobSize = 26.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "REVERB",
                    valueText = "${(master.aux2ReverbDecay * 100).roundToInt()}%",
                    normalized = (master.aux2ReverbDecay - 0.1f) / 0.8f,
                    defaultNormalized = 0.42f / 0.8f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(aux2ReverbDecay = (0.1f + n * 0.8f).coerceIn(0.1f, 0.9f)) } },
                    accentColor = StudioColors.KnobAux2Pink,
                    knobSize = 26.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "CHORUS",
                    valueText = "${(master.mfxChorusMix * 100).roundToInt()}%",
                    normalized = master.mfxChorusMix,
                    defaultNormalized = 0.25f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(mfxChorusMix = n.coerceIn(0f, 1f)) } },
                    accentColor = StudioColors.VioletFx,
                    knobSize = 26.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun SubharmonicSynthFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    RackFaceplate1UShell(
        textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x18FFFFFF), Color(0x10000000), Color(0x280F172A))
        ),
        heightDp = 96
    ) {
        // Dark Recessed Center Subharmonic Bay matching reference Row 3 Right
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1C212A), Color(0xFF0E1218)))
                )
                .border(1.dp, Color(0xFF475569), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "LOW FREQUENCY SYNTH",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.sp,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    JeweledLed3D(
                        color = StudioColors.VioletFx,
                        lit = !bypassed && master.subHarmonicMix > 0.02f,
                        size = 8.dp
                    )
                    Text(
                        text = if (!bypassed && master.subHarmonicMix > 0.02f) "SUB ACTIVE" else "IDLE",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        color = if (!bypassed) StudioColors.BlueElectric else StudioColors.TextMuted
                    )
                }
            }

            RackPanelKnob(
                label = "SUB MIX",
                valueText = "${(master.subHarmonicMix * 100).roundToInt()}%",
                normalized = master.subHarmonicMix,
                defaultNormalized = 0.35f,
                onNormalizedChange = { n -> onUpdateMaster { it.copy(subHarmonicMix = n.coerceIn(0f, 1f)) } },
                accentColor = StudioColors.VioletFx,
                knobSize = 27.dp,
                modifier = Modifier.weight(0.75f)
            )

            RackPanelKnob(
                label = "SUB FREQ",
                valueText = "${master.subHarmonicFreqHz.roundToInt()}Hz",
                normalized = (master.subHarmonicFreqHz - 32f) / 58f,
                defaultNormalized = 24f / 58f,
                onNormalizedChange = { n -> onUpdateMaster { it.copy(subHarmonicFreqHz = (32f + n * 58f).coerceIn(32f, 90f)) } },
                accentColor = StudioColors.BlueElectric,
                knobSize = 27.dp,
                modifier = Modifier.weight(0.75f)
            )

            val subLevel = ((master.peakLevelL + master.peakLevelR) * 0.5f * (0.4f + master.subHarmonicMix * 0.8f)).coerceIn(0f, 1f)
            RackVerticalMeterBank(
                levels = listOf(subLevel, (subLevel * 0.9f).coerceIn(0f, 1f)),
                labels = listOf("S", "B"),
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
internal fun MatrixZoneMixerFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    RackFaceplate1UShell(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        earSilver = false,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x55222834), Color(0x8810141C), Color(0xAA080B10))
        ),
        heightDp = 98
    ) {
        val busLevel = maxOf(master.peakLevelL, master.peakLevelR)
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("Z1 FOH", master.zoneFohPercent, StudioColors.BlueElectric) to { p: Int -> onUpdateMaster { it.copy(zoneFohPercent = p) } },
                Triple("Z2 MON", master.zoneMonitorPercent, StudioColors.EmeraldSignal) to { p: Int -> onUpdateMaster { it.copy(zoneMonitorPercent = p) } },
                Triple("Z3 SIDE", master.zoneSideFillPercent, StudioColors.KnobAux1Cyan) to { p: Int -> onUpdateMaster { it.copy(zoneSideFillPercent = p) } },
                Triple("Z4 LOBBY", master.zoneLobbyPercent, StudioColors.AmberPeak) to { p: Int -> onUpdateMaster { it.copy(zoneLobbyPercent = p) } }
            ).forEach { (meta, onPctChange) ->
                val (lbl, pct, col) = meta
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x77080B10))
                        .border(0.7.dp, Color(0xFF2B3544), RoundedCornerShape(4.dp))
                        .padding(horizontal = 2.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RackPanelKnob(
                        label = lbl,
                        valueText = "$pct%",
                        normalized = pct / 100f,
                        defaultNormalized = 0.8f,
                        onNormalizedChange = { n -> onPctChange((n * 100f).roundToInt().coerceIn(0, 100)) },
                        accentColor = col,
                        knobSize = 24.dp,
                        modifier = Modifier.weight(1f)
                    )
                    RackMiniLedColumn(
                        level = if (bypassed) 0f else (busLevel * (pct / 100f)).coerceIn(0f, 1f),
                        segments = 6,
                        modifier = Modifier
                            .width(5.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DigitalStageboxFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Rugged 2U Stagebox with protective 3D steel side grab handles, 2x4 XLR Combo Jacks & AES50 toggles
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF20252E), Color(0xFF101319), Color(0xFF0A0C10)))
            )
            .border(1.2.dp, Color(0xFF3E4654), RoundedCornerShape(6.dp))
            .padding(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Left Rugged Side Grab Handle
            StageboxSteelHandle(modifier = Modifier.width(12.dp).fillMaxHeight())

            // Left-Center: 2 Rows of 3D XLR/TRS Combo Jacks (CH 1-8)
            Column(
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF090B0F))
                    .border(0.8.dp, Color(0xFF2D3644), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STAGE-D16 • INPUTS 1-8",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 6.sp,
                        color = StudioColors.TextSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        JeweledLed3D(color = StudioColors.EmeraldSignal, lit = !bypassed, size = 6.dp)
                        Text(
                            text = if (bypassed) "BYPASS" else "AES50 LOCK",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 5.5.sp,
                            color = if (bypassed) StudioColors.AmberPeak else StudioColors.EmeraldSignal
                        )
                    }
                }

                // Row 1: XLR 1..4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (ch in 1..4) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            XlrComboJack3D(size = 24.dp)
                            Text("CH$ch", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextMuted)
                        }
                    }
                }

                // Row 2: XLR 5..8
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (ch in 5..8) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            XlrComboJack3D(size = 24.dp)
                            Text("CH$ch", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextMuted)
                        }
                    }
                }
            }

            // Right Control Bay: AES50 Sync, Sample Rate, +48V PHANTOM & -20dB PAD
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF11151D))
                    .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(5.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DIGITAL", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = StudioColors.BlueElectric)
                    Text(master.stageboxSampleRate, fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextSecondary)
                }

                StageboxHardwareToggle(
                    label = "+48V PHANTOM",
                    active = master.stageboxPhantom48v,
                    activeColor = StudioColors.CrimsonClip,
                    onClick = { onUpdateMaster { it.copy(stageboxPhantom48v = !it.stageboxPhantom48v) } }
                )

                StageboxHardwareToggle(
                    label = "-20dB PAD",
                    active = master.stageboxPad20db,
                    activeColor = StudioColors.AmberPeak,
                    onClick = { onUpdateMaster { it.copy(stageboxPad20db = !it.stageboxPad20db) } }
                )
            }

            // Right Rugged Side Grab Handle
            StageboxSteelHandle(modifier = Modifier.width(12.dp).fillMaxHeight())
        }
    }
}

@Composable
private fun StageboxSteelHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF94A3B8), Color(0xFF1E293B)))
            )
            .border(0.8.dp, Color(0xFF0F172A), RoundedCornerShape(3.dp))
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PhillipsScrew3D(size = 8.dp)
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF05070B))
            )
            PhillipsScrew3D(size = 8.dp)
        }
    }
}

@Composable
private fun StageboxHardwareToggle(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor.copy(alpha = 0.24f) else Color(0xFF090C12))
            .border(0.9.dp, if (active) activeColor else Color(0xFF334155), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            color = if (active) Color.White else StudioColors.TextSecondary,
            maxLines = 1
        )
        JeweledLed3D(color = activeColor, lit = active, size = 7.dp)
    }
}

@Composable
internal fun RtaAnalyzerFaceplate(
    uiState: MixerUiState,
    bypassed: Boolean,
    onOpenAnalyzer: () -> Unit
) {
    RackFaceplate1UShell(
        textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x16FFFFFF), Color(0x00000000), Color(0x220F172A))
        ),
        heightDp = 104,
        modifier = Modifier
            .clickable(onClick = onOpenAnalyzer)
            .testTag("rack_rta_faceplate")
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left: Calibration Mic XLR Input Socket
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(34.dp)
            ) {
                Text("MIC IN", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 5.5.sp, color = Color(0xFF0F172A))
                Spacer(modifier = Modifier.height(2.dp))
                XlrComboJack3D(size = 28.dp)
                Text("CAL 48V", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = Color(0xFF334155))
            }

            // Center: Wide Glossy Black Display with Multi-Color Rainbow-to-Cobalt LED Matrix Bars
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF030508))
                    .border(1.2.dp, Color(0xFF1E293B), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val bands = uiState.spectrumBands
                        if (bands.isEmpty()) return@Canvas
                        val cols = bands.size
                        val rows = 10
                        val gapX = 1.6.dp.toPx()
                        val gapY = 1.2.dp.toPx()
                        val cellW = ((size.width - gapX * (cols - 1)) / cols).coerceAtLeast(1.5f)
                        val cellH = ((size.height - gapY * (rows - 1)) / rows).coerceAtLeast(1.5f)

                        bands.forEachIndexed { idx, v ->
                            val norm = if (bypassed) 0.04f else v.coerceIn(0.05f, 1f)
                            val litRows = (norm * rows).roundToInt().coerceIn(0, rows)
                            val x = idx * (cellW + gapX)

                            // Horizontal spectrum hue progression like the reference RTA: Red/Orange -> Amber/Green -> Cyan/Cobalt
                            val bandRatio = idx.toFloat() / (cols - 1).coerceAtLeast(1)
                            val baseColor = when {
                                bandRatio < 0.18f -> Color(0xFFEF4444)
                                bandRatio < 0.34f -> Color(0xFFF97316)
                                bandRatio < 0.50f -> Color(0xFFFACC15)
                                bandRatio < 0.68f -> Color(0xFF22C55E)
                                bandRatio < 0.84f -> Color(0xFF06B6D4)
                                else -> Color(0xFF3B82F6)
                            }

                            for (r in 0 until rows) {
                                val y = size.height - (r + 1) * cellH - r * gapY
                                val isLit = r < litRows
                                val rowTopBoost = if (r >= rows - 2 && isLit) Color(0xFFFEF08A) else baseColor
                                drawRoundRect(
                                    color = if (isLit) rowTopBoost else Color(0xFF111827),
                                    topLeft = Offset(x, y),
                                    size = Size(cellW, cellH),
                                    cornerRadius = CornerRadius(0.7.dp.toPx(), 0.7.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("20Hz — 20kHz LIVE FFT", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextSecondary)
                        Text("FULLSCREEN →", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 5.5.sp, color = StudioColors.BlueElectric)
                    }
                }
            }

            // Right: Input Trim / Phones Indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
            ) {
                Text("RTA-32", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp, color = Color(0xFF0F172A))
                Canvas(modifier = Modifier.size(18.dp)) {
                    drawCircle(color = Color(0xFF1E293B), radius = size.minDimension * 0.45f)
                    drawCircle(color = Color(0xFF020617), radius = size.minDimension * 0.25f)
                    drawCircle(color = Color(0xFF94A3B8), radius = size.minDimension * 0.45f, style = Stroke(width = 1.dp.toPx()))
                }
                Text("PHONES", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = Color(0xFF334155))
            }
        }
    }
}
