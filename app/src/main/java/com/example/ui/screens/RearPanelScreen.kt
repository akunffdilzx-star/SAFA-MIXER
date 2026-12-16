package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.RackGearType
import com.example.audio.RackModuleItem
import com.example.routing.PatchBayState
import com.example.routing.PatchPort
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.components.IecAcInlet3D
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.PhillipsScrew3D
import com.example.ui.components.RedPowerRocker3D
import com.example.ui.components.SerialBarcodeGraphic
import com.example.ui.components.TrsJack3D
import com.example.ui.components.XlrComboJack3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.abs

@Composable
fun RearPanelScreen(
    uiState: MixerUiState,
    onBack: () -> Unit,
    onFlipFront: () -> Unit,
    onOpenVirtualRack: () -> Unit,
    onTapPort: (String) -> Unit,
    onToggleShowCables: () -> Unit,
    onUnplugAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val patchBay = uiState.patchBay
    var zoom by remember { mutableIntStateOf(1) }
    val portPositions = remember { mutableStateMapOf<String, Offset>() }
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rackHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val railHeightDp = with(density) {
        if (rackHeightPx > 0) rackHeightPx.toDp() else 690.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Bar: ← KEMBALI | PANEL BELAKANG | FLIP ⇄ DEPAN
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioColors.PanelSurface)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("rear_back_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = StudioColors.BlueElectric,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("KEMBALI", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = StudioColors.TextPrimary)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("PANEL ") }
                        withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append("BELAKANG") }
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 15.sp
                )
                Text(
                    text = patchBay.statusMessage,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 9.sp,
                    color = StudioColors.TextSecondary,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E1B33))
                    .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(8.dp))
                    .clickable(onClick = onFlipFront)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("rear_flip_front")
            ) {
                Text("FLIP ⇄ DEPAN", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = StudioColors.BlueElectric)
            }
        }

        // Control Bar: KABEL | LEPAS SEMUA (N) | ZOOM 1x 2x
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (patchBay.showCables) StudioColors.BluePrimary else StudioColors.PanelSurface)
                    .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleShowCables)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("rear_toggle_cables")
            ) {
                Text(
                    text = "KABEL",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (patchBay.showCables) Color.White else StudioColors.BlueElectric
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioColors.PanelSurface)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(8.dp))
                    .clickable(onClick = onUnplugAll)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("rear_unplug_all")
            ) {
                Text(
                    text = if (patchBay.cables.isEmpty()) "PASANG STANDAR" else "LEPAS SEMUA (${patchBay.cables.size})",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StudioColors.TextPrimary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text("ZOOM", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = StudioColors.TextMuted)
            listOf(1, 2).forEach { z ->
                val active = zoom == z
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) StudioColors.BluePrimary else StudioColors.PanelSurface)
                        .border(1.dp, if (active) StudioColors.BlueElectric else StudioColors.PanelBorder, RoundedCornerShape(6.dp))
                        .clickable { zoom = z }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${z}x",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (active) Color.White else StudioColors.TextSecondary
                    )
                }
            }
        }

        // Studio Steel Rack Enclosure with Dynamic Hardware Units + Hanging Patch Cables
        val scrollHoriz = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF04070D))
                .verticalScroll(rememberScrollState())
                .then(if (zoom == 2) Modifier.horizontalScroll(scrollHoriz) else Modifier)
        ) {
            val rackWidthModifier = if (zoom == 2) Modifier.width(660.dp) else Modifier.fillMaxWidth()

            Box(
                modifier = rackWidthModifier
                    .onGloballyPositioned { coords -> containerCoords = coords }
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SteelRackRail(modifier = Modifier.width(13.dp).height(railHeightDp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .onSizeChanged { rackHeightPx = it.height }
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // SLOT 1: SAFA AUDIO SOURCE (Navy Brushed Steel Chassis)
                        NavyRearRackUnit(slotNumber = 1, title = "SAFA", accentTitle = "AUDIO SOURCE") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "AUDIO SOURCE PLAYBACK",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 6.5.sp,
                                        color = StudioColors.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        JackById("pb_ch1", patchBay, portPositions, { containerCoords }, onTapPort)
                                        JackById("pb_ch2", patchBay, portPositions, { containerCoords }, onTapPort)
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "INPUT AUDIO SISTEM",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 6.5.sp,
                                        color = StudioColors.TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        JackById("sys_l", patchBay, portPositions, { containerCoords }, onTapPort)
                                        JackById("sys_r", patchBay, portPositions, { containerCoords }, onTapPort)
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    RedPowerRocker3D(showAcText = true)
                                    IecAcInlet3D()
                                }
                            }
                        }

                        // SLOT 2: SAFA PRO MIXER (Navy Brushed Steel Chassis)
                        NavyRearRackUnit(slotNumber = 2, title = "SAFA", accentTitle = "PRO MIXER") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // CH 1 Column: 1 MIC IN (XLR Combo) + LINE IN + INSERT
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("1\nMIC IN", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, lineHeight = 8.sp, textAlign = TextAlign.Center, color = StudioColors.TextSecondary)
                                        XlrComboJack3D(size = 34.dp)
                                        JackById("mix_ch1_in", patchBay, portPositions, { containerCoords }, onTapPort)
                                        JackById("mix_ch1_ins", patchBay, portPositions, { containerCoords }, onTapPort)
                                    }

                                    // CH 2 Column: 2 MIC IN (XLR Combo) + LINE IN + INSERT
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("2\nMIC IN", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, lineHeight = 8.sp, textAlign = TextAlign.Center, color = StudioColors.TextSecondary)
                                        XlrComboJack3D(size = 34.dp)
                                        JackById("mix_ch2_in", patchBay, portPositions, { containerCoords }, onTapPort)
                                        JackById("mix_ch2_ins", patchBay, portPositions, { containerCoords }, onTapPort)
                                    }

                                    // Center AUX 1 / AUX 2 / RETURN CH1 / CH2
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        JackById("mix_aux1", patchBay, portPositions, { containerCoords }, onTapPort)
                                        JackById("mix_aux2", patchBay, portPositions, { containerCoords }, onTapPort)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            JackById("mix_ret1", patchBay, portPositions, { containerCoords }, onTapPort)
                                            JackById("mix_ret2", patchBay, portPositions, { containerCoords }, onTapPort)
                                        }
                                    }

                                    // Right MAIN OUT + Power + Barcode
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("MAIN OUT", fontFamily = JetBrainsMonoFamily, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = StudioColors.TextPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            JackById("mix_main_r", patchBay, portPositions, { containerCoords }, onTapPort)
                                            JackById("mix_main_l", patchBay, portPositions, { containerCoords }, onTapPort)
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("SAFA", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = StudioColors.BlueElectric)
                                                SerialBarcodeGraphic()
                                                Text("SAFA AUDIO DESIGN", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextMuted)
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                RedPowerRocker3D(showAcText = true)
                                                IecAcInlet3D()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // DYNAMIC SLOTS 3..N: Every installed Virtual Rack module renders real rear panel jacks
                        uiState.rackModules.forEachIndexed { idx, module ->
                            DynamicRackModuleRearUnit(
                                slotNumber = idx + 3,
                                module = module,
                                patchBay = patchBay,
                                portPositions = portPositions,
                                containerProvider = { containerCoords },
                                onTapPort = onTapPort
                            )
                        }

                        // Bottom Expansion Plate (tap to open Virtual Rack front panels)
                        if (uiState.rackModules.size < 12) {
                            BrushedMetalPlate(
                                textureRes = R.drawable.img_dark_console_metal_1797355111095,
                                textureAlpha = 0.28f,
                                overlayBrush = Brush.verticalGradient(listOf(Color(0xDD111A2B), Color(0xEA0B1220))),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(6.dp))
                                    .clickable(onClick = onOpenVirtualRack)
                                    .testTag("rear_add_panel_slot")
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                    PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.TopStart))
                                    PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.TopEnd))
                                    PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.BottomStart))
                                    PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.BottomEnd))

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .padding(start = 2.dp)
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, StudioColors.BlueElectric, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${uiState.rackModules.size + 3}", fontFamily = JetBrainsMonoFamily, fontSize = 7.5.sp, color = StudioColors.BlueElectric)
                                    }

                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Add, contentDescription = null, tint = StudioColors.BlueElectric, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "SLOT ${uiState.rackModules.size + 3} • TAMBAH PANEL",
                                                fontFamily = SpaceGroteskFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = StudioColors.BlueElectric
                                            )
                                        }
                                        Text(
                                            text = "Ketuk untuk menambah panel ACC & slot kabel baru",
                                            fontFamily = SpaceGroteskFamily,
                                            fontSize = 9.sp,
                                            color = StudioColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    SteelRackRail(modifier = Modifier.width(13.dp).height(railHeightDp))
                }

                // Realistic Glossy Hanging Cables with 3D Plug Boots
                if (patchBay.showCables) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        patchBay.cables.forEach { cable ->
                            val p1 = portPositions[cable.fromPortId] ?: return@forEach
                            val p2 = portPositions[cable.toPortId] ?: return@forEach
                            val color = StudioColors.CablePalette[cable.colorIndex % StudioColors.CablePalette.size]

                            val dx = p2.x - p1.x
                            val dy = p2.y - p1.y
                            val sag = (38.dp.toPx() + abs(dx) * 0.16f + abs(dy) * 0.07f).coerceAtMost(105.dp.toPx())
                            val ctrl = Offset((p1.x + p2.x) * 0.5f, maxOf(p1.y, p2.y) + sag)

                            val shadow = Path().apply {
                                moveTo(p1.x, p1.y + 4.dp.toPx())
                                quadraticTo(ctrl.x, ctrl.y + 7.dp.toPx(), p2.x, p2.y + 4.dp.toPx())
                            }
                            drawPath(shadow, Color.Black.copy(alpha = 0.62f), style = Stroke(7.5.dp.toPx(), cap = StrokeCap.Round))

                            val wire = Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
                            }
                            drawPath(wire, Color.Black.copy(alpha = 0.45f), style = Stroke(5.6.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(wire, color, style = Stroke(4.4.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(wire, Color.White.copy(alpha = 0.36f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))

                            listOf(p1, p2).forEach { pt ->
                                drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = 6.5.dp.toPx(), center = Offset(pt.x, pt.y + 1.dp.toPx()))
                                drawCircle(color = color, radius = 5.8.dp.toPx(), center = pt)
                                drawCircle(color = Color(0xFF0F172A), radius = 3.2.dp.toPx(), center = pt)
                                drawCircle(color = Color(0xFF94A3B8), radius = 1.6.dp.toPx(), center = pt)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicRackModuleRearUnit(
    slotNumber: Int,
    module: RackModuleItem,
    patchBay: PatchBayState,
    portPositions: MutableMap<String, Offset>,
    containerProvider: () -> LayoutCoordinates?,
    onTapPort: (String) -> Unit
) {
    when (module.type) {
        RackGearType.EQX_GRAPHIC -> {
            val prefix = if (module.id == "rack_eqx") "eqx_" else "${module.id}_"
            BlackEqxRearUnit(slotNumber = slotNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            IecAcInlet3D()
                            Text("AC ~ 50-60Hz\n15W", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, lineHeight = 7.sp, textAlign = TextAlign.Center, color = StudioColors.TextMuted)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("SIGNAL", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, color = StudioColors.TextMuted)
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF050608))
                                    .border(0.8.dp, Color(0xFF475569), RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(8.dp, 6.dp)
                                        .background(Color(0xFF64748B))
                                )
                            }
                            Text("GROUND\nLIFT", fontFamily = JetBrainsMonoFamily, fontSize = 5.sp, lineHeight = 6.sp, textAlign = TextAlign.Center, color = StudioColors.TextMuted)
                        }

                        Column(modifier = Modifier.width(88.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "CAUTION: TO REDUCE RISK OF ELECTRIC SHOCK DO NOT REMOVE COVER.",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 4.5.sp,
                                lineHeight = 5.8.sp,
                                color = StudioColors.TextMuted
                            )
                            Text(
                                text = "WARNING: THIS APPARATUS MUST BE EARTHED.",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 4.5.sp,
                                lineHeight = 5.8.sp,
                                color = StudioColors.TextSecondary
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = module.displayTitle,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                fontSize = 13.sp,
                                color = StudioColors.BlueElectric
                            )
                            Text(
                                text = "GRAPHIC EQUALISER",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 6.sp,
                                color = StudioColors.TextSecondary
                            )
                        }
                        Text("CHANNEL - A", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JackById("${prefix}a_in", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${prefix}a_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                        Text("CHANNEL - B", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JackById("${prefix}b_in", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${prefix}b_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.ZQX_DYNAMICS,
        RackGearType.BRICKWALL_LIMITER,
        RackGearType.NOISE_GATE,
        RackGearType.SAFA_ENHANCER,
        RackGearType.SUBHARMONIC_SYNTH,
        RackGearType.RTA_ANALYZER -> {
            val leftLabel = if (module.type == RackGearType.RTA_ANALYZER) "SENSE IN / THRU L" else "CHANNEL 1 / L"
            val rightLabel = if (module.type == RackGearType.RTA_ANALYZER) "SENSE IN / THRU R" else "CHANNEL 2 / R"
            val portLOut = if (module.type == RackGearType.RTA_ANALYZER) "${module.id}_thru_l" else "${module.id}_out_l"
            val portROut = if (module.type == RackGearType.RTA_ANALYZER) "${module.id}_thru_r" else "${module.id}_out_r"
            NavyRearRackUnit(slotNumber = slotNumber, title = "SAFA", accentTitle = module.displayTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        IecAcInlet3D()
                        RedPowerRocker3D(showAcText = false, isOn = !module.bypassed)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            JeweledLed3D(color = StudioColors.EmeraldSignal, lit = !module.bypassed, size = 7.dp)
                            Text(if (module.bypassed) "BYPASS" else "ACTIVE", fontFamily = JetBrainsMonoFamily, fontSize = 5.5.sp, color = StudioColors.TextSecondary)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(leftLabel, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JackById("${module.id}_in_l", patchBay, portPositions, containerProvider, onTapPort)
                            JackById(portLOut, patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(rightLabel, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 6.5.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            JackById("${module.id}_in_r", patchBay, portPositions, containerProvider, onTapPort)
                            JackById(portROut, patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.ACTIVE_CROSSOVER -> {
            BlackEqxRearUnit(slotNumber = slotNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(module.displayTitle, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = StudioColors.BlueElectric)
                        Text("3-WAY ACTIVE X-OVER", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        IecAcInlet3D()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MAIN IN", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        JackById("${module.id}_in_l", patchBay, portPositions, containerProvider, onTapPort)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("BAND OUTPUTS", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_sub_out", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_mid_out", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_high_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.DLMS_PROCESSOR -> {
            NavyRearRackUnit(slotNumber = slotNumber, title = "SAFA", accentTitle = "${module.displayTitle} MANAGEMENT") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        IecAcInlet3D()
                        RedPowerRocker3D(showAcText = false, isOn = !module.bypassed)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DSP INPUTS A/B", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_in_l", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_in_r", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MATRIX OUT 1 & 2", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_out_1", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_out_2", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.MATRIX_ZONE_MIXER -> {
            NavyRearRackUnit(slotNumber = slotNumber, title = "SAFA", accentTitle = "${module.displayTitle} ZONE MATRIX") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        IecAcInlet3D()
                        RedPowerRocker3D(showAcText = false, isOn = !module.bypassed)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("MATRIX BUS IN", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_in_l", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_in_r", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ZONE OUTPUTS", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_z1_out", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_z2_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.DIGITAL_STAGEBOX -> {
            BlackEqxRearUnit(slotNumber = slotNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(module.displayTitle, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = StudioColors.BlueElectric)
                        Text("AES50 DIGITAL SNAKE", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        IecAcInlet3D()
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("CAT5 / AES50 SEND", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_aes_a", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_aes_b", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("STAGE RETURN", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_ret_l", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_ret_r", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }

        RackGearType.ZQ_REVERB_DELAY -> {
            BlackEqxRearUnit(slotNumber = slotNumber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            JeweledLed3D(color = StudioColors.BlueElectric, lit = !module.bypassed, size = 8.dp)
                            Text(
                                text = "${module.displayTitle} DSP FX",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = StudioColors.BlueElectric
                            )
                        }
                        Text("MULTI-EFFECTS SEND/RET", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            IecAcInlet3D()
                            RedPowerRocker3D(showAcText = false, isOn = !module.bypassed)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("FX 1 DELAY/MOD", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_fx1_in", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_fx1_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("FX 2 REVERB", fontFamily = JetBrainsMonoFamily, fontSize = 6.sp, color = StudioColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JackById("${module.id}_fx2_in", patchBay, portPositions, containerProvider, onTapPort)
                            JackById("${module.id}_fx2_out", patchBay, portPositions, containerProvider, onTapPort)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SteelRackRail(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155))
            ),
            size = size
        )
        drawLine(Color.White.copy(alpha = 0.35f), Offset(size.width * 0.32f, 0f), Offset(size.width * 0.32f, size.height), 0.8.dp.toPx())

        val slotCount = (size.height / 31.dp.toPx()).toInt().coerceAtLeast(10)
        val padY = 12.dp.toPx()
        val step = (size.height - padY * 2f) / (slotCount - 1).coerceAtLeast(1)
        val slotW = 5.5.dp.toPx()
        val slotH = 9.dp.toPx()
        for (i in 0 until slotCount) {
            val cy = padY + i * step
            drawRoundRect(
                color = Color(0xFF06080C),
                topLeft = Offset((size.width - slotW) / 2f, cy - slotH / 2f),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF64748B),
                topLeft = Offset((size.width - slotW) / 2f, cy - slotH / 2f),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                style = Stroke(width = 0.7.dp.toPx())
            )
        }
    }
}

@Composable
private fun NavyRearRackUnit(
    slotNumber: Int,
    title: String,
    accentTitle: String,
    content: @Composable () -> Unit
) {
    BrushedMetalPlate(
        textureRes = R.drawable.img_navy_rack_panel_1797355113759,
        textureAlpha = 0.82f,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0x55122645), Color(0x990A1324))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color(0xFF3B82F6).copy(alpha = 0.55f), Color(0xFF1E293B))),
                RoundedCornerShape(6.dp)
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
            PhillipsScrew3D(size = 11.dp, modifier = Modifier.align(Alignment.TopStart))
            PhillipsScrew3D(size = 11.dp, modifier = Modifier.align(Alignment.TopEnd))
            PhillipsScrew3D(size = 11.dp, modifier = Modifier.align(Alignment.BottomStart))
            PhillipsScrew3D(size = 11.dp, modifier = Modifier.align(Alignment.BottomEnd))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                            .border(1.dp, StudioColors.BlueElectric, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$slotNumber", fontFamily = JetBrainsMonoFamily, fontSize = 7.5.sp, color = StudioColors.BlueElectric)
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("$title ") }
                            withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append(accentTitle) }
                        },
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 11.sp
                    )
                }
                content()
            }
        }
    }
}

@Composable
private fun BlackEqxRearUnit(
    slotNumber: Int,
    content: @Composable () -> Unit
) {
    BrushedMetalPlate(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        textureAlpha = 0.42f,
        overlayBrush = Brush.verticalGradient(listOf(Color(0xCC0D111A), Color(0xE807090E))),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(6.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
            PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.TopStart))
            PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.TopEnd))
            PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.BottomStart))
            PhillipsScrew3D(size = 10.dp, modifier = Modifier.align(Alignment.BottomEnd))

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
                    .border(1.dp, StudioColors.BlueElectric, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("$slotNumber", fontFamily = JetBrainsMonoFamily, fontSize = 7.5.sp, color = StudioColors.BlueElectric)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun JackById(
    portId: String,
    patchBay: PatchBayState,
    portPositions: MutableMap<String, Offset>,
    containerProvider: () -> LayoutCoordinates?,
    onTapPort: (String) -> Unit
) {
    val port: PatchPort = patchBay.ports.find { it.id == portId } ?: return
    val isSelected = patchBay.selectedPortId == portId
    val connectedCable = patchBay.cables.firstOrNull { it.fromPortId == portId || it.toPortId == portId }
    val ringHighlight = when {
        isSelected -> StudioColors.BlueElectric
        connectedCable != null -> StudioColors.CablePalette[connectedCable.colorIndex % StudioColors.CablePalette.size]
        else -> null
    }

    Column(
        modifier = Modifier
            .clickable { onTapPort(portId) }
            .testTag("jack_$portId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier.onGloballyPositioned { jackCoords ->
                val root = containerProvider()
                if (root != null && root.isAttached && jackCoords.isAttached) {
                    val tl = root.localPositionOf(jackCoords, Offset.Zero)
                    portPositions[portId] = Offset(tl.x + jackCoords.size.width / 2f, tl.y + jackCoords.size.height / 2f)
                }
            }
        ) {
            TrsJack3D(
                ringHighlightColor = ringHighlight,
                size = 29.dp
            )
        }
        Text(
            text = port.label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            color = if (isSelected) StudioColors.BlueElectric else StudioColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
