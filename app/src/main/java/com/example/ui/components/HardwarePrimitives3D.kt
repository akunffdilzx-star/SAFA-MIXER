package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StudioColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BrushedMetalPlate(
    @DrawableRes textureRes: Int,
    modifier: Modifier = Modifier,
    textureAlpha: Float = 0.85f,
    overlayBrush: Brush? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = textureRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(textureAlpha)
        )
        if (overlayBrush != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(overlayBrush)
            )
        }
        content()
    }
}

@Composable
fun PhillipsScrew3D(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.48f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        // Recessed mounting well shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.6f),
            radius = r * 1.06f,
            center = Offset(c.x + 0.6.dp.toPx(), c.y + 1.dp.toPx())
        )
        // Metallic dome head
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFF334155)),
                center = Offset(c.x - r * 0.35f, c.y - r * 0.35f),
                radius = r * 1.45f
            ),
            radius = r,
            center = c
        )
        // Outer chamfer highlight
        drawCircle(
            color = Color(0xFF1E293B),
            radius = r,
            center = c,
            style = Stroke(width = 0.8.dp.toPx())
        )
        // Phillips cross slots
        val arm = r * 0.56f
        val slotW = (r * 0.28f).coerceAtLeast(1.4.dp.toPx())
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(c.x - arm, c.y),
            end = Offset(c.x + arm, c.y),
            strokeWidth = slotW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(c.x, c.y - arm),
            end = Offset(c.x, c.y + arm),
            strokeWidth = slotW,
            cap = StrokeCap.Round
        )
        // Subtle metallic edge inside cross slot
        drawCircle(
            color = Color(0xFF475569).copy(alpha = 0.5f),
            radius = slotW * 0.38f,
            center = Offset(c.x + 0.4.dp.toPx(), c.y + 0.4.dp.toPx())
        )
    }
}

@Composable
fun JeweledLed3D(
    color: Color,
    lit: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 9.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.44f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        if (lit) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.72f), color.copy(alpha = 0.18f), Color.Transparent),
                    center = c,
                    radius = r * 2.1f
                ),
                radius = r * 2.1f,
                center = c
            )
        }
        // Dark chrome bezel
        drawCircle(
            color = Color(0xFF1E293B),
            radius = r * 1.15f,
            center = c
        )
        // Jewel dome
        val darkTone = Color(
            red = color.red * 0.25f,
            green = color.green * 0.25f,
            blue = color.blue * 0.25f,
            alpha = 1f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (lit) {
                    listOf(Color.White, color, Color(color.red * 0.55f, color.green * 0.55f, color.blue * 0.55f, 1f))
                } else {
                    listOf(Color(color.red * 0.42f, color.green * 0.42f, color.blue * 0.42f, 1f), darkTone, Color(0xFF0A0D12))
                },
                center = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                radius = r * 1.3f
            ),
            radius = r,
            center = c
        )
    }
}

@Composable
fun TrsJack3D(
    ringHighlightColor: Color?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension * 0.46f

        // Selection / patch ring glow
        if (ringHighlightColor != null) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringHighlightColor.copy(alpha = 0.65f), Color.Transparent),
                    center = c,
                    radius = r * 1.26f
                ),
                radius = r * 1.26f,
                center = c
            )
        }

        // Ambient shadow beneath hex nut
        drawCircle(
            color = Color.Black.copy(alpha = 0.7f),
            radius = r * 1.03f,
            center = Offset(c.x + 1.dp.toPx(), c.y + 1.5.dp.toPx())
        )

        // 6-sided machined steel hex nut
        val hexPath = Path()
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 30.0) * PI / 180.0
            val px = c.x + (r * cos(angle)).toFloat()
            val py = c.y + (r * sin(angle)).toFloat()
            if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
        }
        hexPath.close()
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF1F5F9), Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFCBD5E1)),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            )
        )
        drawPath(
            path = hexPath,
            color = ringHighlightColor ?: Color(0xFF334155),
            style = Stroke(width = if (ringHighlightColor != null) 1.5.dp.toPx() else 0.9.dp.toPx())
        )

        // Dark recessed washer collar
        drawCircle(
            color = Color(0xFF1E293B),
            radius = r * 0.76f,
            center = c
        )
        // Bright silver threaded ferrule rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFCBD5E1)),
                start = Offset(c.x - r * 0.6f, c.y - r * 0.6f),
                end = Offset(c.x + r * 0.6f, c.y + r * 0.6f)
            ),
            radius = r * 0.68f,
            center = c
        )
        // Deep dark recessed 1/4" TRS socket bore
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF020305), Color(0xFF0F131A)),
                center = c,
                radius = r * 0.52f
            ),
            radius = r * 0.5f,
            center = c
        )
        // Subtle brass contact ring inside bore
        drawCircle(
            color = Color(0xFFB48332).copy(alpha = 0.55f),
            radius = r * 0.36f,
            center = c,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
fun XlrComboJack3D(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension * 0.47f

        // Outer shadow & flange
        drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = r * 1.03f, center = Offset(c.x, c.y + 1.2.dp.toPx()))
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF2B3240), Color(0xFF11151D)),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            ),
            radius = r,
            center = c
        )
        drawCircle(color = Color(0xFF475569), radius = r, center = c, style = Stroke(width = 1.dp.toPx()))

        // 2 diagonal flange rivets
        listOf(
            Offset(c.x - r * 0.68f, c.y - r * 0.52f),
            Offset(c.x + r * 0.68f, c.y + r * 0.52f)
        ).forEach { rv ->
            drawCircle(color = Color(0xFF94A3B8), radius = 1.8.dp.toPx(), center = rv)
            drawCircle(color = Color(0xFF0F172A), radius = 0.8.dp.toPx(), center = rv)
        }

        // Silver Neutrik push-latch tab at top center
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B))),
            topLeft = Offset(c.x - 3.5.dp.toPx(), c.y - r * 0.92f),
            size = Size(7.dp.toPx(), 4.5.dp.toPx()),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
        )

        // Inner circular bezel
        drawCircle(color = Color(0xFF06080B), radius = r * 0.72f, center = c)
        drawCircle(color = Color(0xFF334155), radius = r * 0.72f, center = c, style = Stroke(width = 0.9.dp.toPx()))

        // 3 XLR pin sockets + center TRS opening
        val pinOffsets = listOf(
            Offset(c.x - r * 0.34f, c.y - r * 0.14f),
            Offset(c.x + r * 0.34f, c.y - r * 0.14f),
            Offset(c.x, c.y + r * 0.38f)
        )
        pinOffsets.forEach { p ->
            drawCircle(color = Color(0xFF94A3B8), radius = 2.6.dp.toPx(), center = p)
            drawCircle(color = Color(0xFF030406), radius = 1.5.dp.toPx(), center = p)
        }
        // Central TRS combo hole
        drawCircle(color = Color(0xFF1A202C), radius = r * 0.28f, center = c)
        drawCircle(color = Color(0xFF020305), radius = r * 0.21f, center = c)
    }
}

@Composable
fun IecAcInlet3D(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .width(34.dp)
            .height(26.dp)
    ) {
        val w = size.width
        val h = size.height
        // Outer molded plastic housing
        drawRoundRect(
            color = Color(0xFF080A0E),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Trapezoidal socket cavity
        val trap = Path().apply {
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.42f)
            lineTo(w * 0.88f, h * 0.84f)
            lineTo(w * 0.12f, h * 0.84f)
            lineTo(w * 0.12f, h * 0.42f)
            close()
        }
        drawPath(trap, Color(0xFF020304))
        drawPath(trap, Color(0xFF1E293B), style = Stroke(width = 0.8.dp.toPx()))

        // 3 brass prongs (top center ground, bottom left/right live/neutral)
        val prongW = 2.6.dp.toPx()
        val prongH = 5.5.dp.toPx()
        val brassBrush = Brush.verticalGradient(listOf(Color(0xFFFDE68A), Color(0xFFB45309)))
        listOf(
            Offset(w * 0.5f - prongW / 2f, h * 0.24f),
            Offset(w * 0.27f - prongW / 2f, h * 0.54f),
            Offset(w * 0.73f - prongW / 2f, h * 0.54f)
        ).forEach { pos ->
            drawRoundRect(
                brush = brassBrush,
                topLeft = pos,
                size = Size(prongW, prongH),
                cornerRadius = CornerRadius(0.6.dp.toPx(), 0.6.dp.toPx())
            )
        }
    }
}

@Composable
fun RedPowerRocker3D(
    modifier: Modifier = Modifier,
    showAcText: Boolean = true,
    isOn: Boolean = true
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "POWER",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.sp,
            color = StudioColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(28.dp)
        ) {
            val w = size.width
            val h = size.height
            // Outer black bezel frame
            drawRoundRect(
                color = Color(0xFF0A0C10),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx())
            )
            // Illuminated red rocker paddle
            val pad = 2.5.dp.toPx()
            val paddleColors = if (isOn) {
                listOf(Color(0xFFF87171), Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFF7F1D1D))
            } else {
                listOf(Color(0xFF7F1D1D), Color(0xFF450A0A))
            }
            drawRoundRect(
                brush = Brush.verticalGradient(paddleColors),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Center hinge seam
            drawLine(
                color = Color.Black.copy(alpha = 0.45f),
                start = Offset(pad, h * 0.5f),
                end = Offset(w - pad, h * 0.5f),
                strokeWidth = 1.2.dp.toPx()
            )
            // Top "I" marking
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(w * 0.5f, h * 0.22f),
                end = Offset(w * 0.5f, h * 0.36f),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Bottom "O" marking
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = 2.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.73f),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }
        if (showAcText) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "AC 220V",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 6.sp,
                color = StudioColors.TextMuted
            )
        }
    }
}

@Composable
fun SerialBarcodeGraphic(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Color(0xFFE2E8F0))
            .border(0.8.dp, Color(0xFF64748B), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .width(58.dp)
                .height(14.dp)
        ) {
            val widths = listOf(1.5f, 1f, 2.5f, 1f, 1.8f, 0.8f, 2.2f, 1f, 1.5f, 2.4f, 0.9f, 1.7f, 1.2f, 2.6f, 0.8f, 1.6f, 1.2f, 2f)
            var x = 0f
            val step = size.width / (widths.sum() + widths.size * 1.1f)
            widths.forEach { wUnit ->
                val barW = (wUnit * step).coerceAtLeast(1f)
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height)
                )
                x += barW + step * 1.1f
            }
        }
        Text(
            text = "MADE IN INDONESIA",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 5.sp,
            color = Color(0xFF0F172A)
        )
    }
}
