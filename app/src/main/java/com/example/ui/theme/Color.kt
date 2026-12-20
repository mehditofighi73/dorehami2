package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// --- Ghahvekhaneh (Persian Night Tea House) Palette ---
val LapisNight = Color(0xFF0A1633)
val LapisDeep = Color(0xFF071026)
val LapisSurface = Color(0xFF13254D)
val LapisSurfaceElevated = Color(0xFF1B3263)
val TileBorderGold = Color(0xFFD9A441)
val TurquoiseAccent = Color(0xFF14B8A6)
val TurquoiseLight = Color(0xFF5EEAD4)
val SaffronGold = Color(0xFFF5B041)
val SaffronWarm = Color(0xFFFFCF70)
val PomegranateRed = Color(0xFFD63447)
val PomegranateSoft = Color(0xFFFF6B7A)
val TeaIvory = Color(0xFFFFF8EC)
val MutedSilverTeal = Color(0xFFB3C7DC)
val CopperDark = Color(0xFF9C5E1F)
val CopperMid = Color(0xFFD98A36)
val CopperLight = Color(0xFFF9C876)
val EmeraldGood = Color(0xFF22C55E)

// --- Shab-e Yalda (Pomegranate & Watermelon Night) Palette ---
val YaldaNight = Color(0xFF16091C)
val YaldaDeep = Color(0xFF0E0512)
val YaldaSurface = Color(0xFF271130)
val YaldaSurfaceElevated = Color(0xFF361842)
val YaldaWatermelon = Color(0xFF22C55E)
val YaldaWatermelonLight = Color(0xFF86EFAC)
val YaldaPomegranate = Color(0xFFE63946)
val YaldaPomegranateLight = Color(0xFFFF8590)
val YaldaCandleGold = Color(0xFFFBBF24)
val YaldaCream = Color(0xFFFFF5F7)
val YaldaMuted = Color(0xFFD6B5C6)

@Immutable
data class PatooghPalette(
    val background: Color,
    val backgroundDeep: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val primaryLight: Color,
    val secondary: Color,
    val secondaryLight: Color,
    val danger: Color,
    val dangerLight: Color,
    val success: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderAccent: Color,
    val patternTint: Color,
    val steamColor: Color,
    val isYalda: Boolean,
)

val GhahvekhanehPalette = PatooghPalette(
    background = LapisNight,
    backgroundDeep = LapisDeep,
    surface = LapisSurface,
    surfaceElevated = LapisSurfaceElevated,
    primary = SaffronGold,
    primaryLight = SaffronWarm,
    secondary = TurquoiseAccent,
    secondaryLight = TurquoiseLight,
    danger = PomegranateRed,
    dangerLight = PomegranateSoft,
    success = EmeraldGood,
    textPrimary = TeaIvory,
    textSecondary = MutedSilverTeal,
    borderAccent = TileBorderGold,
    patternTint = Color(0xFF21407A),
    steamColor = Color(0xFF99F6E4),
    isYalda = false,
)

val YaldaPalette = PatooghPalette(
    background = YaldaNight,
    backgroundDeep = YaldaDeep,
    surface = YaldaSurface,
    surfaceElevated = YaldaSurfaceElevated,
    primary = YaldaCandleGold,
    primaryLight = Color(0xFFFDE68A),
    secondary = YaldaWatermelon,
    secondaryLight = YaldaWatermelonLight,
    danger = YaldaPomegranate,
    dangerLight = YaldaPomegranateLight,
    success = YaldaWatermelon,
    textPrimary = YaldaCream,
    textSecondary = YaldaMuted,
    borderAccent = YaldaPomegranate,
    patternTint = Color(0xFF4A1B52),
    steamColor = Color(0xFFFECDD3),
    isYalda = true,
)
