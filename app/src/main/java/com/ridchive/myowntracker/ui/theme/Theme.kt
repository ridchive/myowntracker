package com.ridchive.myowntracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class TrackerExtendedColors(
    val paceGreen: Color,
    val paceGreenContainer: Color,
    val paceAmber: Color,
    val paceAmberContainer: Color,
    val paceRed: Color,
    val paceRedContainer: Color,
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val priorityNone: Color,
    val overdueRed: Color
)

private val LightExtendedColors = TrackerExtendedColors(
    paceGreen = PaceGreenLight,
    paceGreenContainer = PaceGreenContainerLight,
    paceAmber = PaceAmberLight,
    paceAmberContainer = PaceAmberContainerLight,
    paceRed = PaceRedLight,
    paceRedContainer = PaceRedContainerLight,
    priorityHigh = PriorityHigh,
    priorityMedium = PriorityMedium,
    priorityLow = PriorityLow,
    priorityNone = PriorityNoneLight,
    overdueRed = OverdueRedLight
)

private val DarkExtendedColors = TrackerExtendedColors(
    paceGreen = PaceGreenDark,
    paceGreenContainer = PaceGreenContainerDark,
    paceAmber = PaceAmberDark,
    paceAmberContainer = PaceAmberContainerDark,
    paceRed = PaceRedDark,
    paceRedContainer = PaceRedContainerDark,
    priorityHigh = PriorityHigh,
    priorityMedium = PriorityMedium,
    priorityLow = PriorityLow,
    priorityNone = PriorityNoneDark,
    overdueRed = OverdueRedDark
)

val LocalTrackerColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = SlatePrimaryLight,
    onPrimary = SlateOnPrimaryLight,
    primaryContainer = SlatePrimaryContainerLight,
    onPrimaryContainer = SlateOnPrimaryContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = SlateOnSecondaryLight,
    secondaryContainer = SlateSecondaryContainerLight,
    onSecondaryContainer = SlateOnSecondaryContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SlatePrimaryDark,
    onPrimary = SlateOnPrimaryDark,
    primaryContainer = SlatePrimaryContainerDark,
    onPrimaryContainer = SlateOnPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

object TrackerTheme {
    val colors: TrackerExtendedColors
        @Composable
        get() = LocalTrackerColors.current
}

@Composable
fun MyOwnTrackerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTrackerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TrackerTypography,
            content = content
        )
    }
}
