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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ChannelState
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.components.JeweledLed3D
import com.example.ui.components.PhillipsScrew3D
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun PlaybackDecksScreen(
    uiState: MixerUiState,
    onTogglePlay: (Int) -> Unit,
    onPauseChannel: (Int) -> Unit,
    onStopChannel: (Int) -> Unit,
    onPrevTrack: (Int) -> Unit,
    onNextTrack: (Int) -> Unit,
    onToggleShuffle: (Int) -> Unit,
    onToggleRepeat: (Int) -> Unit,
    onSeekChannel: (Int, Long) -> Unit,
    onSelectTrack: (Int, Int) -> Unit,
    onPickAudioFiles: (Int) -> Unit,
    onDeleteTrack: (Int, String) -> Unit = { _, _ -> },
    onOpenVirtualRack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var libraryChannelId by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cobalt Studio Deck Header
        BrushedMetalPlate(
            textureRes = R.drawable.img_navy_rack_panel_1797355113759,
            textureAlpha = 0.72f,
            overlayBrush = Brush.horizontalGradient(listOf(Color(0xB0091324), Color(0x90122645))),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("SAFA ") }
                            withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append("DUAL DECK PLAYER") }
                        },
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "PRO AUDIO TRANSPORT • CH 1 & CH 2",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = StudioColors.TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioColors.BluePrimary.copy(alpha = 0.22f))
                        .border(1.dp, StudioColors.BlueElectric, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("OFFLINE • 48 kHz", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = StudioColors.BlueElectric)
                }
            }
        }

        if (uiState.isImportingAudio) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = StudioColors.BlueElectric,
                trackColor = StudioColors.TrackWell
            )
        }

        uiState.channels.take(2).forEach { channel ->
            CobaltStudioDeckCard(
                channel = channel,
                deckLetter = if (channel.id == 0) "DECK A" else "DECK B",
                syncCh1Ch2 = uiState.preferences.syncCh1Ch2,
                onPlay = { if (!channel.isPlaying) onTogglePlay(channel.id) },
                onPause = { onPauseChannel(channel.id) },
                onStop = { onStopChannel(channel.id) },
                onPrev = { onPrevTrack(channel.id) },
                onNext = { onNextTrack(channel.id) },
                onShuffle = { onToggleShuffle(channel.id) },
                onRepeat = { onToggleRepeat(channel.id) },
                onSeek = { onSeekChannel(channel.id, it) },
                onOpenLibrary = { libraryChannelId = channel.id },
                onLoadFile = { onPickAudioFiles(channel.id) }
            )
        }

        // Virtual Rack Launcher Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0E1B33), Color(0xFF101828))))
                .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenVirtualRack)
                .padding(12.dp)
                .testTag("playback_virtual_rack_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(StudioColors.BlueElectric, StudioColors.BluePrimary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SettingsInputComponent,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("SAFA ") }
                        withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append("VIRTUAL RACK") }
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 15.sp
                )
                Text(
                    text = "Outboard Rack • 12 Pro Processors (${uiState.rackModules.size}/12 ACC)",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 11.sp,
                    color = StudioColors.TextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Buka Virtual Rack",
                tint = StudioColors.BlueElectric
            )
        }

        // Audio Monitoring Advice
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioColors.PanelSurface.copy(alpha = 0.7f))
                .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = Icons.Default.Speaker, contentDescription = null, tint = StudioColors.BlueElectric, modifier = Modifier.size(22.dp))
            Icon(imageVector = Icons.Default.Headphones, contentDescription = null, tint = StudioColors.BluePrimary, modifier = Modifier.size(22.dp))
            Text(
                text = "Gunakan speaker aktif atau headset kabel untuk monitoring kualitas studio terbaik.",
                fontFamily = SpaceGroteskFamily,
                fontSize = 11.sp,
                color = StudioColors.TextSecondary
            )
        }
    }

    libraryChannelId?.let { chId ->
        val ch = uiState.channels.getOrNull(chId)
        if (ch != null) {
            AlertDialog(
                onDismissRequest = { libraryChannelId = null },
                containerColor = StudioColors.PanelSurface,
                title = {
                    Text(
                        text = "LIBRARY • ${ch.name}",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        color = StudioColors.BlueElectric
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ch.queue.forEachIndexed { idx, item ->
                            val selected = idx == ch.currentTrackIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) StudioColors.BluePrimary.copy(alpha = 0.2f) else StudioColors.TrackWell)
                                    .border(
                                        1.dp,
                                        if (selected) StudioColors.BlueElectric else StudioColors.PanelBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectTrack(chId, idx)
                                        libraryChannelId = null
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AudioFile,
                                    contentDescription = null,
                                    tint = if (selected) StudioColors.BlueElectric else StudioColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        color = StudioColors.TextSecondary
                                    )
                                }
                                if (item.sourceType == com.example.audio.ChannelSourceType.AUDIO_FILE) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Hapus Lagu",
                                        tint = StudioColors.CrimsonClip,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(18.dp)
                                            .clickable { onDeleteTrack(chId, item.id) }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        libraryChannelId = null
                        onPickAudioFiles(chId)
                    }) {
                        Text("+ LOAD FILE HP", color = StudioColors.BlueElectric)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { libraryChannelId = null }) {
                        Text("TUTUP", color = StudioColors.TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun CobaltStudioDeckCard(
    channel: ChannelState,
    deckLetter: String,
    syncCh1Ch2: Boolean,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenLibrary: () -> Unit,
    onLoadFile: () -> Unit
) {
    val activeTrack = channel.queue.getOrNull(channel.currentTrackIndex)
    val duration = channel.durationMs.coerceAtLeast(1000L)
    val pos = channel.positionMs.coerceIn(0L, duration)
    val progress = pos.toFloat() / duration.toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF111A2C), Color(0xFF0A101D))))
            .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: Screws + LED + DECK A • CH X + Status Pill + Library/Load
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhillipsScrew3D(size = 11.dp)
                JeweledLed3D(
                    color = if (channel.isPlaying) StudioColors.EmeraldSignal else StudioColors.BlueElectric,
                    lit = true,
                    size = 9.dp
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("$deckLetter ") }
                        withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append("• ${channel.name}") }
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 14.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                DeckOutlineChip(
                    text = "LIBRARY",
                    icon = Icons.Default.LibraryMusic,
                    onClick = onOpenLibrary,
                    testTag = "deck_${channel.id}_library"
                )
                DeckOutlineChip(
                    text = "LOAD",
                    icon = Icons.Default.FolderOpen,
                    onClick = onLoadFile,
                    testTag = "deck_${channel.id}_load"
                )
            }
        }

        // Recessed Cobalt OLED Track Screen + Waveform Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioColors.TrackWell)
                .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(StudioColors.BlueElectric, StudioColors.BluePrimary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTrack?.title ?: channel.sourceType.displayName,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = StudioColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeTrack?.subtitle ?: "Internal Audio • 48.0 kHz",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = StudioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (channel.isPlaying) Color(0xFF0E291A) else Color(0xFF132038))
                        .border(
                            1.dp,
                            if (channel.isPlaying) StudioColors.EmeraldSignal else StudioColors.PanelBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (channel.isPlaying) "ON AIR" else "READY",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = if (channel.isPlaying) StudioColors.EmeraldSignal else StudioColors.BlueElectric
                    )
                }
            }

            // Visual Waveform Strip + Scrub Slider
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val barCount = 36
                val gap = 2.dp.toPx()
                val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                for (i in 0 until barCount) {
                    val frac = i / barCount.toFloat()
                    val amp = 0.25f + 0.72f * abs(sin((i + channel.id * 5) * 0.65)).toFloat()
                    val bh = size.height * amp
                    val color = if (frac <= progress) StudioColors.BlueElectric else Color(0xFF1E2D47)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatTimeMs(pos),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = StudioColors.BlueElectric
                )
                Slider(
                    value = progress,
                    onValueChange = { onSeek((it * duration).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = StudioColors.BlueElectric,
                        activeTrackColor = StudioColors.BluePrimary,
                        inactiveTrackColor = Color(0xFF1B2942)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                )
                Text(
                    text = formatTimeMs(duration),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = StudioColors.TextSecondary
                )
            }
        }

        // Studio Transport Bar (Original 2-tier layout)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Primary PLAY button
            Row(
                modifier = Modifier
                    .weight(1.35f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (channel.isPlaying) Brush.horizontalGradient(listOf(Color(0xFF16A34A), Color(0xFF22C55E)))
                        else Brush.horizontalGradient(listOf(StudioColors.BluePrimary, StudioColors.BlueElectric))
                    )
                    .clickable(onClick = onPlay)
                    .testTag("deck_${channel.id}_play"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "PLAY", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("PLAY", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White)
            }

            TransportPill(
                label = "PAUSE",
                icon = Icons.Default.Pause,
                accent = StudioColors.BlueElectric,
                highlighted = !channel.isPlaying && channel.positionMs > 0L,
                onClick = onPause,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_pause"
            )
            TransportPill(
                label = "STOP",
                icon = Icons.Default.Stop,
                accent = StudioColors.CrimsonClip,
                highlighted = false,
                onClick = onStop,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_stop"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TransportPill(
                label = "PREV",
                icon = Icons.Default.SkipPrevious,
                accent = StudioColors.TextPrimary,
                highlighted = false,
                onClick = onPrev,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_prev"
            )
            TransportPill(
                label = "NEXT",
                icon = Icons.Default.SkipNext,
                accent = StudioColors.TextPrimary,
                highlighted = false,
                onClick = onNext,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_next"
            )
            TransportPill(
                label = "ACAK",
                icon = Icons.Default.Shuffle,
                accent = StudioColors.VioletFx,
                highlighted = channel.shuffleEnabled,
                onClick = onShuffle,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_shuffle"
            )
            TransportPill(
                label = "ULANG",
                icon = Icons.Default.Repeat,
                accent = StudioColors.BlueElectric,
                highlighted = channel.repeatEnabled,
                onClick = onRepeat,
                modifier = Modifier.weight(1f),
                testTag = "deck_${channel.id}_repeat"
            )
        }

        if (syncCh1Ch2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E1B33))
                    .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = StudioColors.BlueElectric,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "SINKRON AKTIF: lagu DECK A diputar serentak di CH 1 + CH 2.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 10.sp,
                    color = StudioColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DeckOutlineChip(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0E1B33))
            .border(1.dp, StudioColors.BluePrimary, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = StudioColors.BlueElectric, modifier = Modifier.size(12.dp))
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = StudioColors.BlueElectric
        )
    }
}

@Composable
private fun TransportPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val bg = if (highlighted) accent.copy(alpha = 0.24f) else StudioColors.TrackWell
    val borderCol = if (highlighted) accent else StudioColors.PanelBorder
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            color = if (highlighted) StudioColors.TextPrimary else StudioColors.TextSecondary
        )
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%02d:%02d".format(totalSec / 60L, totalSec % 60L)
}
