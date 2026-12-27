package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CozyLightColorScheme = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = Color.White,
    primaryContainer = MeadowGreenContainer,
    onPrimaryContainer = OnMeadowGreenContainer,
    secondary = OceanTeal,
    onSecondary = Color.White,
    secondaryContainer = OceanTealContainer,
    onSecondaryContainer = OnOceanTealContainer,
    tertiary = TerracottaCoral,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = WarmTaupe,
    outline = PixelOutline,
    outlineVariant = Color(0xFFDCCEB9),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private val CozyDarkColorScheme = darkColorScheme(
    primary = MeadowGreenLight,
    onPrimary = Color(0xFF0A2A10),
    primaryContainer = Color(0xFF285732),
    onPrimaryContainer = MeadowGreenContainer,
    secondary = OceanTealLight,
    onSecondary = Color(0xFF032D33),
    secondaryContainer = Color(0xFF1A5660),
    onSecondaryContainer = OceanTealContainer,
    tertiary = TerracottaCoralLight,
    onTertiary = Color(0xFF421008),
    tertiaryContainer = Color(0xFF7D2E20),
    onTertiaryContainer = TerracottaContainer,
    background = EveningBackground,
    onBackground = EveningInk,
    surface = EveningSurface,
    onSurface = EveningInk,
    surfaceVariant = EveningSurfaceVariant,
    onSurfaceVariant = EveningTaupe,
    outline = EveningOutline,
    outlineVariant = Color(0xFF424D43),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

private val HighContrastLightColorScheme = lightColorScheme(
    primary = HighContrastLightPrimary,
    onPrimary = HighContrastWhite,
    primaryContainer = Color(0xFFB8F5CC),
    onPrimaryContainer = HighContrastBlack,
    secondary = HighContrastLightSecondary,
    onSecondary = HighContrastWhite,
    secondaryContainer = Color(0xFFBDEEFF),
    onSecondaryContainer = HighContrastBlack,
    tertiary = HighContrastLightTertiary,
    onTertiary = HighContrastWhite,
    tertiaryContainer = Color(0xFFFFD3CB),
    onTertiaryContainer = HighContrastBlack,
    background = HighContrastWhite,
    onBackground = HighContrastBlack,
    surface = HighContrastWhite,
    onSurface = HighContrastBlack,
    surfaceVariant = HighContrastLightSurfaceVariant,
    onSurfaceVariant = HighContrastBlack,
    outline = HighContrastBlack,
    outlineVariant = Color(0xFF333333),
    error = Color(0xFF900000),
    onError = HighContrastWhite
)

private val HighContrastDarkColorScheme = darkColorScheme(
    primary = HighContrastDarkPrimary,
    onPrimary = HighContrastBlack,
    primaryContainer = Color(0xFF005C22),
    onPrimaryContainer = HighContrastWhite,
    secondary = HighContrastDarkSecondary,
    onSecondary = HighContrastBlack,
    secondaryContainer = Color(0xFF004F5E),
    onSecondaryContainer = HighContrastWhite,
    tertiary = HighContrastDarkTertiary,
    onTertiary = HighContrastBlack,
    tertiaryContainer = Color(0xFF701D0B),
    onTertiaryContainer = HighContrastWhite,
    background = HighContrastBlack,
    onBackground = HighContrastWhite,
    surface = Color(0xFF0D0D0D),
    onSurface = HighContrastWhite,
    surfaceVariant = HighContrastDarkSurfaceVariant,
    onSurfaceVariant = HighContrastWhite,
    outline = HighContrastWhite,
    outlineVariant = Color(0xFFCCCCCC),
    error = Color(0xFFFF9999),
    onError = HighContrastBlack
)

val PixelShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

data class AccessibilityPrefs(
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val textScale: Float = 1.0f
)

val LocalAccessibilityPrefs = staticCompositionLocalOf { AccessibilityPrefs() }

@Composable
fun PixelIslandTheme(
    darkModeSetting: Int = 0, // 0 = system, 1 = light, 2 = dark
    highContrast: Boolean = false,
    reducedMotion: Boolean = false,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModeSetting) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = when {
        highContrast && isDark -> HighContrastDarkColorScheme
        highContrast && !isDark -> HighContrastLightColorScheme
        isDark -> CozyDarkColorScheme
        else -> CozyLightColorScheme
    }
    CompositionLocalProvider(
        LocalAccessibilityPrefs provides AccessibilityPrefs(
            highContrast = highContrast,
            reducedMotion = reducedMotion,
            textScale = textScale
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildPixelIslandTypography(textScale),
            shapes = PixelShapes,
            content = content
        )
    }
}
