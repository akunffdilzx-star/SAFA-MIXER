package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ChannelState
import com.example.audio.InputSourceOption
import com.example.audio.OutputMasterOption
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.components.ClipLedDot
import com.example.ui.components.GroovedCapStyle
import com.example.ui.components.HardwareSmallButton
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.LedMeterBar
import com.example.ui.components.SpectrumAnalyzerCanvas
import com.example.ui.components.ZqGroovedFader
import com.example.ui.components.ZqMasterStereoMeter
import com.example.ui.components.ZqRotaryKnob
import com.example.ui.components.formatDb
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.roundToInt

@Composable
fun MixerConsoleScreen(
    uiState: MixerUiState,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenRack: () -> Unit = {},
    onClearClips: () -> Unit,
    onGainChange: (Int, Float) -> Unit,
    onHighChange: (Int, Float) -> Unit,
    onMidChange: (Int, Float) -> Unit,
    onLowChange: (Int, Float) -> Unit,
    onAux1Change: (Int, Float) -> Unit,
    onAux2Change: (Int, Float) -> Unit,
    onPanChange: (Int, Float) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onFaderChange: (Int, Float) -> Unit,
    onMasterFaderChange: (Float) -> Unit,
    onSelectInputSource: (Int, InputSourceOption) -> Unit,
    onPickFileForChannel: (Int) -> Unit,
    onRequestMicForChannel: (Int) -> Unit,
    onSelectOutputMaster: (OutputMasterOption) -> Unit,
    onOutputLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var ioSheetChannel by remember { mutableStateOf<Int?>(null) }
    var showOutputDialog by remember { mutableStateOf(false) }

    val handleInputPick: (Int, InputSourceOption) -> Unit = { chId, opt ->
        when (opt) {
            InputSourceOption.FILE_LAGU -> {
                val ch = uiState.channels.getOrNull(chId)
                val hasLoadedFile = ch?.queue?.any { it.sourceType == com.example.audio.ChannelSourceType.AUDIO_FILE } == true
                if (hasLoadedFile) {
                    onSelectInputSource(chId, opt)
                } else {
                    onPickFileForChannel(chId)
                }
            }
            InputSourceOption.MICROPHONE -> {
                if (!uiState.hasMicPermission) onRequestMicForChannel(chId)
                else onSelectInputSource(chId, opt)
            }
            else -> onSelectInputSource(chId, opt)
        }
    }

    BrushedMetalPlate(
        textureRes = R.drawable.img_dark_console_metal_1797355111095,
        textureAlpha = 0.32f,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0xE0060B15), Color(0xD80A1120), Color(0xEB050810))
        ),
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Top Cobalt Console Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("mixer_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Buka Menu",
                            tint = StudioColors.BlueElectric,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            JeweledLed3D(
                                color = StudioColors.BlueElectric,
                                lit = uiState.isEngineRunning,
                                size = 7.dp
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) {
                                        append("SAFA ")
                                    }
                                    withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) {
                                        append("PRO MIXER")
                                    }
                                },
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 15.sp,
                                letterSpacing = 0.6.sp
                            )
                        }
                        Text(
                            text = "${uiState.hwMetrics.sampleRateHz / 1000}kHz • ${"%.0f".format(uiState.hwMetrics.estimatedLatencyMs)}ms • ${uiState.rackModules.size} RACK",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 7.5.sp,
                            color = StudioColors.TextSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HeaderQuickPill(
                        icon = Icons.Default.Equalizer,
                        label = "RACK",
                        onClick = onOpenRack,
                        tag = "mixer_quick_rack"
                    )
                    HeaderQuickPill(
                        icon = Icons.Default.GraphicEq,
                        label = "RTA",
                        onClick = onOpenAnalyzer,
                        tag = "side_spectrum_card"
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("mixer_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Horizontal Live Telemetry & Output Bar (Replaces old cramped vertical sidebar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFF0C1322), Color(0xFF101B30)))
                    )
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .clickable(onClick = onOpenAnalyzer)
                ) {
                    SpectrumAnalyzerCanvas(
                        bands = uiState.spectrumBands,
                        mode = uiState.preferences.analyzerMode,
                        showFrequencyLabels = true,
                        compactLabels = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showOutputDialog = true }
                            .testTag("mixer_output_selector"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when (uiState.master.selectedOutput) {
                                    OutputMasterOption.SPEAKER_INTERNAL -> Icons.Default.Speaker
                                    OutputMasterOption.HEADPHONE_JACK -> Icons.Default.Headphones
                                    OutputMasterOption.USB_AUDIO -> Icons.Default.Usb
                                },
                                contentDescription = null,
                                tint = StudioColors.BlueElectric,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = uiState.master.selectedOutput.label,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                color = StudioColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${uiState.master.outputLevelPercent}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = StudioColors.BlueElectric
                        )
                    }

                    Slider(
                        value = uiState.master.outputLevelPercent / 100f,
                        onValueChange = { onOutputLevelChange((it * 100f).roundToInt()) },
                        colors = SliderDefaults.colors(
                            thumbColor = StudioColors.BlueElectric,
                            activeTrackColor = StudioColors.BluePrimary,
                            inactiveTrackColor = StudioColors.TrackWell
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                    )
                }
            }

            // Spacious 3-Column Pro Console: CH 1 | CH 2 | MASTER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                uiState.channels.take(2).forEach { ch ->
                    SafaChannelStrip(
                        channel = ch,
                        peakHoldEnabled = uiState.preferences.peakHoldEnabled,
                        onOpenSourcePicker = { ioSheetChannel = ch.id },
                        onClearClips = onClearClips,
                        onGainChange = { onGainChange(ch.id, it) },
                        onHighChange = { onHighChange(ch.id, it) },
                        onMidChange = { onMidChange(ch.id, it) },
                        onLowChange = { onLowChange(ch.id, it) },
                        onAux1Change = { onAux1Change(ch.id, it) },
                        onAux2Change = { onAux2Change(ch.id, it) },
                        onPanChange = { onPanChange(ch.id, it) },
                        onToggleMute = { onToggleMute(ch.id) },
                        onToggleSolo = { onToggleSolo(ch.id) },
                        onFaderChange = { onFaderChange(ch.id, it) },
                        modifier = Modifier
                            .weight(0.355f)
                            .fillMaxHeight()
                    )
                }

                SafaMasterStrip(
                    uiState = uiState,
                    onMasterFaderChange = onMasterFaderChange,
                    onOpenOutputDialog = { showOutputDialog = true },
                    onClearClips = onClearClips,
                    modifier = Modifier
                        .weight(0.29f)
                        .fillMaxHeight()
                )
            }
        }
    }

    // Channel Input Source Matrix Dialog
    ioSheetChannel?.let { chId ->
        val ch = uiState.channels.getOrNull(chId)
        if (ch != null) {
            AlertDialog(
                onDismissRequest = { ioSheetChannel = null },
                containerColor = StudioColors.PanelSurface,
                title = {
                    Text(
                        text = "INPUT SOURCE • ${ch.name}",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        color = StudioColors.BlueElectric
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InputSourceOption.entries.forEach { opt ->
                            val active = ch.selectedInputSource == opt
                            val icon = when (opt) {
                                InputSourceOption.MUSIC_INTERNAL -> Icons.Default.MusicNote
                                InputSourceOption.FILE_LAGU -> Icons.Default.AudioFile
                                InputSourceOption.MICROPHONE -> Icons.Default.Mic
                                InputSourceOption.EXT_IN -> Icons.Default.SettingsInputComponent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) StudioColors.BluePrimary.copy(alpha = 0.22f) else StudioColors.TrackWell)
                                    .border(
                                        1.dp,
                                        if (active) StudioColors.BlueElectric else StudioColors.PanelBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        handleInputPick(chId, opt)
                                        ioSheetChannel = null
                                    }
                                    .padding(11.dp)
                                    .testTag("src_ch${chId}_${opt.name}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) StudioColors.BlueElectric else StudioColors.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = opt.label,
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = StudioColors.TextPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (active) StudioColors.BlueElectric else Color.Transparent)
                                        .border(1.5.dp, if (active) StudioColors.BlueBright else StudioColors.TextMuted, CircleShape)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        ioSheetChannel = null
                        onPickFileForChannel(chId)
                    }) {
                        Text("+ LOAD FILE LOKAL", color = StudioColors.BlueElectric)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { ioSheetChannel = null }) {
                        Text("TUTUP", color = StudioColors.TextSecondary)
                    }
                }
            )
        }
    }

    // Master Output Routing Dialog
    if (showOutputDialog) {
        AlertDialog(
            onDismissRequest = { showOutputDialog = false },
            containerColor = StudioColors.PanelSurface,
            title = {
                Text(
                    text = "OUTPUT MASTER ROUTING",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    color = StudioColors.BlueElectric
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutputMasterOption.entries.forEach { outOpt ->
                        val active = uiState.master.selectedOutput == outOpt
                        val icon = when (outOpt) {
                            OutputMasterOption.SPEAKER_INTERNAL -> Icons.Default.Speaker
                            OutputMasterOption.HEADPHONE_JACK -> Icons.Default.Headphones
                            OutputMasterOption.USB_AUDIO -> Icons.Default.Usb
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) StudioColors.BluePrimary.copy(alpha = 0.22f) else StudioColors.TrackWell)
                                .border(
                                    1.dp,
                                    if (active) StudioColors.BlueElectric else StudioColors.PanelBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    onSelectOutputMaster(outOpt)
                                    showOutputDialog = false
                                }
                                .padding(11.dp)
                                .testTag("out_opt_${outOpt.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) StudioColors.BlueElectric else StudioColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = outOpt.label,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = StudioColors.TextPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (active) StudioColors.BlueElectric else Color.Transparent)
                                    .border(1.5.dp, if (active) StudioColors.BlueBright else StudioColors.TextMuted, CircleShape)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOutputDialog = false }) {
                    Text("TUTUP", color = StudioColors.BlueElectric)
                }
            }
        )
    }
}

@Composable
private fun HeaderQuickPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF12213A))
            .border(1.dp, StudioColors.BluePrimary, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = StudioColors.BlueElectric, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            color = StudioColors.TextPrimary
        )
    }
}

@Composable
private fun SafaChannelStrip(
    channel: ChannelState,
    peakHoldEnabled: Boolean,
    onOpenSourcePicker: () -> Unit,
    onClearClips: () -> Unit,
    onGainChange: (Float) -> Unit,
    onHighChange: (Float) -> Unit,
    onMidChange: (Float) -> Unit,
    onLowChange: (Float) -> Unit,
    onAux1Change: (Float) -> Unit,
    onAux2Change: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onFaderChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BrushedMetalPlate(
        textureRes = R.drawable.img_navy_rack_panel_1797355113759,
        textureAlpha = 0.45f,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0xD80E1626), Color(0xE00A101C), Color(0xED060A12))
        ),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(Color(0xFF334E7B), Color(0xFF18243A))),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Strip Top Badge + Clip LED + 1-Tap Source Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(StudioColors.BluePrimary.copy(alpha = 0.25f))
                        .border(1.dp, StudioColors.BluePrimary, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = channel.name,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = StudioColors.BlueElectric
                    )
                }
                ClipLedDot(lit = channel.clipped, onClick = onClearClips)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(StudioColors.TrackWell)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onOpenSourcePicker)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("ch${channel.id}_source_pill"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = channel.selectedInputSource.label,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    color = StudioColors.BlueElectric,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Pilih sumber",
                    tint = StudioColors.TextSecondary,
                    modifier = Modifier.size(10.dp)
                )
            }

            // 2-Column Spacious Rotary Knob Matrix (larger knobs + generous fader room)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ZqRotaryKnob(
                    label = "GAIN", minLabel = "-60", maxLabel = "+20",
                    valueText = formatDb(channel.gainDb, showUnit = false),
                    normalized = (channel.gainDb + 60f) / 80f,
                    defaultNormalized = 60f / 80f,
                    onNormalizedChange = { onGainChange(it * 80f - 60f) },
                    ringColor = StudioColors.KnobGainGray,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_gain"
                )
                val panStr = when {
                    channel.pan < -0.05f -> "L${(-channel.pan * 100).roundToInt()}"
                    channel.pan > 0.05f -> "R${(channel.pan * 100).roundToInt()}"
                    else -> "C"
                }
                ZqRotaryKnob(
                    label = "PAN", minLabel = "L", maxLabel = "R",
                    valueText = panStr,
                    normalized = (channel.pan + 1f) / 2f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { onPanChange(it * 2f - 1f) },
                    ringColor = StudioColors.KnobPanSlate,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_pan"
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ZqRotaryKnob(
                    label = "HIGH", minLabel = "-15", maxLabel = "+15",
                    valueText = formatDb(channel.eqHighDb, showUnit = false),
                    normalized = (channel.eqHighDb + 15f) / 30f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { onHighChange(it * 30f - 15f) },
                    ringColor = StudioColors.KnobHighBlue,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_high"
                )
                ZqRotaryKnob(
                    label = "MID", minLabel = "-15", maxLabel = "+15",
                    valueText = formatDb(channel.eqMidDb, showUnit = false),
                    normalized = (channel.eqMidDb + 15f) / 30f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { onMidChange(it * 30f - 15f) },
                    ringColor = StudioColors.KnobMidGreen,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_mid"
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ZqRotaryKnob(
                    label = "LOW", minLabel = "-15", maxLabel = "+15",
                    valueText = formatDb(channel.eqLowDb, showUnit = false),
                    normalized = (channel.eqLowDb + 15f) / 30f,
                    defaultNormalized = 0.5f,
                    onNormalizedChange = { onLowChange(it * 30f - 15f) },
                    ringColor = StudioColors.KnobLowOrange,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_low"
                )
                ZqRotaryKnob(
                    label = "AUX 1", minLabel = "-60", maxLabel = "+10",
                    valueText = formatDb(channel.aux1Db, showUnit = false),
                    normalized = (channel.aux1Db + 60f) / 70f,
                    defaultNormalized = 32f / 70f,
                    onNormalizedChange = { onAux1Change(it * 70f - 60f) },
                    ringColor = StudioColors.KnobAux1Cyan,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_aux1"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZqRotaryKnob(
                    label = "AUX 2", minLabel = "-60", maxLabel = "+10",
                    valueText = formatDb(channel.aux2Db, showUnit = false),
                    normalized = (channel.aux2Db + 60f) / 70f,
                    defaultNormalized = 46f / 70f,
                    onNormalizedChange = { onAux2Change(it * 70f - 60f) },
                    ringColor = StudioColors.KnobAux2Pink,
                    knobSize = 30.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "ch${channel.id}_aux2"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HardwareSmallButton(
                        text = "MUTE",
                        active = channel.muted,
                        activeColor = StudioColors.CrimsonClip,
                        onClick = onToggleMute,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ch${channel.id}_mute"
                    )
                    HardwareSmallButton(
                        text = "SOLO",
                        active = channel.soloed,
                        activeColor = StudioColors.BlueElectric,
                        onClick = onToggleSolo,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ch${channel.id}_solo"
                    )
                }
            }

            // Tall Fader + Per-Channel Stereo Signal LED Meter Bay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x8804070E))
                    .border(1.dp, Color(0xFF1B2942), RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LedMeterBar(
                    levelL = channel.peakLevelL,
                    levelR = channel.peakLevelR,
                    peakHoldEnabled = peakHoldEnabled,
                    segments = 18,
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                )
                ZqGroovedFader(
                    valueDb = channel.faderDb,
                    onValueChange = onFaderChange,
                    capStyle = GroovedCapStyle.SILVER_BLUE_LINE,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    testTag = "ch${channel.id}_fader"
                )
            }

            Text(
                text = formatDb(channel.faderDb),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                color = StudioColors.BlueElectric
            )
        }
    }
}

@Composable
private fun SafaMasterStrip(
    uiState: MixerUiState,
    onMasterFaderChange: (Float) -> Unit,
    onOpenOutputDialog: () -> Unit,
    onClearClips: () -> Unit,
    modifier: Modifier = Modifier
) {
    BrushedMetalPlate(
        textureRes = R.drawable.img_navy_rack_panel_1797355113759,
        textureAlpha = 0.52f,
        overlayBrush = Brush.verticalGradient(
            listOf(Color(0xD8111C31), Color(0xE00B1322), Color(0xED060A12))
        ),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(StudioColors.BluePrimary, Color(0xFF1B2A44))),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MASTER",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = StudioColors.BlueElectric
                )
                ClipLedDot(
                    lit = uiState.master.clippedL || uiState.master.clippedR,
                    onClick = onClearClips
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(StudioColors.TrackWell)
                    .border(1.dp, StudioColors.BlueDim, RoundedCornerShape(5.dp))
                    .clickable(onClick = onOpenOutputDialog)
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (uiState.master.selectedOutput) {
                        OutputMasterOption.SPEAKER_INTERNAL -> "SPK OUT"
                        OutputMasterOption.HEADPHONE_JACK -> "3.5mm HP"
                        OutputMasterOption.USB_AUDIO -> "USB DAC"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = "GR -${"%.1f".format(uiState.master.gainReductionDb)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 6.5.sp,
                    color = StudioColors.BlueElectric
                )
            }

            ZqMasterStereoMeter(
                levelL = uiState.master.peakLevelL,
                levelR = uiState.master.peakLevelR,
                clippedL = uiState.master.clippedL,
                clippedR = uiState.master.clippedR,
                peakHoldEnabled = uiState.preferences.peakHoldEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x8804070E))
                    .border(1.dp, Color(0xFF1B2942), RoundedCornerShape(8.dp))
                    .padding(horizontal = 3.dp, vertical = 4.dp)
            ) {
                ZqGroovedFader(
                    valueDb = uiState.master.faderDb,
                    onValueChange = onMasterFaderChange,
                    capStyle = GroovedCapStyle.BLUE_WHITE_LINE,
                    modifier = Modifier.fillMaxSize(),
                    testTag = "master_fader"
                )
            }

            Text(
                text = formatDb(uiState.master.faderDb),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                color = StudioColors.BlueElectric
            )
        }
    }
}
