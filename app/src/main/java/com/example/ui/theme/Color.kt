package com.example.ui.theme

import androidx.compose.ui.graphics.Color

object StudioColors {
    // Deep Midnight Navy-Charcoal Chassis
    val ChassisDeep = Color(0xFF060A12)
    val ChassisDark = Color(0xFF0B111E)
    val PanelSurface = Color(0xFF101828)
    val PanelElevated = Color(0xFF172338)
    val PanelBorder = Color(0xFF233554)
    val TrackWell = Color(0xFF050810)

    // Safa Pro Mixer Cobalt & Electric Sky Blue Signature Palette
    val BluePrimary = Color(0xFF2F80ED)
    val BlueElectric = Color(0xFF38BDF8)
    val BlueBright = Color(0xFF60A5FA)
    val BlueDim = Color(0xFF1E3A8A)

    // Semantic aliases mapped to Blue palette for full-theme cohesion
    val GoldPrimary = BluePrimary
    val GoldHighlight = BlueElectric
    val GoldDim = BlueDim

    // Color-coded studio channel strip knob rings (Cobalt/Ice/Cyan/Indigo spectrum)
    val KnobGainGray = Color(0xFF94A3B8)
    val KnobHighBlue = Color(0xFF38BDF8)
    val KnobMidGreen = Color(0xFF2F80ED)
    val KnobLowOrange = Color(0xFF6366F1)
    val KnobAux1Cyan = Color(0xFF06B6D4)
    val KnobAux2Pink = Color(0xFF8B5CF6)
    val KnobPanSlate = Color(0xFFCBD5E1)

    val CyanSolo = Color(0xFF38BDF8)
    val EmeraldSignal = Color(0xFF22C55E)
    val AmberPeak = Color(0xFFFACC15)
    val OrangeMeter = Color(0xFF38BDF8)
    val CrimsonClip = Color(0xFFEF4444)
    val VioletFx = Color(0xFF8B5CF6)
    val BluePfl = Color(0xFF3B82F6)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    // Patch Bay Cable Colors
    val CablePalette = listOf(
        Color(0xFF38BDF8), // Electric Sky Blue (Playback -> Mixer)
        Color(0xFF22C55E), // Emerald Green (Main Out -> System Input)
        Color(0xFF3B82F6), // Cobalt Blue (Aux / FX)
        Color(0xFFA855F7), // Violet (EQX / Dynamics Insert)
        Color(0xFFF59E0B), // Amber (Sonic Exciter)
        Color(0xFFEC4899)  // Rose
    )
}
