package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = PrimaryPurpleDeep,
    onPrimary = PureWhite,
    primaryContainer = PastelPurple,
    onPrimaryContainer = DarkCharcoal,
    secondary = PrimaryPurple,
    onSecondary = PureWhite,
    secondaryContainer = PastelPurpleSoft,
    onSecondaryContainer = DarkCharcoal,
    tertiary = PastelMintDark,
    onTertiary = PureWhite,
    tertiaryContainer = PastelMint,
    onTertiaryContainer = DarkCharcoal,
    background = LavenderBackground,
    onBackground = DarkCharcoal,
    surface = PureWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = LavenderSurfaceSoft,
    onSurfaceVariant = MutedCharcoal,
    outline = SubtleOutline,
    outlineVariant = PastelPurpleSoft,
    error = ErrorCoral,
    onError = PureWhite,
    errorContainer = ErrorCoralSoft,
    onErrorContainer = ErrorCoral
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryPurple,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceHigh,
    onPrimaryContainer = DarkOnSurface,
    secondary = PrimaryPurple,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkOnSurface,
    tertiary = PastelMint,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkSurfaceHigh,
    onTertiaryContainer = PastelMint,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = ErrorCoral,
    onError = PureWhite,
    errorContainer = DarkSurfaceHigh,
    onErrorContainer = ErrorCoral
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AiStudyGuruTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
