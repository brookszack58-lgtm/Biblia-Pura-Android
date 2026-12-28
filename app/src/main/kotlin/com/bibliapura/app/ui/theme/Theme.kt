package com.bibliapura.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bibliapura.app.model.ReadingTheme

private val ParchmentColorScheme = lightColorScheme(
    primary = BronzePrimary,
    onPrimary = Color.White,
    primaryContainer = BronzeContainer,
    onPrimaryContainer = Color(0xFF361D07),
    secondary = OliveSecondary,
    onSecondary = Color.White,
    secondaryContainer = OliveContainer,
    onSecondaryContainer = Color(0xFF172716),
    tertiary = LiveCrimson,
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = ParchmentInk,
    surface = ParchmentCard,
    onSurface = ParchmentInk,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = ParchmentInkMuted,
    outline = Color(0xFFD8CEBF),
    outlineVariant = Color(0xFFEAE2D4),
)

private val SepiaColorScheme = lightColorScheme(
    primary = Color(0xFF7D4B1E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7D3B7),
    onPrimaryContainer = Color(0xFF331C08),
    secondary = OliveSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5DFCA),
    onSecondaryContainer = Color(0xFF192616),
    tertiary = LiveCrimson,
    onTertiary = Color.White,
    background = SepiaBg,
    onBackground = SepiaInk,
    surface = SepiaCard,
    onSurface = SepiaInk,
    surfaceVariant = SepiaSurface,
    onSurfaceVariant = SepiaInkMuted,
    outline = Color(0xFFCBBBA1),
    outlineVariant = Color(0xFFDFD2BC),
)

private val NightColorScheme = darkColorScheme(
    primary = NightAmberPrimary,
    onPrimary = Color(0xFF2A1806),
    primaryContainer = NightAmberContainer,
    onPrimaryContainer = Color(0xFFF9DEC0),
    secondary = NightSageSecondary,
    onSecondary = Color(0xFF142713),
    secondaryContainer = Color(0xFF283926),
    onSecondaryContainer = Color(0xFFD4E9D1),
    tertiary = Color(0xFFEF6C60),
    onTertiary = Color(0xFF2B0806),
    background = NightBg,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    surfaceVariant = NightSurface,
    onSurfaceVariant = NightInkMuted,
    outline = Color(0xFF3F3932),
    outlineVariant = Color(0xFF2C2823),
)

@Composable
fun BibliaPuraTheme(
    readingTheme: ReadingTheme = ReadingTheme.LIGHT,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (readingTheme) {
        ReadingTheme.LIGHT -> ParchmentColorScheme
        ReadingTheme.SEPIA -> SepiaColorScheme
        ReadingTheme.DARK -> NightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BibliaTypography,
        content = content,
    )
}
