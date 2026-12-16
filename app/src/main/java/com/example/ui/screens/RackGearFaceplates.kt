package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.EqxState
import com.example.audio.MasterState
import com.example.audio.RackGearType
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.PhillipsScrew3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun OutboardGearFaceplateBody(
    type: RackGearType,
    uiState: MixerUiState,
    bypassed: Boolean = false,
    onOpenEqxDetail: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    val master = uiState.master
    when (type) {
        RackGearType.EQX_GRAPHIC -> {
            EqxFaceplatePreview(
                eqx = uiState.eqx,
                bypassed = bypassed,
                onClick = onOpenEqxDetail
            )
        }
        RackGearType.ACTIVE_CROSSOVER -> {
            ActiveCrossoverFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.SAFA_ENHANCER -> {
            SonicEnhancerFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.ZQX_DYNAMICS -> {
            CompressorFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.BRICKWALL_LIMITER -> {
            LimiterFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.NOISE_GATE -> {
            NoiseGateFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.DLMS_PROCESSOR -> {
            DlmsProcessorFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.ZQ_REVERB_DELAY -> {
            MultiEffectsFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.SUBHARMONIC_SYNTH -> {
            SubharmonicSynthFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.MATRIX_ZONE_MIXER -> {
            MatrixZoneMixerFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.DIGITAL_STAGEBOX -> {
            DigitalStageboxFaceplate(master = master, bypassed = bypassed, onUpdateMaster = onUpdateMaster)
        }
        RackGearType.RTA_ANALYZER -> {
            RtaAnalyzerFaceplate(uiState = uiState, bypassed = bypassed, onOpenAnalyzer = onOpenAnalyzer)
        }
    }
}

@Composable
internal fun RackFaceplate1UShell(
    @DrawableRes textureRes: Int,
    earSilver: Boolean,
    isPoweredOn: Boolean,
    overlayBrush: Brush,
    modifier: Modifier = Modifier,
    heightDp: Int = 98,
    content: @Composable BoxScope.() -> Unit
) {
    BrushedMetalPlate(
        textureRes = textureRes,
        textureAlpha = 0.88f,
        overlayBrush = overlayBrush,
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(
                width = 1.1.dp,
                brush = Brush.verticalGradient(
                    if (earSilver) listOf(Color(0xFFE2E8F0), Color(0xFF475569))
                    else listOf(Color(0xFF4B5568), Color(0xFF1E293B))
                ),
                shape = RoundedCornerShape(6.dp)
            )
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Mounting Rack Ear
            RackMountEar(isSilver = earSilver)

            // Center Faceplate Bay
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                content = content
            )

            // Right Mounting Rack Ear + Power Rocker Switch
            RackMountEarWithPower(
                isSilver = earSilver,
                isPoweredOn = isPoweredOn
            )
        }
    }
}

@Composable
private fun RackMountEar(isSilver: Boolean) {
    Box(
        modifier = Modifier
            .width(15.dp)
            .fillMaxHeight()
            .background(
                if (isSilver) {
                    Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFE2E8F0), Color(0xFF94A3B8)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF282E3A), Color(0xFF1A1F28), Color(0xFF101319)))
                }
            )
            .border(0.6.dp, Color(0xFF0F172A).copy(alpha = 0.6f))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PhillipsScrew3D(size = 9.dp)
            PhillipsScrew3D(size = 9.dp)
        }
    }
}

@Composable
private fun RackMountEarWithPower(isSilver: Boolean, isPoweredOn: Boolean) {
    Row(modifier = Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        // Slim Rocker Power Switch beside right ear
        Column(
            modifier = Modifier
                .width(15.dp)
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            JeweledLed3D(
                color = if (isPoweredOn) StudioColors.EmeraldSignal else StudioColors.CrimsonClip,
                lit = true,
                size = 5.dp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(11.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF0A0C10))
                    .border(0.8.dp, Color(0xFF475569), RoundedCornerShape(2.dp))
                    .padding(1.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(
                            if (isPoweredOn) {
                                Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF7F1D1D), Color(0xFF450A0A)))
                            }
                        )
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "PWR",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 4.5.sp,
                color = if (isSilver) Color(0xFF1E293B) else StudioColors.TextMuted
            )
        }

        RackMountEar(isSilver = isSilver)
    }
}

@Composable
internal fun RackPanelKnob(
    label: String,
    valueText: String,
    normalized: Float,
    defaultNormalized: Float,
    onNormalizedChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    knobSize: Dp = 26.dp,
    lightFaceplate: Boolean = false
) {
    val currentNorm by rememberUpdatedState(normalized)
    val onChange by rememberUpdatedState(onNormalizedChange)
    val labelColor = if (lightFaceplate) Color(0xFF0F172A) else Color(0xFFCBD5E1)
    val valColor = if (lightFaceplate) Color(0xFF0F172A) else StudioColors.TextPrimary

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.sp,
            lineHeight = 7.sp,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onChange(defaultNormalized) })
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y + dragAmount.x * 0.5f) / 110f
                        onChange((currentNorm + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.48f
                val innerR = size.minDimension * 0.34f
                val startAngle = 135f
                val sweepMax = 270f
                val clamped = currentNorm.coerceIn(0f, 1f)

                // Radial precision tick marks around knob
                val tickColor = if (lightFaceplate) Color(0xFF1E293B) else Color(0xFF94A3B8)
                for (t in 0..8) {
                    val a = (startAngle + (t / 8f) * sweepMax) * PI / 180.0
                    drawLine(
                        color = if (t == 4) accentColor else tickColor.copy(alpha = 0.72f),
                        start = Offset(c.x + (innerR * 1.06f * cos(a)).toFloat(), c.y + (innerR * 1.06f * sin(a)).toFloat()),
                        end = Offset(c.x + (outerR * cos(a)).toFloat(), c.y + (outerR * sin(a)).toFloat()),
                        strokeWidth = if (t == 4) 1.1.dp.toPx() else 0.7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.72f),
                    radius = innerR * 1.08f,
                    center = Offset(c.x + 0.6.dp.toPx(), c.y + 1.3.dp.toPx())
                )

                // Matte black knurled hardware dial body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3A4252), Color(0xFF161A22), Color(0xFF07090C)),
                        center = Offset(c.x - innerR * 0.3f, c.y - innerR * 0.3f),
                        radius = innerR * 1.5f
                    ),
                    radius = innerR,
                    center = c
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.65f),
                    radius = innerR,
                    center = c,
                    style = Stroke(width = 0.85.dp.toPx())
                )

                // Crisp white pointer notch
                val angleDeg = startAngle + sweepMax * clamped
                val rad = angleDeg * (PI / 180.0)
                drawLine(
                    color = Color.White,
                    start = Offset(c.x + (innerR * 0.2f * cos(rad)).toFloat(), c.y + (innerR * 0.2f * sin(rad)).toFloat()),
                    end = Offset(c.x + (innerR * 0.92f * cos(rad)).toFloat(), c.y + (innerR * 0.92f * sin(rad)).toFloat()),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = valueText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.sp,
            lineHeight = 7.sp,
            color = valColor,
            maxLines = 1
        )
    }
}

@Composable
internal fun RackMiniLedColumn(
    level: Float,
    segments: Int = 8,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gap = 1.3.dp.toPx()
        val segH = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(1.5f)
        for (i in 0 until segments) {
            val frac = (i + 1).toFloat() / segments
            val col = when {
                frac > 0.82f -> StudioColors.CrimsonClip
                frac > 0.58f -> StudioColors.AmberPeak
                else -> StudioColors.EmeraldSignal
            }
            val y = size.height - (i + 1) * segH - i * gap
            val lit = level >= (i.toFloat() / segments) + 0.04f
            drawRoundRect(
                color = if (lit) col else Color(0xFF161C26),
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(0.8.dp.toPx(), 0.8.dp.toPx())
            )
        }
    }
}

@Composable
internal fun RackVerticalMeterBank(
    levels: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF06080D))
            .border(0.8.dp, Color(0xFF283242), RoundedCornerShape(4.dp))
            .padding(3.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            levels.forEach { lvl ->
                RackMiniLedColumn(
                    level = lvl,
                    segments = 8,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { lbl ->
                Text(lbl, fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextMuted)
            }
        }
    }
}

@Composable
internal fun EqxFaceplatePreview(
    eqx: EqxState,
    bypassed: Boolean = !eqx.enabled,
    onClick: () -> Unit
) {
    // Dark anodized charcoal EQX chassis flanked by brushed silver rack ears matching reference Row 1 Left
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(114.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF475569))),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .testTag("eqx_faceplate_preview")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_dark_console_metal_1797355111095),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.88f)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0x55222834), Color(0x8810141B), Color(0xAA080A0F)))
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            RackMountEar(isSilver = true)

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left 60%: Dual Rows of Graphic EQ Mini Faders
                Column(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xAA080B10))
                        .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EQX-31 GRAPHIC EQUALISER",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.sp,
                            color = StudioColors.TextPrimary
                        )
                        Text(
                            text = if (eqx.enabled && !bypassed) eqx.selectedPreset.uppercase() else "BYPASS",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 5.5.sp,
                            color = if (eqx.enabled && !bypassed) StudioColors.BlueElectric else StudioColors.AmberPeak
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val rowGap = 4.dp.toPx()
                        val rowH = (size.height - rowGap) / 2f
                        val displayBands = 21
                        listOf(eqx.ch1BandsDb, eqx.ch2BandsDb).forEachIndexed { chIdx, bands ->
                            val yTop = chIdx * (rowH + rowGap)
                            val slotTop = yTop + 2.dp.toPx()
                            val slotBottom = yTop + rowH - 2.dp.toPx()
                            val slotH = (slotBottom - slotTop).coerceAtLeast(1f)
                            val midY = (slotTop + slotBottom) * 0.5f
                            val stepX = size.width / displayBands

                            drawLine(
                                color = Color(0xFF475569),
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 0.7.dp.toPx()
                            )

                            for (i in 0 until displayBands) {
                                val srcIdx = (i * bands.size) / displayBands
                                val db = bands.getOrElse(srcIdx) { 0f }
                                val x = i * stepX + stepX * 0.5f
                                drawLine(
                                    color = Color(0xFF020408),
                                    start = Offset(x, slotTop),
                                    end = Offset(x, slotBottom),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
                                val ky = slotBottom - norm * slotH
                                drawRoundRect(
                                    color = Color(0xFF334155),
                                    topLeft = Offset(x - 2.3.dp.toPx(), ky - 1.8.dp.toPx()),
                                    size = Size(4.6.dp.toPx(), 3.6.dp.toPx()),
                                    cornerRadius = CornerRadius(0.8.dp.toPx(), 0.8.dp.toPx())
                                )
                                drawLine(
                                    color = Color.White,
                                    start = Offset(x - 1.4.dp.toPx(), ky),
                                    end = Offset(x + 1.4.dp.toPx(), ky),
                                    strokeWidth = 0.7.dp.toPx()
                                )
                            }
                        }
                    }
                }

                // Right 40%: Parametric EQ Sub-Panel + Level Meter
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xAA0C1018))
                        .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PARAMETRIC EQ",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 5.5.sp,
                            color = StudioColors.BlueElectric
                        )
                        JeweledLed3D(
                            color = StudioColors.EmeraldSignal,
                            lit = eqx.parametricEnabled && !bypassed,
                            size = 6.dp
                        )
                    }

                    // 4 Parametric Band Micro-Dials + Output Meter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val pBands = eqx.parametricBands
                            val cols = 2
                            val rows = 2
                            val cellW = size.width / cols
                            val cellH = size.height / rows
                            pBands.take(4).forEachIndexed { idx, band ->
                                val r = idx / cols
                                val cIdx = idx % cols
                                val cx = cIdx * cellW + cellW * 0.5f
                                val cy = r * cellH + cellH * 0.5f
                                val rad = (minOf(cellW, cellH) * 0.34f).coerceAtLeast(4.dp.toPx())
                                drawCircle(color = Color(0xFF1E293B), radius = rad, center = Offset(cx, cy))
                                drawCircle(color = StudioColors.BlueElectric.copy(alpha = 0.65f), radius = rad, center = Offset(cx, cy), style = Stroke(0.8.dp.toPx()))
                                val norm = ((band.gainDb + 12f) / 24f).coerceIn(0f, 1f)
                                val a = (135f + norm * 270f) * PI / 180.0
                                drawLine(
                                    color = Color.White,
                                    start = Offset(cx, cy),
                                    end = Offset(cx + (rad * 0.85f * cos(a)).toFloat(), cy + (rad * 0.85f * sin(a)).toFloat()),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        RackMiniLedColumn(
                            level = if (eqx.enabled && !bypassed) 0.72f else 0.1f,
                            segments = 8,
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .padding(vertical = 3.dp)
                        )
                    }

                    Text(
                        text = "KETUK PANEL → FULL 31-BAND",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 5.sp,
                        color = StudioColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }

            RackMountEarWithPower(isSilver = true, isPoweredOn = eqx.enabled && !bypassed)
        }
    }
}

@Composable
private fun ActiveCrossoverFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Brushed Silver 1U Faceplate divided into 3 bordered sections matching reference Row 1 Center
    RackFaceplate1UShell(
        textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x18FFFFFF), Color(0x00000000), Color(0x220F172A))
        ),
        heightDp = 96
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(3.dp))
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                RackPanelKnob(
                    label = "LOW-MID",
                    valueText = "${master.xoverLowHz.roundToInt()}Hz",
                    normalized = (master.xoverLowHz - 60f) / 190f,
                    defaultNormalized = 50f / 190f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(xoverLowHz = (60f + n * 190f).coerceIn(60f, 250f)) } },
                    accentColor = StudioColors.BluePrimary,
                    knobSize = 27.dp,
                    lightFaceplate = true
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(3.dp))
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                RackPanelKnob(
                    label = "MID-HIGH",
                    valueText = "${(master.xoverHighHz / 1000f).let { "%.1fk".format(it) }}",
                    normalized = (master.xoverHighHz - 1200f) / 4800f,
                    defaultNormalized = 1600f / 4800f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(xoverHighHz = (1200f + n * 4800f).coerceIn(1200f, 6000f)) } },
                    accentColor = StudioColors.KnobAux1Cyan,
                    knobSize = 27.dp,
                    lightFaceplate = true
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(3.dp))
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                RackPanelKnob(
                    label = "SUB GAIN",
                    valueText = "${if (master.xoverSubGainDb >= 0) "+" else ""}${"%.1f".format(master.xoverSubGainDb)}dB",
                    normalized = (master.xoverSubGainDb + 6f) / 15f,
                    defaultNormalized = 7.5f / 15f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(xoverSubGainDb = (-6f + n * 15f).coerceIn(-6f, 9f)) } },
                    accentColor = StudioColors.EmeraldSignal,
                    knobSize = 27.dp,
                    lightFaceplate = true
                )
            }
        }
    }
}

@Composable
private fun SonicEnhancerFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Brushed silver frame with 2 dark recessed bays (PROCESS & CONTOUR) matching reference Row 1 Right
    RackFaceplate1UShell(
        textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x18FFFFFF), Color(0x00000000), Color(0x220F172A))
        ),
        heightDp = 96
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Dark Recessed Bay: PROCESS (EXCITER)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF12161E))
                    .border(0.9.dp, Color(0xFF475569), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PROCESS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, color = Color(0xFFE2E8F0))
                    JeweledLed3D(color = StudioColors.BlueElectric, lit = !bypassed && master.enhancerExciter > 0.02f, size = 7.dp)
                }
                RackPanelKnob(
                    label = "EXCITER",
                    valueText = "${(master.enhancerExciter * 100).roundToInt()}%",
                    normalized = master.enhancerExciter,
                    defaultNormalized = 0.25f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(enhancerExciter = n.coerceIn(0f, 1f)) } },
                    accentColor = StudioColors.BlueElectric,
                    knobSize = 27.dp
                )
            }

            // Right Dark Recessed Bay: CONTOUR + Live Harmonic LED Meter
            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF12161E))
                    .border(0.9.dp, Color(0xFF475569), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("CONTOUR", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, color = Color(0xFFE2E8F0))
                    JeweledLed3D(color = StudioColors.VioletFx, lit = !bypassed && master.enhancerSubDb > 0.2f, size = 7.dp)
                }
                RackPanelKnob(
                    label = "LO SUB",
                    valueText = "+${"%.1f".format(master.enhancerSubDb)}dB",
                    normalized = master.enhancerSubDb / 12f,
                    defaultNormalized = 0f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(enhancerSubDb = (n * 12f).coerceIn(0f, 12f)) } },
                    accentColor = StudioColors.VioletFx,
                    knobSize = 27.dp
                )
                RackMiniLedColumn(
                    level = if (bypassed) 0f else ((master.peakLevelL + master.peakLevelR) * 0.5f * (0.4f + master.enhancerExciter)).coerceIn(0f, 1f),
                    segments = 7,
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun CompressorFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Dark charcoal 1U faceplate with top Gain Reduction dot ladder + 4 knobs + stereo meter matching reference Row 2 Left
    RackFaceplate1UShell(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        earSilver = false,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x55222834), Color(0x8810141B), Color(0xAA080A0F))
        ),
        heightDp = 104
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Gain Reduction LED Dot Ladder Bar
            val grNorm = (master.gainReductionDb / 12f).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF07090E))
                    .border(0.7.dp, Color(0xFF283242), RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GR", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp, color = StudioColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (dot in 0 until 10) {
                        val lit = !bypassed && grNorm >= (dot + 1) / 10f
                        JeweledLed3D(
                            color = if (dot >= 7) StudioColors.CrimsonClip else StudioColors.AmberPeak,
                            lit = lit,
                            size = 6.dp
                        )
                    }
                }
                Text(
                    text = "-${"%.1f".format(master.gainReductionDb)}dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.sp,
                    color = StudioColors.AmberPeak
                )
            }

            // Knobs + Dual Vertical Output Meter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                RackPanelKnob(
                    label = "THRESH",
                    valueText = "${"%.0f".format(master.compThresholdDb)}dB",
                    normalized = (master.compThresholdDb + 36f) / 36f,
                    defaultNormalized = 22f / 36f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(compThresholdDb = (-36f + n * 36f).coerceIn(-36f, 0f)) } },
                    accentColor = StudioColors.EmeraldSignal,
                    knobSize = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "RATIO",
                    valueText = "${"%.1f".format(master.compRatio)}:1",
                    normalized = (master.compRatio - 1f) / 11f,
                    defaultNormalized = 3f / 11f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(compRatio = (1f + n * 11f).coerceIn(1f, 12f)) } },
                    accentColor = StudioColors.BlueElectric,
                    knobSize = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "MAKEUP",
                    valueText = "+${"%.1f".format(master.compMakeupDb)}",
                    normalized = master.compMakeupDb / 12f,
                    defaultNormalized = 2f / 12f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(compMakeupDb = (n * 12f).coerceIn(0f, 12f)) } },
                    accentColor = StudioColors.AmberPeak,
                    knobSize = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                RackPanelKnob(
                    label = "DRIVE",
                    valueText = "${(master.driveAmount * 100).roundToInt()}%",
                    normalized = master.driveAmount,
                    defaultNormalized = 0.08f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(driveAmount = n.coerceIn(0f, 1f)) } },
                    accentColor = StudioColors.BluePrimary,
                    knobSize = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                RackVerticalMeterBank(
                    levels = listOf(master.peakLevelL, master.peakLevelR),
                    labels = listOf("L", "R"),
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .padding(top = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun LimiterFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Brushed silver/titanium frame with recessed dark center bay & dual vertical LED ladders matching reference Row 2 Center
    RackFaceplate1UShell(
        textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
        earSilver = true,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x18FFFFFF), Color(0x00000000), Color(0x280F172A))
        ),
        heightDp = 98
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF141821))
                .border(1.dp, Color(0xFF475569), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    JeweledLed3D(
                        color = StudioColors.CrimsonClip,
                        lit = !bypassed && master.gainReductionDb > 0.3f,
                        size = 7.dp
                    )
                    Text("LIMIT", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextSecondary)
                }
                RackPanelKnob(
                    label = "CEILING",
                    valueText = "${"%.1f".format(master.limiterThresholdDb)}dB",
                    normalized = (master.limiterThresholdDb + 18f) / 18f,
                    defaultNormalized = 17f / 18f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(limiterThresholdDb = (-18f + n * 18f).coerceIn(-18f, 0f)) } },
                    accentColor = StudioColors.CrimsonClip,
                    knobSize = 27.dp
                )
            }

            // Center: Dual Vertical LED Peak / Limiting Ladders
            val grBar = (master.gainReductionDb / 10f).coerceIn(0f, 1f)
            RackVerticalMeterBank(
                levels = listOf(master.peakLevelL, master.peakLevelR, grBar),
                labels = listOf("L", "R", "GR"),
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f),
                // Right-align toward center
            ) {
                Spacer(modifier = Modifier.weight(1f))
                RackPanelKnob(
                    label = "WIDTH",
                    valueText = "${(master.stereoWidth * 100).roundToInt()}%",
                    normalized = master.stereoWidth / 2f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(stereoWidth = (n * 2f).coerceIn(0f, 2f)) } },
                    accentColor = StudioColors.BlueElectric,
                    knobSize = 27.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    JeweledLed3D(
                        color = StudioColors.CrimsonClip,
                        lit = master.clippedL || master.clippedR,
                        size = 7.dp
                    )
                    Text("CLIP", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun NoiseGateFaceplate(
    master: MasterState,
    bypassed: Boolean,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    // Dark charcoal 1U faceplate divided into 2 recessed framed bays (GATE STATUS & DYNAMICS) matching reference Row 2 Right
    val signalOpen = maxOf(master.peakLevelL, master.peakLevelR) > 0.01f
    RackFaceplate1UShell(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        earSilver = false,
        isPoweredOn = !bypassed,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x55222834), Color(0x8810141B), Color(0xAA080A0F))
        ),
        heightDp = 98
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Bay: GATE STATUS + THRESHOLD
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xAA0A0D14))
                    .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GATE STATUS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp, color = StudioColors.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        JeweledLed3D(
                            color = if (signalOpen) StudioColors.EmeraldSignal else StudioColors.AmberPeak,
                            lit = !bypassed,
                            size = 7.dp
                        )
                        Text(
                            text = if (signalOpen) "OPEN" else "CLOSED",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.sp,
                            color = if (signalOpen) StudioColors.EmeraldSignal else StudioColors.AmberPeak
                        )
                    }
                }
                RackPanelKnob(
                    label = "THRESH",
                    valueText = "${"%.0f".format(master.gateThresholdDb)}dB",
                    normalized = (master.gateThresholdDb + 70f) / 55f,
                    defaultNormalized = 22f / 55f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(gateThresholdDb = (-70f + n * 55f).coerceIn(-70f, -15f)) } },
                    accentColor = StudioColors.EmeraldSignal,
                    knobSize = 27.dp
                )
            }

            // Right Bay: DYNAMICS + RANGE / ATT
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xAA0A0D14))
                    .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DYNAMICS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.sp, color = StudioColors.TextSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        JeweledLed3D(
                            color = StudioColors.CrimsonClip,
                            lit = !bypassed && !signalOpen,
                            size = 7.dp
                        )
                        Text(
                            text = if (signalOpen) "PASS" else "ATTEN",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 6.sp,
                            color = StudioColors.TextSecondary
                        )
                    }
                }
                RackPanelKnob(
                    label = "RANGE",
                    valueText = "${"%.0f".format(master.gateAttenDb)}dB",
                    normalized = (master.gateAttenDb + 60f) / 60f,
                    defaultNormalized = 20f / 60f,
                    onNormalizedChange = { n -> onUpdateMaster { it.copy(gateAttenDb = (-60f + n * 60f).coerceIn(-60f, 0f)) } },
                    accentColor = StudioColors.BlueElectric,
                    knobSize = 27.dp
                )
            }
        }
    }
}
