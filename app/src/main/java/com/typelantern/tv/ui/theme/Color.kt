package com.typelantern.tv.ui.theme

import androidx.compose.ui.graphics.Color

// TypeLantern palette: warm lantern light on a calm night sky.
val Background = Color(0xFF0C0F2E)   // night indigo
val Surface1 = Color(0xFF1A1D47)
val Surface2 = Color(0xFF2A2D60)
val OnBackground = Color(0xFFFFF6E6) // warm white, like paper in lantern light
val OnSurfaceMuted = Color(0xFFC3BFE0)

/** The lantern's glow: primary colour, focus borders, the logo. */
val Amber = Color(0xFFFFB13B)
val Glow = Color(0xFFFFE3A0)

val Violet = Color(0xFF8C6CFF)
val Mint = Color(0xFF3EE0A8)
val Sunshine = Color(0xFFFFD166)
val Coral = Color(0xFFFF7A6B)
val Sky = Color(0xFF5BC0FF)
val Pink = Color(0xFFFF82C6)

/** Profile avatar colours; ProfileEntity.colorIndex indexes this (size must match ProfileRepository.PALETTE_SIZE). */
val ProfilePalette = listOf(Amber, Mint, Sky, Coral, Violet, Pink)

/** Finger-zone palette for the on-screen keyboard, the hands and the keycaps. */
object FingerColors {
    val LeftPinky = Pink
    val LeftRing = Coral
    val LeftMiddle = Sunshine
    val LeftIndex = Mint
    val RightIndex = Sky
    val RightMiddle = Violet
    val RightRing = Color(0xFFB98BFF)
    val RightPinky = Color(0xFFFF9F5C)
    val Thumbs = Color(0xFF9A98C4)
}
