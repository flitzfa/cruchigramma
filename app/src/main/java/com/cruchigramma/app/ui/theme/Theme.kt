package com.cruchigramma.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.cruchigramma.app.model.ThemeMode

val LocalCruchigrammaDarkTheme = staticCompositionLocalOf { false }

@Immutable
data class CrosswordGridColors(
    val boardFrameBackground: Color,
    val boardFrameBorder: Color,
    val emptyCell: Color,
    val blockCell: Color,
    val activeWordCell: Color,
    val focusedCell: Color,
    val focusedBorder: Color,
    val gridLine: Color,
    val letterInk: Color,
    val letterPencil: Color,
    val clueNumber: Color,
    val correctDot: Color,
    val wrongCell: Color,
    val wrongInk: Color,
    val revealedAccent: Color
)

@Composable
@ReadOnlyComposable
fun rememberGridColors(isDarkTheme: Boolean = LocalCruchigrammaDarkTheme.current): CrosswordGridColors {
    val cs = MaterialTheme.colorScheme
    return if (isDarkTheme) {
        CrosswordGridColors(
            boardFrameBackground = cs.surfaceContainerLow,
            boardFrameBorder = cs.outlineVariant.copy(alpha = 0.65f),
            emptyCell = cs.surfaceContainerHigh,
            blockCell = cs.surfaceContainerLowest,
            activeWordCell = cs.secondaryContainer.copy(alpha = 0.78f).compositeOver(cs.surfaceContainerHigh),
            focusedCell = cs.primaryContainer,
            focusedBorder = cs.primary,
            gridLine = cs.outlineVariant.copy(alpha = 0.55f),
            letterInk = cs.onSurface,
            letterPencil = cs.onSurfaceVariant.copy(alpha = 0.85f),
            clueNumber = cs.onSurfaceVariant.copy(alpha = 0.82f),
            correctDot = cs.tertiary,
            wrongCell = cs.errorContainer.copy(alpha = 0.88f),
            wrongInk = cs.onErrorContainer,
            revealedAccent = cs.tertiary
        )
    } else {
        CrosswordGridColors(
            boardFrameBackground = cs.surfaceContainerHigh,
            boardFrameBorder = cs.outlineVariant.copy(alpha = 0.75f),
            emptyCell = cs.surfaceContainerLowest,
            blockCell = cs.onSurface.copy(alpha = 0.88f),
            activeWordCell = cs.secondaryContainer.copy(alpha = 0.72f).compositeOver(cs.surfaceContainerLowest),
            focusedCell = cs.primaryContainer,
            focusedBorder = cs.primary,
            gridLine = cs.outlineVariant.copy(alpha = 0.6f),
            letterInk = cs.onSurface,
            letterPencil = cs.onSurfaceVariant.copy(alpha = 0.85f),
            clueNumber = cs.onSurfaceVariant.copy(alpha = 0.78f),
            correctDot = cs.tertiary,
            wrongCell = cs.errorContainer,
            wrongInk = cs.onErrorContainer,
            revealedAccent = cs.tertiary
        )
    }
}

@Composable
fun CruchigrammaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveFallbackDarkColors
        else -> ExpressiveFallbackLightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalCruchigrammaDarkTheme provides darkTheme) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = CruchigrammaShapes,
            typography = CruchigrammaTypography,
            content = content
        )
    }
}
