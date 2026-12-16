package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.EqxState
import com.example.audio.ParametricBand
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.PhillipsScrew3D
import com.example.ui.components.RedPowerRocker3D
import com.example.ui.components.ZqRotaryKnob
import com.example.ui.components.formatDb
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import kotlin.math.roundToInt

@Composable
fun EqxDetailScreen(
    eqx: EqxState,
    ch1Clip: Boolean,
    ch2Clip: Boolean,
    onBack: () -> Unit,
    onBandChange: (Int, Int, Float) -> Unit,
    onLevelChange: (Int, Float) -> Unit,
    onToggleParametric: () -> Unit = {},
    onParametricBandChange: (Int, Float?, Float?, Float?) -> Unit = { _, _, _, _ -> },
    onReset: () -> Unit,
    onToggleBypass: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var zoomLevel by remember { mutableIntStateOf(1) }
    var activeEqMode by remember { mutableIntStateOf(0) } // 0 = Graphic 31-Band, 1 = Parametric 4-Band
    var showGuide by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Toolbar matching Screenshot 4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioColors.PanelSurface)
                .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioColors.TrackWell)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(6.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("eqx_detail_back"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = StudioColors.GoldPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Text("KEMBALI", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = StudioColors.TextPrimary)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("EQX", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StudioColors.GoldPrimary)
                Text("GRAPHIC EQUALISER", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, color = StudioColors.TextSecondary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallSilverAction("? PANDUAN", StudioColors.GoldPrimary) { showGuide = true }
                SmallSilverAction("RESET", StudioColors.TextPrimary, onReset)
                SmallSilverAction(
                    text = if (eqx.enabled) "BYPASS" else "AKTIF",
                    color = if (eqx.enabled) StudioColors.TextSecondary else StudioColors.CrimsonClip,
                    onClick = onToggleBypass
                )
            }
        }

        // Graphic / Parametric Mode Tabs + Zoom Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("GRAPHIC 31-BAND", "PARAMETRIC 4-BAND").forEachIndexed { tabIdx, label ->
                val active = activeEqMode == tabIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) StudioColors.BluePrimary.copy(alpha = 0.28f) else StudioColors.PanelSurface)
                        .border(1.dp, if (active) StudioColors.BlueElectric else StudioColors.PanelBorder, RoundedCornerShape(8.dp))
                        .clickable { activeEqMode = tabIdx }
                        .padding(vertical = 8.dp)
                        .testTag("eqx_mode_tab_$tabIdx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (active) StudioColors.BlueElectric else StudioColors.TextSecondary
                    )
                }
            }
        }

        if (activeEqMode == 0) {
            // Zoom selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sentuh & geser band untuk mengatur Graphic EQ (-12 dB s/d +12 dB)",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 10.sp,
                    color = StudioColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 2, 3).forEach { z ->
                        val active = zoomLevel == z
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) StudioColors.BlueElectric else StudioColors.PanelSurface)
                                .border(1.dp, if (active) StudioColors.BlueElectric else StudioColors.PanelBorder, RoundedCornerShape(6.dp))
                                .clickable { zoomLevel = z }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${z}x",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (active) StudioColors.ChassisDeep else StudioColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Authentic Photorealistic Brushed Silver Anodized Aluminum Faceplate
            BrushedMetalPlate(
                textureRes = R.drawable.img_brushed_silver_panel_1797355113401,
                textureAlpha = 0.94f,
                overlayBrush = Brush.verticalGradient(
                    listOf(Color(0x18FFFFFF), Color(0x00000000), Color(0x200F172A))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 2.dp,
                        brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFF64748B))),
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhillipsScrew3D(size = 14.dp)
                        Text(
                            text = "EQX - GRAPHIC EQUALISER",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                            color = Color(0xFF0F172A)
                        )
                        PhillipsScrew3D(size = 14.dp)
                    }

                    EqxChannelBank(
                        channelTitle = "CHANNEL 1",
                        bandsDb = eqx.ch1BandsDb,
                        levelDb = eqx.ch1LevelDb,
                        eqOn = eqx.enabled,
                        clipped = ch1Clip,
                        zoom = zoomLevel,
                        onBandChange = { idx, db -> onBandChange(0, idx, db) },
                        onLevelChange = { onLevelChange(0, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    EqxChannelBank(
                        channelTitle = "CHANNEL 2",
                        bandsDb = eqx.ch2BandsDb,
                        levelDb = eqx.ch2LevelDb,
                        eqOn = eqx.enabled,
                        clipped = ch2Clip,
                        zoom = zoomLevel,
                        onBandChange = { idx, db -> onBandChange(1, idx, db) },
                        onLevelChange = { onLevelChange(1, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhillipsScrew3D(size = 14.dp)
                        Row(
                            modifier = Modifier.clickable(onClick = onToggleBypass),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RedPowerRocker3D(showAcText = false, isOn = eqx.enabled)
                            Text(
                                text = if (eqx.enabled) "POWER ON" else "BYPASSED",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (eqx.enabled) Color(0xFF991B1B) else Color(0xFF475569)
                            )
                        }
                        PhillipsScrew3D(size = 14.dp)
                    }
                }
            }
        } else {
            ParametricEqEditorView(
                enabled = eqx.parametricEnabled,
                bands = eqx.parametricBands,
                onToggleEnabled = onToggleParametric,
                onBandChange = onParametricBandChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            containerColor = StudioColors.PanelSurface,
            title = { Text("Panduan EQX Graphic Equaliser", color = StudioColors.GoldPrimary) },
            text = {
                Text(
                    "• Gunakan ZOOM 2x atau 3x untuk menggeser tiap band frekuensi (20 Hz - 20 kHz) dengan lebih presisi.\n" +
                        "• Ketuk dua kali pada slider atau knob LEVEL untuk mengembalikan ke 0 dB.\n" +
                        "• Pastikan kabel INSERT di Panel Belakang tersambung agar EQX aktif memproses CH 1 & CH 2.",
                    color = StudioColors.TextSecondary,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text("MENGERTI", color = StudioColors.GoldPrimary)
                }
            }
        )
    }
}

@Composable
private fun EqxChannelBank(
    channelTitle: String,
    bandsDb: List<Float>,
    levelDb: Float,
    eqOn: Boolean,
    clipped: Boolean,
    zoom: Int,
    onBandChange: (Int, Float) -> Unit,
    onLevelChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x50E2E8F0))
            .border(1.2.dp, Color(0xFF475569), RoundedCornerShape(8.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 31-Band Horizontal Scrollable Fader Bank
        val bandWidth = (22 * zoom).dp
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            bandsDb.forEachIndexed { idx, db ->
                Column(
                    modifier = Modifier
                        .width(bandWidth)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SilverFaceplateFader(
                        db = db,
                        onDbChange = { onBandChange(idx, it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    Text(
                        text = EqxState.FREQ_LABELS_31[idx],
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 1
                    )
                }
            }
        }

        // Right Channel Controls: CHANNEL Badge, Jeweled LEDs, 3D Blue LEVEL Pot
        Column(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x40CBD5E1))
                .border(1.dp, Color(0xFF475569), RoundedCornerShape(6.dp))
                .padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0F172A))
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = channelTitle,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = Color.White
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MiniFaceplateLed("PWR", true, StudioColors.EmeraldSignal)
                MiniFaceplateLed("IN", true, StudioColors.EmeraldSignal)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MiniFaceplateLed("EQ ON", eqOn, StudioColors.AmberPeak)
                MiniFaceplateLed("CLIP", clipped, StudioColors.CrimsonClip)
            }

            ZqRotaryKnob(
                label = "LEVEL",
                minLabel = "-12",
                maxLabel = "+12",
                valueText = formatDb(levelDb, showUnit = false),
                normalized = (levelDb + 12f) / 24f,
                defaultNormalized = 0.5f,
                onNormalizedChange = { onLevelChange(it * 24f - 12f) },
                ringColor = StudioColors.KnobHighBlue,
                knobSize = 32.dp,
                lightFaceplate = true,
                blueCapStyle = true
            )
        }
    }
}

@Composable
private fun SilverFaceplateFader(
    db: Float,
    onDbChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentDb by rememberUpdatedState(db)
    val onChange by rememberUpdatedState(onDbChange)
    var heightPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onChange(0f) }) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val pad = 8.dp.toPx()
                    val usable = (heightPx - pad * 2f).coerceAtLeast(1f)
                    val norm = (currentDb + 12f) / 24f
                    val next = (norm - dragAmount.y / usable).coerceIn(0f, 1f)
                    onChange(next * 24f - 12f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 8.dp.toPx()
            val top = pad
            val bottom = size.height - pad
            val h = (bottom - top).coerceAtLeast(1f)
            val cx = size.width * 0.5f
            val midY = top + h * 0.5f

            // Printed silkscreen horizontal tick marks (+12, +6, 0, -6, -12)
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val ty = top + h * frac
                val isCenter = frac == 0.5f
                drawLine(
                    color = if (isCenter) Color(0xFF0F172A) else Color(0xFF64748B),
                    start = Offset(cx - 8.dp.toPx(), ty),
                    end = Offset(cx + 8.dp.toPx(), ty),
                    strokeWidth = if (isCenter) 1.5.dp.toPx() else 0.7.dp.toPx()
                )
            }

            // Recessed dark vertical track slot
            drawRoundRect(
                color = Color(0xFF090B0E),
                topLeft = Offset(cx - 1.5.dp.toPx(), top),
                size = Size(3.dp.toPx(), h),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )

            // 3D Molded Dual-Ridge Black EQ Slider Cap
            val norm = ((currentDb + 12f) / 24f).coerceIn(0f, 1f)
            val ky = bottom - norm * h
            val capW = 14.5.dp.toPx()
            val capH = 11.5.dp.toPx()
            val capLeft = cx - capW / 2f
            val capTop = ky - capH / 2f

            // Cap drop shadow on silver plate
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(capLeft, capTop + 2.dp.toPx()),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Molded charcoal-black dual-ridge body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF475569), Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF020617)),
                    startY = capTop,
                    endY = capTop + capH
                ),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = 0.7.dp.toPx())
            )
            // Crisp white horizontal pointer line
            drawLine(
                color = Color.White,
                start = Offset(capLeft + 2.dp.toPx(), ky),
                end = Offset(capLeft + capW - 2.dp.toPx(), ky),
                strokeWidth = 1.4.dp.toPx()
            )
        }
    }
}

@Composable
private fun MiniFaceplateLed(label: String, lit: Boolean, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        JeweledLed3D(color = color, lit = lit, size = 8.dp)
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.sp,
            color = Color(0xFF0F172A)
        )
    }
}

@Composable
private fun SmallSilverAction(text: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(StudioColors.TrackWell)
            .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = color
        )
    }
}

@Composable
private fun ParametricEqEditorView(
    enabled: Boolean,
    bands: List<ParametricBand>,
    onToggleEnabled: () -> Unit,
    onBandChange: (Int, Float?, Float?, Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    val bandNames = listOf("BAND 1 • LOW", "BAND 2 • LO-MID", "BAND 3 • HI-MID", "BAND 4 • HIGH")
    val bandColors = listOf(StudioColors.KnobLowOrange, StudioColors.EmeraldSignal, StudioColors.BlueElectric, StudioColors.KnobAux1Cyan)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.PanelSurface)
            .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("4-BAND PARAMETRIC EQ", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StudioColors.BlueElectric)
                Text("Atur Frekuensi (Hz), Lebar Q, dan Gain (dB) secara presisi", fontFamily = SpaceGroteskFamily, fontSize = 10.sp, color = StudioColors.TextSecondary)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (enabled) StudioColors.EmeraldSignal.copy(alpha = 0.2f) else StudioColors.CrimsonClip.copy(alpha = 0.2f))
                    .border(1.dp, if (enabled) StudioColors.EmeraldSignal else StudioColors.CrimsonClip, RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleEnabled)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (enabled) "PEQ ON" else "BYPASS",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (enabled) StudioColors.EmeraldSignal else StudioColors.CrimsonClip
                )
            }
        }

        // Visual frequency bar summary
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(StudioColors.TrackWell)
        ) {
            val midY = size.height * 0.5f
            drawLine(Color(0xFF334155), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
            bands.forEachIndexed { i, b ->
                val xFrac = ((kotlin.math.ln(b.freqHz.toDouble()) - kotlin.math.ln(25.0)) / (kotlin.math.ln(18000.0) - kotlin.math.ln(25.0)))
                    .toFloat().coerceIn(0.05f, 0.95f)
                val x = xFrac * size.width
                val y = midY - (b.gainDb / 12f) * (size.height * 0.4f)
                drawCircle(color = bandColors.getOrElse(i) { StudioColors.BlueElectric }, radius = 6.dp.toPx(), center = Offset(x, y))
                drawLine(
                    color = bandColors.getOrElse(i) { StudioColors.BlueElectric }.copy(alpha = 0.5f),
                    start = Offset(x, midY),
                    end = Offset(x, y),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        bands.forEachIndexed { idx, band ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioColors.TrackWell)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = bandNames.getOrElse(idx) { "BAND ${idx + 1}" },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = bandColors.getOrElse(idx) { StudioColors.BlueElectric }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val freqNorm = ((band.freqHz - 25f) / 17975f).coerceIn(0f, 1f)
                    ZqRotaryKnob(
                        label = "FREQ", minLabel = "25Hz", maxLabel = "18K",
                        valueText = if (band.freqHz >= 1000f) "${"%.1f".format(band.freqHz / 1000f)}k" else "${band.freqHz.roundToInt()}Hz",
                        normalized = freqNorm,
                        defaultNormalized = freqNorm,
                        onNormalizedChange = { n -> onBandChange(idx, 25f + n * 17975f, null, null) },
                        ringColor = bandColors.getOrElse(idx) { StudioColors.BlueElectric },
                        modifier = Modifier.weight(1f)
                    )
                    ZqRotaryKnob(
                        label = "Q WIDTH", minLabel = "0.4", maxLabel = "6.0",
                        valueText = "%.1f".format(band.q),
                        normalized = ((band.q - 0.4f) / 5.6f).coerceIn(0f, 1f),
                        defaultNormalized = 1.0f / 5.6f,
                        onNormalizedChange = { n -> onBandChange(idx, null, 0.4f + n * 5.6f, null) },
                        ringColor = StudioColors.BluePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ZqRotaryKnob(
                        label = "GAIN", minLabel = "-12", maxLabel = "+12",
                        valueText = formatDb(band.gainDb, showUnit = true),
                        normalized = ((band.gainDb + 12f) / 24f).coerceIn(0f, 1f),
                        defaultNormalized = 0.5f,
                        onNormalizedChange = { n -> onBandChange(idx, null, null, n * 24f - 12f) },
                        ringColor = StudioColors.EmeraldSignal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

