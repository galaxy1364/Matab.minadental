package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = ClinicPrimary,
    onPrimary = ClinicOnPrimary,
    primaryContainer = ClinicPrimaryContainer,
    onPrimaryContainer = ClinicOnPrimaryContainer,
    secondary = ClinicSecondary,
    onSecondary = ClinicOnSecondary,
    secondaryContainer = ClinicSecondaryContainer,
    onSecondaryContainer = ClinicOnSecondaryContainer,
    tertiary = ClinicTertiary,
    onTertiary = ClinicOnTertiary,
    tertiaryContainer = ClinicTertiaryContainer,
    onTertiaryContainer = ClinicOnTertiaryContainer,
    background = ClinicBackground,
    onBackground = ClinicOnBackground,
    surface = ClinicSurface,
    onSurface = ClinicOnSurface,
    surfaceVariant = ClinicSurfaceVariant,
    onSurfaceVariant = ClinicOnSurfaceVariant,
    outline = ClinicOutline,
    outlineVariant = ClinicOutlineVariant,
    error = ClinicError,
    errorContainer = ClinicErrorContainer,
    onErrorContainer = ClinicOnErrorContainer,
)

private val DarkColors = darkColorScheme(
    primary = ClinicPrimaryDark,
    onPrimary = ClinicOnPrimaryDark,
    primaryContainer = ClinicPrimaryContainerDark,
    onPrimaryContainer = ClinicOnPrimaryContainerDark,
    secondary = ClinicSecondaryDark,
    onSecondary = ClinicOnSecondaryDark,
    secondaryContainer = ClinicSecondaryContainerDark,
    onSecondaryContainer = ClinicOnSecondaryContainerDark,
    tertiary = ClinicTertiaryDark,
    onTertiary = ClinicOnTertiaryDark,
    tertiaryContainer = ClinicTertiaryContainerDark,
    onTertiaryContainer = ClinicOnTertiaryContainerDark,
    background = ClinicBackgroundDark,
    onBackground = ClinicOnBackgroundDark,
    surface = ClinicSurfaceDark,
    onSurface = ClinicOnSurfaceDark,
    surfaceVariant = ClinicSurfaceVariantDark,
    onSurfaceVariant = ClinicOnSurfaceVariantDark,
    outline = ClinicOutlineDark,
)

val ClinicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MedClinicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ClinicShapes,
            content = content,
        )
    }
}
