package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = NavyTint,
    onPrimaryContainer = NavyDeep,
    secondary = NavyMedium,
    onSecondary = PureWhite,
    secondaryContainer = SlateSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = GoldAcademic,
    onTertiary = PureWhite,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = GoldOnContainer,
    background = SlateBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkNavyPrimary,
    onPrimary = DarkNavyOnPrimary,
    primaryContainer = DarkNavyPrimaryContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = NavyTint,
    onSecondary = NavyDeep,
    secondaryContainer = DarkNavySurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = GoldAcademic,
    onTertiary = NavyDeep,
    tertiaryContainer = GoldOnContainer,
    onTertiaryContainer = GoldContainer,
    background = DarkNavyBackground,
    onBackground = DarkTextPrimary,
    surface = DarkNavySurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkNavySurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = SlateOutline,
    outlineVariant = DarkNavySurfaceVariant,
    error = CrimsonContainer,
    onError = CrimsonError,
)

val IdealSchoolShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun IdealSchoolErpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IdealSchoolTypography,
        shapes = IdealSchoolShapes,
        content = content,
    )
}
