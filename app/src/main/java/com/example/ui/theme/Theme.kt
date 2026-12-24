package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FilizColorScheme = darkColorScheme(
    primary = WarmGold,
    onPrimary = NavyBackground,
    primaryContainer = WarmGoldDim,
    onPrimaryContainer = NavyBackground,
    secondary = SlateMuted,
    onSecondary = NavyBackground,
    secondaryContainer = NavyHalo,
    onSecondaryContainer = CreamText,
    tertiary = CreamText,
    onTertiary = NavyBackground,
    background = NavyBackground,
    onBackground = CreamText,
    surface = NavyCard,
    onSurface = CreamText,
    surfaceVariant = NavyHalo,
    onSurfaceVariant = SlateMuted,
    outline = NavyBorder,
    outlineVariant = NavyDivider,
    error = MutedError,
    onError = NavyBackground,
    errorContainer = MutedErrorBg,
    onErrorContainer = MutedError
)

private val FilizShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FilizTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = FilizColorScheme,
        typography = AppTypography,
        shapes = FilizShapes,
        content = content
    )
}
