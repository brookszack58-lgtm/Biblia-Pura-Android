package com.bibliapura.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.bibliapura.app.model.AppPalette

data class ActiveVisualTheme(
    val spec: PaletteSpec = AppPalette.ROYAL_SAPPHIRE.toSpec(),
    val isDarkMode: Boolean = false,
)

val LocalVisualTheme = staticCompositionLocalOf { ActiveVisualTheme() }

@Composable
fun BibliaPuraTheme(
    palette: AppPalette = AppPalette.ROYAL_SAPPHIRE,
    isDarkMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val spec = palette.toSpec()
    val colorScheme = if (isDarkMode) spec.darkColors else spec.lightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkMode
            insetsController.isAppearanceLightNavigationBars = !isDarkMode
        }
    }

    CompositionLocalProvider(LocalVisualTheme provides ActiveVisualTheme(spec, isDarkMode)) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BibliaTypography,
            content = content,
        )
    }
}
