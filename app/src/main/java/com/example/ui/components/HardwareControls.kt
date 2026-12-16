package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AnalyzerMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StudioColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun dbToFaderNorm(db: Float): Float {
    val clamped = db.coerceIn(-60f, 10f)
    return if (clamped >= 0f) {
        0.75f + (clamped / 10f) * 0.25f
    } else {
        ((clamped + 60f) / 60f) * 0.75f
    }
}

fun faderNormToDb(norm: Float): Float {
    val n = norm.coerceIn(0f, 1f)
    return if (n >= 0.75f) {
        ((n - 0.75f) / 0.25f) * 10f
    } else {
        (n / 0.75f) * 60f - 60f
    }
}

fun formatDb(db: Float, showUnit: Boolean = true): String {
    val body = when {
        db <= -59.5f -> "-∞"
        db >= 0.05f -> "+${"%.1f".format(db).replace('.', ',')}"
        db <= -0.05f -> "${"%.1f".format(db).replace('.', ',')}"
        else -> "0.0"
    }
    return if (showUnit && body != "-∞") "$body dB" else body
}

enum class GroovedCapStyle { SILVER_RED_LINE, RED_WHITE_LINE, SILVER_BLUE_LINE, BLUE_WHITE_LINE }

@Composable
fun ZqRotaryKnob(
    label: String,
    minLabel: String,
    maxLabel: String,
    valueText: String,
    normalized: Float,
    defaultNormalized: Float,
    onNormalizedChange: (Float) -> Unit,
    ringColor: Color,
    modifier: Modifier = Modifier,
    knobSize: Dp = 32.dp,
    lightFaceplate: Boolean = false,
    blueCapStyle: Boolean = false,
    testTag: String = "knob"
) {
    val currentNorm by rememberUpdatedState(normalized)
    val onChange by rememberUpdatedState(onNormalizedChange)

    val labelColor = if (lightFaceplate) Color(0xFF0F172A) else StudioColors.TextSecondary
    val minMaxColor = if (lightFaceplate) Color(0xFF334155) else StudioColors.TextMuted
    val valColor = if (lightFaceplate) Color(0xFF0F172A) else StudioColors.TextPrimary

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 9.sp,
            color = labelColor,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = minLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 6.5.sp,
                color = minMaxColor,
                modifier = Modifier.width(15.dp),
                textAlign = TextAlign.End
            )
            Box(
                modifier = Modifier
                    .size(knobSize)
                    .testTag(testTag)
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onChange(defaultNormalized) })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val delta = (-dragAmount.y + dragAmount.x * 0.5f) / 120f
                            onChange((currentNorm + delta).coerceIn(0f, 1f))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 2.5.dp.toPx()
                    val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                    val topLeft = Offset(pad, pad)
                    val startAngle = 135f
                    val sweepMax = 270f
                    val clampedNorm = currentNorm.coerceIn(0f, 1f)
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val r = this.size.minDimension * 0.35f

                    if (blueCapStyle) {
                        // Radial dial calibration ticks like physical EQX pot
                        val tickOuter = this.size.minDimension * 0.49f
                        val tickInner = this.size.minDimension * 0.40f
                        for (t in 0..10) {
                            val a = (startAngle + (t / 10f) * sweepMax) * PI / 180.0
                            drawLine(
                                color = Color(0xFF0F172A),
                                start = Offset(c.x + (tickInner * cos(a)).toFloat(), c.y + (tickInner * sin(a)).toFloat()),
                                end = Offset(c.x + (tickOuter * cos(a)).toFloat(), c.y + (tickOuter * sin(a)).toFloat()),
                                strokeWidth = if (t == 5) 1.4.dp.toPx() else 0.9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    } else {
                        // Dark recessed LED trough + glowing halo + colored value arc
                        drawArc(
                            color = Color(0xFF0A0C10),
                            startAngle = startAngle,
                            sweepAngle = sweepMax,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor.copy(alpha = 0.25f),
                            startAngle = startAngle,
                            sweepAngle = sweepMax * clampedNorm,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = startAngle,
                            sweepAngle = sweepMax * clampedNorm,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 3D Ambient drop shadow beneath physical knob skirt
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.68f),
                        radius = r * 1.06f,
                        center = Offset(c.x + 0.8.dp.toPx(), c.y + 1.8.dp.toPx())
                    )

                    // Outer dark knurled rubber/aluminum skirt
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF333A48), Color(0xFF13161E), Color(0xFF090B0F)),
                            start = Offset(c.x - r, c.y - r),
                            end = Offset(c.x + r, c.y + r)
                        ),
                        radius = r,
                        center = c
                    )

                    // Subtle knurled perimeter teeth
                    val knurlCount = 16
                    for (k in 0 until knurlCount) {
                        val ka = (k * (360.0 / knurlCount)) * PI / 180.0
                        val kx1 = c.x + (r * 0.82f * cos(ka)).toFloat()
                        val ky1 = c.y + (r * 0.82f * sin(ka)).toFloat()
                        val kx2 = c.x + (r * 0.99f * cos(ka)).toFloat()
                        val ky2 = c.y + (r * 0.99f * sin(ka)).toFloat()
                        drawLine(
                            color = Color.Black.copy(alpha = 0.48f),
                            start = Offset(kx1, ky1),
                            end = Offset(kx2, ky2),
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }

                    // Top conical cap with specular metallic bevel
                    val innerR = r * 0.75f
                    val capColors = if (blueCapStyle) {
                        listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF1E3A8A))
                    } else {
                        listOf(Color(0xFF4B5568), Color(0xFF242936), Color(0xFF13161F))
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = capColors,
                            center = Offset(c.x - innerR * 0.35f, c.y - innerR * 0.35f),
                            radius = innerR * 1.55f
                        ),
                        radius = innerR,
                        center = c
                    )
                    // Specular chamfer rim
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.45f)),
                            start = Offset(c.x - innerR, c.y - innerR),
                            end = Offset(c.x + innerR, c.y + innerR)
                        ),
                        radius = innerR,
                        center = c,
                        style = Stroke(width = 0.9.dp.toPx())
                    )

                    // Crisp white machined pointer line
                    val angleDeg = startAngle + sweepMax * clampedNorm
                    val rad = angleDeg * (PI / 180.0)
                    val startPtr = Offset(
                        c.x + (innerR * 0.12f * cos(rad)).toFloat(),
                        c.y + (innerR * 0.12f * sin(rad)).toFloat()
                    )
                    val endPtr = Offset(
                        c.x + (r * 0.92f * cos(rad)).toFloat(),
                        c.y + (r * 0.92f * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = Color.White,
                        start = startPtr,
                        end = endPtr,
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = maxLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 6.5.sp,
                color = minMaxColor,
                modifier = Modifier.width(15.dp),
                textAlign = TextAlign.Start
            )
        }
        Text(
            text = valueText,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 9.sp,
            color = valColor,
            maxLines = 1
        )
    }
}

@Composable
fun ZqGroovedFader(
    valueDb: Float,
    onValueChange: (Float) -> Unit,
    capStyle: GroovedCapStyle,
    modifier: Modifier = Modifier,
    testTag: String = "fader"
) {
    val currentDb by rememberUpdatedState(valueDb)
    val onChange by rememberUpdatedState(onValueChange)
    var heightPx by remember { mutableFloatStateOf(1f) }

    // 3D Concave Metallic Cap Gradient (bright top lip -> brushed mid -> darker concave recess -> bright lower rim -> shadow bottom)
    val capStops = when (capStyle) {
        GroovedCapStyle.SILVER_RED_LINE,
        GroovedCapStyle.SILVER_BLUE_LINE -> listOf(
            Color(0xFFF8FAFC),
            Color(0xFFE2E8F0),
            Color(0xFF94A3B8),
            Color(0xFFCBD5E1),
            Color(0xFFF1F5F9),
            Color(0xFF94A3B8),
            Color(0xFF475569)
        )
        GroovedCapStyle.RED_WHITE_LINE -> listOf(
            Color(0xFFFCA5A5),
            Color(0xFFEF4444),
            Color(0xFF991B1B),
            Color(0xFFDC2626),
            Color(0xFFEF4444),
            Color(0xFF991B1B),
            Color(0xFF450A0A)
        )
        GroovedCapStyle.BLUE_WHITE_LINE -> listOf(
            Color(0xFF93C5FD),
            Color(0xFF3B82F6),
            Color(0xFF1E3A8A),
            Color(0xFF2563EB),
            Color(0xFF3B82F6),
            Color(0xFF1D4ED8),
            Color(0xFF0F172A)
        )
    }
    val lineColor = when (capStyle) {
        GroovedCapStyle.SILVER_RED_LINE -> Color(0xFFEF4444)
        GroovedCapStyle.SILVER_BLUE_LINE -> Color(0xFF2563EB)
        GroovedCapStyle.RED_WHITE_LINE,
        GroovedCapStyle.BLUE_WHITE_LINE -> Color.White
    }

    Box(
        modifier = modifier
            .testTag(testTag)
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onChange(0f) })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val padPx = 15.dp.toPx()
                    val usable = (heightPx - padPx * 2f).coerceAtLeast(1f)
                    val curNorm = dbToFaderNorm(currentDb)
                    val deltaNorm = -dragAmount.y / usable
                    onChange(faderNormToDb((curNorm + deltaNorm).coerceIn(0f, 1f)))
                }
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val padY = 14.dp.toPx()
                val top = padY
                val bottom = size.height - padY
                val h = (bottom - top).coerceAtLeast(1f)
                val cx = size.width * 0.48f

                // Scale ticks on right & left of track
                val tickDbs = listOf(10f, 5f, 0f, -5f, -10f, -20f, -30f, -40f, -50f, -60f)
                tickDbs.forEach { tDb ->
                    val y = bottom - dbToFaderNorm(tDb) * h
                    val isZero = tDb == 0f
                    val tickStart = cx + 10.dp.toPx()
                    val tickEnd = cx + (if (isZero) 19.dp.toPx() else 16.dp.toPx())
                    drawLine(
                        color = if (isZero) Color.White else StudioColors.TextMuted.copy(alpha = 0.65f),
                        start = Offset(tickStart, y),
                        end = Offset(tickEnd, y),
                        strokeWidth = if (isZero) 1.6.dp.toPx() else 0.9.dp.toPx()
                    )
                    if (isZero) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(cx - 17.dp.toPx(), y),
                            end = Offset(cx - 10.dp.toPx(), y),
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }
                }

                // Deep recessed fader slot well with beveled edge
                val slotW = 4.6.dp.toPx()
                drawRoundRect(
                    color = Color(0xFF020305),
                    topLeft = Offset(cx - slotW / 2f, top),
                    size = Size(slotW, h),
                    cornerRadius = CornerRadius(2.3.dp.toPx(), 2.3.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF334155).copy(alpha = 0.65f),
                    topLeft = Offset(cx - slotW / 2f, top),
                    size = Size(slotW, h),
                    cornerRadius = CornerRadius(2.3.dp.toPx(), 2.3.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )

                // Top & Bottom mounting screws on fader plate
                listOf(top - 6.dp.toPx(), bottom + 6.dp.toPx()).forEach { sy ->
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF94A3B8), Color(0xFF1E293B))),
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx, sy)
                    )
                    drawCircle(
                        color = Color(0xFF0F172A),
                        radius = 1.2.dp.toPx(),
                        center = Offset(cx, sy)
                    )
                }

                // 3D Grooved Metallic Fader Cap
                val norm = dbToFaderNorm(currentDb)
                val capY = bottom - norm * h
                val capW = 28.dp.toPx()
                val capH = 26.dp.toPx()
                val capLeft = cx - capW / 2f
                val capTop = capY - capH / 2f

                // Multi-pass ambient drop shadow under fader cap
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(capLeft - 1.dp.toPx(), capTop + 3.dp.toPx()),
                    size = Size(capW + 2.dp.toPx(), capH + 3.dp.toPx()),
                    cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.72f),
                    topLeft = Offset(capLeft, capTop + 2.dp.toPx()),
                    size = Size(capW, capH + 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // Cap molded metallic body
                drawRoundRect(
                    brush = Brush.verticalGradient(capStops, startY = capTop, endY = capTop + capH),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Crisp outer specular bevel rim
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.55f)),
                        startY = capTop,
                        endY = capTop + capH
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Machined finger grip grooves
                for (g in listOf(-8.5f, -5.2f, 5.2f, 8.5f)) {
                    val gy = capY + g.dp.toPx() * 0.88f
                    drawLine(
                        color = Color.Black.copy(alpha = 0.35f),
                        start = Offset(capLeft + 1.8.dp.toPx(), gy),
                        end = Offset(capLeft + capW - 1.8.dp.toPx(), gy),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(capLeft + 1.8.dp.toPx(), gy + 0.9.dp.toPx()),
                        end = Offset(capLeft + capW - 1.8.dp.toPx(), gy + 0.9.dp.toPx()),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }

                // High-contrast center indicator stripe
                drawLine(
                    color = lineColor,
                    start = Offset(capLeft + 0.8.dp.toPx(), capY),
                    end = Offset(capLeft + capW - 0.8.dp.toPx(), capY),
                    strokeWidth = 2.4.dp.toPx()
                )
            }

            // Right dB scale numerals
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 9.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                listOf("10", "5", "0", "5", "10", "20", "30", "40", "50", "60").forEach { lbl ->
                    Text(
                        text = lbl,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 6.5.sp,
                        fontWeight = if (lbl == "0") FontWeight.Bold else FontWeight.Normal,
                        color = if (lbl == "0") StudioColors.TextPrimary else StudioColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun ZqMasterStereoMeter(
    levelL: Float,
    levelR: Float,
    clippedL: Boolean,
    clippedR: Boolean,
    peakHoldEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    var peakL by remember { mutableFloatStateOf(0f) }
    var peakR by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(levelL, levelR, peakHoldEnabled) {
        if (!peakHoldEnabled) {
            peakL = 0f; peakR = 0f
        } else {
            peakL = if (levelL >= peakL) levelL else peakL * 0.96f
            peakR = if (levelR >= peakR) levelR else peakR * 0.96f
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("L", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextSecondary)
                Text("CLIP", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = if (clippedL) StudioColors.CrimsonClip else StudioColors.TextMuted)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("R", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextSecondary)
                Text("CLIP", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = if (clippedR) StudioColors.CrimsonClip else StudioColors.TextMuted)
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF06070A))
                .border(1.dp, Color(0xFF282E3A), RoundedCornerShape(5.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            val segments = 28
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MeterColumnCanvas(
                    level = levelL,
                    peak = peakL,
                    peakHold = peakHoldEnabled,
                    segments = segments,
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                )

                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    listOf("0", "-3", "-6", "-10", "-15", "-20", "-30", "-40").forEach { db ->
                        Text(
                            text = db,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 6.5.sp,
                            color = if (db == "0") StudioColors.CrimsonClip else StudioColors.TextMuted
                        )
                    }
                }

                MeterColumnCanvas(
                    level = levelR,
                    peak = peakR,
                    peakHold = peakHoldEnabled,
                    segments = segments,
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun MeterColumnCanvas(
    level: Float,
    peak: Float,
    peakHold: Boolean,
    segments: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val segGap = 1.4.dp.toPx()
        val segH = ((size.height - segGap * (segments - 1)) / segments).coerceAtLeast(1.5f)
        val peakIdx = (peak * segments).roundToInt().coerceIn(0, segments - 1)

        for (i in 0 until segments) {
            val frac = (i + 1).toFloat() / segments
            val segColor = when {
                frac > 0.88f -> StudioColors.CrimsonClip
                frac > 0.68f -> StudioColors.BlueElectric
                frac > 0.44f -> StudioColors.BluePrimary
                else -> StudioColors.EmeraldSignal
            }
            val y = size.height - (i + 1) * segH - i * segGap
            val lit = level >= (i.toFloat() / segments) + 0.02f || (peakHold && peak > 0.04f && i == peakIdx)
            if (lit) {
                drawRoundRect(
                    color = segColor.copy(alpha = 0.25f),
                    topLeft = Offset(-1.dp.toPx(), y - 0.5.dp.toPx()),
                    size = Size(size.width + 2.dp.toPx(), segH + 1.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }
            drawRoundRect(
                color = if (lit) segColor else Color(0xFF1A1416),
                topLeft = Offset(0f, y),
                size = Size(size.width, segH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

@Composable
fun LedMeterBar(
    levelL: Float,
    levelR: Float,
    peakHoldEnabled: Boolean,
    modifier: Modifier = Modifier,
    segments: Int = 16
) {
    var peakL by remember { mutableFloatStateOf(0f) }
    var peakR by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(levelL, levelR, peakHoldEnabled) {
        if (!peakHoldEnabled) {
            peakL = 0f; peakR = 0f
        } else {
            peakL = if (levelL >= peakL) levelL else peakL * 0.96f
            peakR = if (levelR >= peakR) levelR else peakR * 0.96f
        }
    }

    Canvas(modifier = modifier) {
        val gap = 2.dp.toPx()
        val colW = ((size.width - gap) / 2f).coerceAtLeast(2f)
        val segGap = 1.5.dp.toPx()
        val segH = ((size.height - segGap * (segments - 1)) / segments).coerceAtLeast(1.5f)
        val peakIdxL = (peakL * segments).roundToInt().coerceIn(0, segments - 1)
        val peakIdxR = (peakR * segments).roundToInt().coerceIn(0, segments - 1)

        for (i in 0 until segments) {
            val frac = (i + 1).toFloat() / segments
            val segColor = when {
                frac > 0.86f -> StudioColors.CrimsonClip
                frac > 0.65f -> StudioColors.AmberPeak
                else -> StudioColors.EmeraldSignal
            }
            val y = size.height - (i + 1) * segH - i * segGap
            val litL = levelL >= (i.toFloat() / segments) + 0.02f || (peakHoldEnabled && peakL > 0.04f && i == peakIdxL)
            val litR = levelR >= (i.toFloat() / segments) + 0.02f || (peakHoldEnabled && peakR > 0.04f && i == peakIdxR)

            drawRoundRect(
                color = if (litL) segColor else StudioColors.TrackWell,
                topLeft = Offset(0f, y),
                size = Size(colW, segH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
            drawRoundRect(
                color = if (litR) segColor else StudioColors.TrackWell,
                topLeft = Offset(colW + gap, y),
                size = Size(colW, segH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

@Composable
fun HardwareSmallButton(
    text: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "hw_btn"
) {
    val bgBrush = if (active) {
        Brush.verticalGradient(
            listOf(activeColor.copy(alpha = 0.42f), activeColor.copy(alpha = 0.22f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF1D222B), Color(0xFF0E1117))
        )
    }
    val borderCol = if (active) activeColor else Color(0xFF3A3138)
    val txtCol = if (active) Color.White else StudioColors.TextSecondary

    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgBrush)
            .border(1.dp, borderCol, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.5.sp,
            color = txtCol,
            maxLines = 1
        )
    }
}

@Composable
fun ClipLedDot(
    lit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "CLIP",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 6.5.sp,
            color = if (lit) StudioColors.CrimsonClip else StudioColors.TextMuted
        )
        JeweledLed3D(
            color = StudioColors.CrimsonClip,
            lit = lit,
            size = 7.dp
        )
    }
}

@Composable
fun SpectrumAnalyzerCanvas(
    bands: List<Float>,
    mode: AnalyzerMode,
    modifier: Modifier = Modifier,
    showFrequencyLabels: Boolean = true,
    compactLabels: Boolean = false
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF05070A))
                .padding(horizontal = 3.dp, vertical = 3.dp)
        ) {
            val w = size.width
            val h = size.height
            if (bands.isEmpty()) return@Canvas
            val n = bands.size

            // Subtle analyzer grid
            for (g in 1..3) {
                val gy = h * (g / 4f)
                drawLine(Color(0xFF1A202C), Offset(0f, gy), Offset(w, gy), 0.7.dp.toPx())
            }

            when (mode) {
                AnalyzerMode.BARS -> {
                    val gap = 1.5.dp.toPx()
                    val barW = ((w - gap * (n - 1)) / n).coerceAtLeast(1.5f)
                    bands.forEachIndexed { idx, level ->
                        val barH = (level.coerceIn(0f, 1f) * h).coerceAtLeast(2.dp.toPx())
                        val x = idx * (barW + gap)
                        val y = h - barH
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    StudioColors.BlueElectric,
                                    StudioColors.BluePrimary,
                                    Color(0xFF1E3A8A)
                                ),
                                startY = 0f,
                                endY = h
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }

                AnalyzerMode.CURVE -> {
                    val linePath = Path()
                    val fillPath = Path()
                    val stepX = w / (n - 1).coerceAtLeast(1)
                    bands.forEachIndexed { idx, level ->
                        val x = idx * stepX
                        val y = h - level.coerceIn(0f, 1f) * h
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            val prevX = (idx - 1) * stepX
                            val prevY = h - bands[idx - 1].coerceIn(0f, 1f) * h
                            val cx = (prevX + x) * 0.5f
                            linePath.cubicTo(cx, prevY, cx, y, x, y)
                            fillPath.cubicTo(cx, prevY, cx, y, x, y)
                        }
                    }
                    fillPath.lineTo(w, h); fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(StudioColors.GoldPrimary.copy(alpha = 0.45f), StudioColors.CyanSolo.copy(alpha = 0.08f))
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = StudioColors.GoldHighlight,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                AnalyzerMode.MIRROR -> {
                    val gap = 1.5.dp.toPx()
                    val barW = ((w - gap * (n - 1)) / n).coerceAtLeast(1.5f)
                    val midY = h * 0.5f
                    bands.forEachIndexed { idx, level ->
                        val halfH = (level.coerceIn(0f, 1f) * midY).coerceAtLeast(1.5.dp.toPx())
                        val x = idx * (barW + gap)
                        drawRoundRect(
                            color = StudioColors.CyanSolo,
                            topLeft = Offset(x, midY - halfH),
                            size = Size(barW, halfH * 2f),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
            }
        }

        if (showFrequencyLabels) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val labels = if (compactLabels) {
                    listOf("20", "100", "500", "1k", "5k", "20k")
                } else {
                    listOf("20Hz", "100Hz", "500Hz", "1kHz", "5kHz", "20kHz")
                }
                labels.forEach { freq ->
                    Text(
                        text = freq,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (compactLabels) 6.sp else 9.sp,
                        color = StudioColors.TextMuted
                    )
                }
            }
        }
    }
}
