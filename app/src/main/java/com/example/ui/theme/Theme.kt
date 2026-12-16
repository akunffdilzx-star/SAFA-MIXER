package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SafaStudioDarkScheme = darkColorScheme(
    primary = StudioColors.BluePrimary,
    onPrimary = StudioColors.TextPrimary,
    primaryContainer = StudioColors.BlueDim,
    onPrimaryContainer = StudioColors.BlueElectric,
    secondary = StudioColors.CyanSolo,
    onSecondary = StudioColors.ChassisDeep,
    tertiary = StudioColors.VioletFx,
    onTertiary = StudioColors.TextPrimary,
    background = StudioColors.ChassisDeep,
    onBackground = StudioColors.TextPrimary,
    surface = StudioColors.PanelSurface,
    onSurface = StudioColors.TextPrimary,
    surfaceVariant = StudioColors.PanelElevated,
    onSurfaceVariant = StudioColors.TextSecondary,
    outline = StudioColors.PanelBorder,
    error = StudioColors.CrimsonClip,
    onError = StudioColors.TextPrimary
)

@Composable
fun ZqAudioMixerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SafaStudioDarkScheme,
        typography = StudioTypography,
        content = content
    )
}
