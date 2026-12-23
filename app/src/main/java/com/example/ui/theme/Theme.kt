package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val persianTitle: String, val emoji: String) {
    GHAHVEKHANEH("قهوه‌خانه", "🧿"),
    YALDA("شب یلدا", "🍉"),
    NOWRUZ("نوروز", "🌱"),
    SADEH("جشن سده", "🔥"),
    BLACKOUT("شب خاموشی", "🕯️"),
}

val LocalPatooghPalette = staticCompositionLocalOf { GhahvekhanehPalette }

private val PatooghShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun PatooghTheme(
    mode: AppThemeMode = AppThemeMode.GHAHVEKHANEH,
    content: @Composable () -> Unit,
) {
    val palette = when (mode) {
        AppThemeMode.GHAHVEKHANEH -> GhahvekhanehPalette
        AppThemeMode.YALDA -> YaldaPalette
        AppThemeMode.NOWRUZ -> NowruzPalette
        AppThemeMode.SADEH -> SadehPalette
        AppThemeMode.BLACKOUT -> BlackoutPalette
    }

    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = palette.backgroundDeep,
        secondary = palette.secondary,
        onSecondary = palette.backgroundDeep,
        tertiary = palette.danger,
        onTertiary = palette.textPrimary,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        error = palette.danger,
        onError = palette.textPrimary,
        outline = palette.borderAccent,
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalPatooghPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = PatooghShapes,
            content = content,
        )
    }
}

object PatooghColors {
    val current: PatooghPalette
        @Composable get() = LocalPatooghPalette.current
}
