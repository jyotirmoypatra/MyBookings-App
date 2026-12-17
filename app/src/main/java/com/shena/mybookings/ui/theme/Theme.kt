package com.shena.mybookings.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = RoseDeep,
    onPrimary = Color.White,
    primaryContainer = RosePale,
    onPrimaryContainer = Color(0xFF3E0A24),
    secondary = Mauve,
    onSecondary = Color.White,
    secondaryContainer = MauveSoft,
    onSecondaryContainer = Color(0xFF362A30),
    tertiary = Gold,
    onTertiary = Color.White,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = Color(0xFF473A17),
    background = Cream,
    onBackground = Charcoal,
    surface = Ivory,
    onSurface = Charcoal,
    surfaceVariant = Mist,
    onSurfaceVariant = Slate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF6F1),
    surfaceContainer = CreamDeep,
    surfaceContainerHigh = Color(0xFFF6E8E0),
    surfaceContainerHighest = Color(0xFFF1E0DA),
    outline = Line,
    outlineVariant = Color(0xFFEBDCE3),
    error = Danger,
    onError = Color.White,
    errorContainer = Color(0xFFF7DEDF),
    onErrorContainer = Color(0xFF5A1A1D),
)

private val DarkColors = darkColorScheme(
    primary = RoseDark,
    onPrimary = Color(0xFF3E0A24),
    primaryContainer = RoseContainerDark,
    onPrimaryContainer = RosePale,
    secondary = Color(0xFFD8C2CC),
    onSecondary = Color(0xFF3A2E34),
    secondaryContainer = Color(0xFF4A3B42),
    onSecondaryContainer = MauveSoft,
    tertiary = GoldDark,
    onTertiary = Color(0xFF3F3312),
    tertiaryContainer = Color(0xFF5C4A1F),
    onTertiaryContainer = GoldSoft,
    background = BgDark,
    onBackground = OnDark,
    surface = SurfaceDark,
    onSurface = OnDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFD6C3CD),
    surfaceContainerLowest = Color(0xFF120D10),
    surfaceContainerLow = Color(0xFF1E181C),
    surfaceContainer = Color(0xFF221C20),
    surfaceContainerHigh = Color(0xFF2D262B),
    surfaceContainerHighest = Color(0xFF383036),
    outline = OutlineDark,
    outlineVariant = Color(0xFF3F343B),
    error = Color(0xFFF2B3B6),
    onError = Color(0xFF5A1A1D),
)

/**
 * ArtistryBook theme. Dynamic color is intentionally disabled so the brand
 * pastel-rose identity is consistent across devices.
 */
@Composable
fun ArtistryBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = Shapes,
        content = content,
    )
}
