package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BrushedMetalPlate
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StudioColors

@Composable
fun InfoScreen(
    onOpenVirtualRack: () -> Unit,
    onOpenRearPanel: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenPlayback: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand Header Card with Cobalt Metal Plate
        BrushedMetalPlate(
            textureRes = R.drawable.img_navy_rack_panel_1797355113759,
            textureAlpha = 0.72f,
            overlayBrush = Brush.verticalGradient(listOf(Color(0x900C182D), Color(0xBB08101E))),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, StudioColors.BluePrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = StudioColors.TextPrimary, fontWeight = FontWeight.Bold)) { append("SAFA ") }
                        withStyle(SpanStyle(color = StudioColors.BlueElectric, fontWeight = FontWeight.Bold)) { append("PRO MIXER") }
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 20.sp
                )
                Text(
                    text = "100% OFFLINE • TANPA JARINGAN • COBALT DSP",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = StudioColors.BlueElectric
                )
                Text(
                    text = "Konsol mixer audio portabel 100% offline tanpa koneksi internet, dilengkapi pemrosesan DSP real-time, EQ 3-band per channel, Aux Send Delay & Reverb, Virtual Rack modular, dan Panel Belakang patch bay interaktif.",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = 12.sp,
                    color = StudioColors.TextSecondary,
                    lineHeight = 17.sp
                )
            }
        }

        Text(
            text = "AKSES CEPAT MODUL",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            letterSpacing = 1.5.sp,
            color = StudioColors.TextSecondary
        )

        InfoShortcutCard(
            icon = Icons.Default.Equalizer,
            title = "Virtual Rack & EQX-31",
            subtitle = "Tambah panel EQX-31, DYN-X2 Compressor, FX-200 & SONIC-B",
            onClick = onOpenVirtualRack,
            testTag = "info_open_rack"
        )
        InfoShortcutCard(
            icon = Icons.Default.Cable,
            title = "Panel Belakang (Patch Bay)",
            subtitle = "Sambung atau lepas kabel TRS antar Playback, Mixer, dan semua panel rack",
            onClick = onOpenRearPanel,
            testTag = "info_open_rear"
        )
        InfoShortcutCard(
            icon = Icons.Default.GraphicEq,
            title = "Spectrum Analyzer Layar Penuh",
            subtitle = "Pantau FFT 32-band real-time dan meter stereo Master L/R",
            onClick = onOpenAnalyzer,
            testTag = "info_open_analyzer"
        )
        InfoShortcutCard(
            icon = Icons.Default.LibraryMusic,
            title = "Safa Dual Deck Player (CH 1 & CH 2)",
            subtitle = "Putar musik internal atau muat file lagu MP3 / WAV / FLAC dari HP",
            onClick = onOpenPlayback,
            testTag = "info_open_playback"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StudioColors.PanelSurface)
                .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PANDUAN SINGKAT PENGGUNAAN",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = StudioColors.BlueElectric
            )
            Text(
                text = "1. Pilih sumber input lewat tombol SOURCE di atas tiap channel Mixer (Music Internal, File Lagu, atau Microphone) atau kelola musik di tab PLAYBACK.\n" +
                    "2. Geser knob GAIN, HIGH, MID, LOW, AUX 1, AUX 2, PAN, dan fader CH 1 / CH 2 / MASTER. Ketuk dua kali knob atau fader untuk reset ke 0 dB / Center.\n" +
                    "3. Buka Virtual Rack untuk menambah panel gear baru — setiap panel yang ditambah otomatis memunculkan slot & jack kabel baru di Panel Belakang.\n" +
                    "4. Gunakan tombol FLIP ⇄ DEPAN di Panel Belakang untuk langsung menuju panel depan Virtual Rack.",
                fontFamily = SpaceGroteskFamily,
                fontSize = 12.sp,
                color = StudioColors.TextSecondary,
                lineHeight = 18.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun InfoShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.PanelSurface)
            .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioColors.BluePrimary.copy(alpha = 0.2f))
                .border(1.dp, StudioColors.BlueElectric.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = StudioColors.BlueElectric)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = StudioColors.TextPrimary)
            Text(text = subtitle, fontFamily = SpaceGroteskFamily, fontSize = 11.sp, color = StudioColors.TextSecondary)
        }
    }
}
