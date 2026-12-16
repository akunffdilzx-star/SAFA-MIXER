package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AnalyzerMode
import com.example.ui.components.HardwareSmallButton
import com.example.ui.components.LedMeterBar
import com.example.ui.components.SpectrumAnalyzerCanvas
import com.example.ui.components.formatDb
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StudioColors
import com.example.viewmodel.MixerUiState

@Composable
fun AnalyzerFullscreenScreen(
    uiState: MixerUiState,
    onSelectMode: (AnalyzerMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.ChassisDeep)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioColors.PanelSurface)
                .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("analyzer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Mixer",
                        tint = StudioColors.GoldPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RTA SPECTRUM ANALYZER",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioColors.GoldHighlight,
                        maxLines = 1
                    )
                    Text(
                        text = "1024-PT FFT • 32 LOG BANDS • MASTER BUS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        color = StudioColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnalyzerMode.entries.forEach { mode ->
                    HardwareSmallButton(
                        text = mode.name,
                        active = uiState.preferences.analyzerMode == mode,
                        activeColor = StudioColors.CyanSolo,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier.weight(1f),
                        testTag = "analyzer_mode_${mode.name}"
                    )
                }
            }
        }

        // Main Analyzer Display + Master L/R Side Meter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.TrackWell)
                    .border(1.5.dp, StudioColors.PanelBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                SpectrumAnalyzerCanvas(
                    bands = uiState.spectrumBands,
                    mode = uiState.preferences.analyzerMode,
                    showFrequencyLabels = true,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .width(62.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.PanelSurface)
                    .border(1.dp, StudioColors.PanelBorder, RoundedCornerShape(14.dp))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "L / R",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = StudioColors.GoldPrimary
                )
                LedMeterBar(
                    levelL = uiState.master.peakLevelL,
                    levelR = uiState.master.peakLevelR,
                    peakHoldEnabled = uiState.preferences.peakHoldEnabled,
                    segments = 24,
                    modifier = Modifier
                        .width(24.dp)
                        .weight(1f)
                )
                Text(
                    text = "${formatDb(uiState.master.faderDb)}dB",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.sp,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = "GR -${"%.1f".format(uiState.master.gainReductionDb)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 8.sp,
                    color = StudioColors.AmberPeak
                )
            }
        }
    }
}
