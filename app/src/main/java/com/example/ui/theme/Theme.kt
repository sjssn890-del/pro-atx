package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { true }

private val FoxgenDarkColorScheme = darkColorScheme(
    primary = FoxGold,
    onPrimary = ObsidianVoid,
    primaryContainer = FoxGoldContainer,
    onPrimaryContainer = FoxGoldBright,
    secondary = FoxViolet,
    onSecondary = TextPrimary,
    secondaryContainer = FoxVioletContainer,
    onSecondaryContainer = FoxLavender,
    tertiary = FoxEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHigh,
    outline = Color(0xFF393152),
    outlineVariant = Color(0xFF262038),
    error = FoxRose,
    onError = TextPrimary,
    errorContainer = FoxRoseBg,
    onErrorContainer = Color(0xFFFDA4AF)
)

private val FoxgenLightColorScheme = lightColorScheme(
    primary = Color(0xFFB3830C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF3CC),
    onPrimaryContainer = Color(0xFF4A3500),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    background = Color(0xFFF7F5FC),
    onBackground = Color(0xFF161124),
    surface = Color.White,
    onSurface = Color(0xFF161124),
    surfaceVariant = Color(0xFFEFEBF7),
    onSurfaceVariant = Color(0xFF564C70),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF8FE),
    surfaceContainer = Color(0xFFF2EFF9),
    surfaceContainerHigh = Color(0xFFE9E4F5),
    surfaceContainerHighest = Color(0xFFDFD8F0),
    outline = Color(0xFFCFC6E4),
    outlineVariant = Color(0xFFE3DCEF),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val FoxgenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FoxgenReplyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) FoxgenDarkColorScheme else FoxgenLightColorScheme
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FoxgenTypography,
            shapes = FoxgenShapes,
            content = content
        )
    }
}
