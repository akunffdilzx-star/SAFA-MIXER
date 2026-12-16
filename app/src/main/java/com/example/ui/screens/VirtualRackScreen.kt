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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MasterState
import com.example.audio.RackGearType
import com.example.audio.RackModuleItem
import com.example.ui.components.JeweledLed3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState

@Composable
fun VirtualRackScreen(
    uiState: MixerUiState,
    onBack: () -> Unit,
    onOpenEqxDetail: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenRearPanel: () -> Unit,
    onToggleModuleBypass: (String) -> Unit,
    onRemoveModule: (String) -> Unit,
    onAddModule: (RackGearType) -> Unit,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddGearDialog by remember { mutableStateOf(false) }
    var catalogViewSelected by remember { mutableStateOf(false) }
    var rackHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val railHeightDp = with(density) {
        if (rackHeightPx > 0) rackHeightPx.toDp() else 420.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070A0F))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Studio Header matching reference image
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(StudioColors.PanelSurface)
                    .border(1.5.dp, StudioColors.BlueElectric, CircleShape)
                    .clickable(onClick = onBack)
                    .testTag("virtual_rack_back"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = StudioColors.BlueElectric,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AKSESORIS PENGELOLA SUARA",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = Color.White,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Safa Pro Mixer - Audio Processing Accessories",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick "12 ACC" fill button when rack is not full
            val missingTypes = RackGearType.entries.filter { gear ->
                uiState.rackModules.none { it.type == gear }
            }
            if (missingTypes.isNotEmpty() && uiState.rackModules.size < 12) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0E1B33))
                        .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(8.dp))
                        .clickable {
                            var remaining = 12 - uiState.rackModules.size
                            for (gear in missingTypes) {
                                if (remaining <= 0) break
                                onAddModule(gear)
                                remaining--
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+12 ACC",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = StudioColors.BlueElectric
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }
        }

        // Mode Switcher: Installed Rack vs Full 12-Accessory Studio Catalog
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0D121A))
                .border(1.dp, Color(0xFF232C3B), RoundedCornerShape(8.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RackViewTabButton(
                label = "RACK TERPASANG (${uiState.rackModules.size})",
                selected = !catalogViewSelected,
                onClick = { catalogViewSelected = false },
                modifier = Modifier.weight(1f)
            )
            RackViewTabButton(
                label = "KATALOG 12 AKSESORIS",
                selected = catalogViewSelected,
                onClick = { catalogViewSelected = true },
                modifier = Modifier.weight(1f)
            )
        }

        // Studio Rack Cabinet Container with Left & Right Steel Rack Rails
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF040609))
                .border(1.5.dp, Color(0xFF262D38), RoundedCornerShape(10.dp))
                .verticalScroll(rememberScrollState())
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                StudioCabinetRackRail(
                    modifier = Modifier
                        .width(10.dp)
                        .height(railHeightDp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .onSizeChanged { rackHeightPx = it.height }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!catalogViewSelected) {
                        uiState.rackModules.forEach { module ->
                            StudioRackBayCard(
                                titleLabel = module.type.catalogFullName(),
                                subtitleTag = module.displayTitle,
                                bypassed = module.bypassed,
                                type = module.type,
                                uiState = uiState,
                                isInstalled = true,
                                onToggleBypass = { onToggleModuleBypass(module.id) },
                                onOpenEqxDetail = onOpenEqxDetail,
                                onOpenAnalyzer = onOpenAnalyzer,
                                onRemove = { onRemoveModule(module.id) },
                                onInstall = null,
                                onUpdateMaster = onUpdateMaster
                            )
                        }

                        // + ADD NEW OUTBOARD GEAR Bay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFF151A22), Color(0xFF0B0E14)))
                                )
                                .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                .clickable(enabled = uiState.rackModules.size < 12) { showAddGearDialog = true }
                                .testTag("rack_add_gear_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = StudioColors.BlueElectric,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (uiState.rackModules.size < 12) "ADD NEW OUTBOARD GEAR" else "RACK PENUH (12 / 12 ACC)",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp,
                                    color = StudioColors.BlueElectric
                                )
                            }
                        }
                    } else {
                        // Full 12-Accessory Showcase matching reference image order & names
                        RackGearType.entries.forEach { gear ->
                            val installedModule = uiState.rackModules.firstOrNull { it.type == gear }
                            StudioRackBayCard(
                                titleLabel = gear.catalogFullName(),
                                subtitleTag = installedModule?.displayTitle ?: gear.title,
                                bypassed = installedModule?.bypassed ?: false,
                                type = gear,
                                uiState = uiState,
                                isInstalled = installedModule != null,
                                onToggleBypass = {
                                    if (installedModule != null) {
                                        onToggleModuleBypass(installedModule.id)
                                    }
                                },
                                onOpenEqxDetail = onOpenEqxDetail,
                                onOpenAnalyzer = onOpenAnalyzer,
                                onRemove = installedModule?.let { mod -> { onRemoveModule(mod.id) } },
                                onInstall = if (installedModule == null && uiState.rackModules.size < 12) {
                                    { onAddModule(gear) }
                                } else null,
                                onUpdateMaster = onUpdateMaster
                            )
                        }
                    }
                }

                StudioCabinetRackRail(
                    modifier = Modifier
                        .width(10.dp)
                        .height(railHeightDp)
                )
            }
        }

        // Bottom Footer: N / 12 ACC di rack + FLIP ⇄ BELAKANG
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioColors.PanelSurface)
                .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${uiState.rackModules.size} / 12 ACC di rack",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = StudioColors.TextSecondary
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0E1B33))
                    .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(6.dp))
                    .clickable(onClick = onOpenRearPanel)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("rack_showcase_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "FLIP ⇄ BELAKANG",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StudioColors.BlueElectric
                )
            }
        }
    }

    if (showAddGearDialog) {
        val rackFull = uiState.rackModules.size >= 12
        AlertDialog(
            onDismissRequest = { showAddGearDialog = false },
            containerColor = StudioColors.PanelSurface,
            title = {
                Text(
                    text = "TAMBAH OUTBOARD GEAR (12 UNIT)",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = StudioColors.BlueElectric
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .height(360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RackGearType.entries.forEach { gear ->
                        val countOfType = uiState.rackModules.count { it.type == gear }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioColors.TrackWell)
                                .border(
                                    1.dp,
                                    if (countOfType > 0) StudioColors.BluePrimary else StudioColors.PanelBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = !rackFull) {
                                    onAddModule(gear)
                                    showAddGearDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gear.catalogFullName(),
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = StudioColors.BlueElectric
                                )
                                Text(
                                    text = "${gear.title} • ${gear.subtitle}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    color = StudioColors.TextSecondary
                                )
                            }
                            Text(
                                text = if (countOfType > 0) "($countOfType) + LAGI" else "+ PASANG",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (countOfType > 0) StudioColors.BlueElectric else StudioColors.EmeraldSignal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddGearDialog = false }) {
                    Text("TUTUP", color = StudioColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RackViewTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) StudioColors.BluePrimary.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) StudioColors.BlueElectric else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = if (selected) StudioColors.BlueElectric else StudioColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioCabinetRackRail(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.background(
            Brush.horizontalGradient(listOf(Color(0xFF14181F), Color(0xFF1E242E), Color(0xFF0E1117)))
        )
    ) {
        val step = 16.dp.toPx()
        val holeW = 4.5.dp.toPx()
        val holeH = 5.5.dp.toPx()
        val x = (size.width - holeW) * 0.5f
        var y = 8.dp.toPx()
        while (y + holeH < size.height) {
            drawRoundRect(
                color = Color(0xFF040507),
                topLeft = Offset(x, y),
                size = Size(holeW, holeH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF334155).copy(alpha = 0.65f),
                topLeft = Offset(x, y + holeH),
                size = Size(holeW, 0.8.dp.toPx())
            )
            y += step
        }
    }
}

@Composable
private fun StudioRackBayCard(
    titleLabel: String,
    subtitleTag: String,
    bypassed: Boolean,
    type: RackGearType,
    uiState: MixerUiState,
    isInstalled: Boolean,
    onToggleBypass: () -> Unit,
    onOpenEqxDetail: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onRemove: (() -> Unit)?,
    onInstall: (() -> Unit)?,
    onUpdateMaster: ((MasterState) -> MasterState) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF07090D))
            .border(1.dp, Color(0xFF232B38), RoundedCornerShape(8.dp))
    ) {
        // Warm overhead cabinet LED light bar illuminating the bay interior (signature reference glow)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x38FEF3C7),
                            Color(0x16FDE68A),
                            Color(0x00000000)
                        )
                    )
                )
                .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                // Warm LED light filament hairline along top cabinet shelf
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0x33FDE68A), Color(0xCCFEF3C7), Color(0x33FDE68A))
                            )
                        )
                )

                // Bay top action strip (LED + Model Code + BYPASS / SETTING / INSTALL / REMOVE)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        JeweledLed3D(
                            color = if (isInstalled) StudioColors.EmeraldSignal else StudioColors.AmberPeak,
                            lit = if (isInstalled) !bypassed else false,
                            size = 8.dp
                        )
                        Text(
                            text = subtitleTag,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            color = if (isInstalled) Color(0xFFFDE68A) else StudioColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isInstalled) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (bypassed) StudioColors.CrimsonClip.copy(alpha = 0.28f) else Color(0xFF131923))
                                    .border(
                                        1.dp,
                                        if (bypassed) StudioColors.CrimsonClip else Color(0xFF334155),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable(onClick = onToggleBypass)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("rack_${type.name}_bypass")
                            ) {
                                Text(
                                    text = "BYPASS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    color = if (bypassed) StudioColors.CrimsonClip else StudioColors.TextPrimary
                                )
                            }
                        } else if (onInstall != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF0E291A))
                                    .border(1.dp, StudioColors.EmeraldSignal, RoundedCornerShape(5.dp))
                                    .clickable(onClick = onInstall)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "+ PASANG",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    color = StudioColors.EmeraldSignal
                                )
                            }
                        }

                        if (type == RackGearType.EQX_GRAPHIC || type == RackGearType.RTA_ANALYZER) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF0E1B33))
                                    .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(5.dp))
                                    .clickable {
                                        if (type == RackGearType.EQX_GRAPHIC) onOpenEqxDetail() else onOpenAnalyzer()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("rack_${type.name}_setting")
                            ) {
                                Text(
                                    text = if (type == RackGearType.EQX_GRAPHIC) "SETTING" else "FULL",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    color = StudioColors.BlueElectric
                                )
                            }
                        }

                        if (onRemove != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF141821))
                                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(5.dp))
                                    .clickable(onClick = onRemove),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus modul",
                                    tint = StudioColors.TextSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                // Authentic 1U / 2U Metallic Hardware Faceplate
                OutboardGearFaceplateBody(
                    type = type,
                    uiState = uiState,
                    bypassed = bypassed,
                    onOpenEqxDetail = onOpenEqxDetail,
                    onOpenAnalyzer = onOpenAnalyzer,
                    onUpdateMaster = onUpdateMaster
                )
            }
        }

        // Bottom Satin Nameplate Bar matching the centered hardware labels in reference image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF12161E), Color(0xFF0A0D12)))
                )
                .border(0.6.dp, Color(0xFF1F2733))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = titleLabel,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.4.sp,
                color = Color(0xFFF1F5F9),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
