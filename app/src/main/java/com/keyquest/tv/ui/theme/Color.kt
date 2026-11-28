package com.keyquest.tv.ui.theme

import androidx.compose.ui.graphics.Color

val Background = Color(0xFF0F1220)
val Surface1 = Color(0xFF1A1F36)
val Surface2 = Color(0xFF262C4D)
val OnBackground = Color(0xFFF2F4FF)
val OnSurfaceMuted = Color(0xFFB4B9D6)

val Violet = Color(0xFF7C5CFF)
val Mint = Color(0xFF2EE6A6)
val Sunshine = Color(0xFFFFC857)
val Coral = Color(0xFFFF6B6B)
val Sky = Color(0xFF4DB8FF)
val Pink = Color(0xFFFF7ACC)

/** Profile avatar colours; ProfileEntity.colorIndex indexes this (size must match ProfileRepository.PALETTE_SIZE). */
val ProfilePalette = listOf(Violet, Mint, Sunshine, Coral, Sky, Pink)

/** Finger-zone palette, reserved for the Phase 2 on-screen keyboard. */
object FingerColors {
    val LeftPinky = Pink
    val LeftRing = Coral
    val LeftMiddle = Sunshine
    val LeftIndex = Mint
    val RightIndex = Sky
    val RightMiddle = Violet
    val RightRing = Color(0xFFB57CFF)
    val RightPinky = Color(0xFFFF9F5C)
    val Thumbs = Color(0xFF8A90B5)
}
