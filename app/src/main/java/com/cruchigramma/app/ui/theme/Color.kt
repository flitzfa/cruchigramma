package com.cruchigramma.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Expressive Material You fallback palette (used when Dynamic Color is unavailable or disabled)
val ExpressiveFallbackLightColors = expressiveLightColorScheme().copy(
    primary = Color(0xFF3949AB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDEE1FF),
    onPrimaryContainer = Color(0xFF0A1765),
    secondary = Color(0xFF565E7E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E4FF),
    onSecondaryContainer = Color(0xFF131B38),
    tertiary = Color(0xFF146C55),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA7F2D7),
    onTertiaryContainer = Color(0xFF002117),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF1A1B23),
    surface = Color(0xFFFAF8FF),
    onSurface = Color(0xFF1A1B23),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF464652),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F2FA),
    surfaceContainer = Color(0xFFEEECF5),
    surfaceContainerHigh = Color(0xFFE8E6F0),
    surfaceContainerHighest = Color(0xFFE1DFEA),
    outline = Color(0xFF767683),
    outlineVariant = Color(0xFFC7C5D3),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val ExpressiveFallbackDarkColors = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    onPrimary = Color(0xFF0E1D7A),
    primaryContainer = Color(0xFF253491),
    onPrimaryContainer = Color(0xFFDEE1FF),
    secondary = Color(0xFFC0C5EB),
    onSecondary = Color(0xFF29304E),
    secondaryContainer = Color(0xFF3F4666),
    onSecondaryContainer = Color(0xFFE0E4FF),
    tertiary = Color(0xFF8BD5BC),
    onTertiary = Color(0xFF00382B),
    tertiaryContainer = Color(0xFF00513E),
    onTertiaryContainer = Color(0xFFA7F2D7),
    background = Color(0xFF12131A),
    onBackground = Color(0xFFE4E1EC),
    surface = Color(0xFF12131A),
    onSurface = Color(0xFFE4E1EC),
    surfaceVariant = Color(0xFF454652),
    onSurfaceVariant = Color(0xFFC6C5D3),
    surfaceContainerLowest = Color(0xFF0D0E14),
    surfaceContainerLow = Color(0xFF1B1C24),
    surfaceContainer = Color(0xFF1F2029),
    surfaceContainerHigh = Color(0xFF292A34),
    surfaceContainerHighest = Color(0xFF343540),
    outline = Color(0xFF90909D),
    outlineVariant = Color(0xFF454652),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val CruchigrammaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)
