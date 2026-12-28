package com.bibliapura.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.bibliapura.app.model.AppPalette
import com.bibliapura.app.model.HighlightColor

val LiveCrimson = Color(0xFFFF2E55)
val LiveCoralEnd = Color(0xFFFF6B35)

data class PaletteSpec(
    val palette: AppPalette,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val heroGradientLight: List<Color>,
    val heroGradientDark: List<Color>,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
)

private val RoyalSapphireSpec = PaletteSpec(
    palette = AppPalette.ROYAL_SAPPHIRE,
    previewPrimary = Color(0xFF1D5BFF),
    previewSecondary = Color(0xFFF59E0B),
    heroGradientLight = listOf(Color(0xFF1A4FE6), Color(0xFF3B82F6), Color(0xFF06B6D4)),
    heroGradientDark = listOf(Color(0xFF143599), Color(0xFF1D4ED8), Color(0xFF0E7490)),
    lightColors = lightColorScheme(
        primary = Color(0xFF1D5BFF),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCE8FF),
        onPrimaryContainer = Color(0xFF0A2463),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF78350F),
        tertiary = LiveCrimson,
        onTertiary = Color.White,
        background = Color(0xFFF4F7FF),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE5EEFF),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFBFD3F8),
        outlineVariant = Color(0xFFDDE7FB),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFF6BA0FF),
        onPrimary = Color(0xFF061B4D),
        primaryContainer = Color(0xFF16326E),
        onPrimaryContainer = Color(0xFFDCE8FF),
        secondary = Color(0xFFFBBF24),
        onSecondary = Color(0xFF3D2200),
        secondaryContainer = Color(0xFF47300A),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = Color(0xFFFF5C7A),
        onTertiary = Color(0xFF3B0010),
        background = Color(0xFF090D18),
        onBackground = Color(0xFFF1F5FF),
        surface = Color(0xFF111829),
        onSurface = Color(0xFFF1F5FF),
        surfaceVariant = Color(0xFF1B253D),
        onSurfaceVariant = Color(0xFFA7B7D9),
        outline = Color(0xFF324268),
        outlineVariant = Color(0xFF1E2942),
    ),
)

private val VividEmeraldSpec = PaletteSpec(
    palette = AppPalette.VIVID_EMERALD,
    previewPrimary = Color(0xFF059669),
    previewSecondary = Color(0xFFF97316),
    heroGradientLight = listOf(Color(0xFF047857), Color(0xFF10B981), Color(0xFF14B8A6)),
    heroGradientDark = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF0F766E)),
    lightColors = lightColorScheme(
        primary = Color(0xFF059669),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFFEA580C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = LiveCrimson,
        onTertiary = Color.White,
        background = Color(0xFFF1FBF7),
        onBackground = Color(0xFF0D201A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0D201A),
        surfaceVariant = Color(0xFFDCF5EA),
        onSurfaceVariant = Color(0xFF3C5E52),
        outline = Color(0xFFA7DFC9),
        outlineVariant = Color(0xFFCDEEE0),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFF34D399),
        onPrimary = Color(0xFF003824),
        primaryContainer = Color(0xFF094734),
        onPrimaryContainer = Color(0xFFD1FAE5),
        secondary = Color(0xFFFB923C),
        onSecondary = Color(0xFF3F1600),
        secondaryContainer = Color(0xFF4D2308),
        onSecondaryContainer = Color(0xFFFFEDD5),
        tertiary = Color(0xFFFF5C7A),
        onTertiary = Color(0xFF3B0010),
        background = Color(0xFF071310),
        onBackground = Color(0xFFE9FBF4),
        surface = Color(0xFF0E1F1A),
        onSurface = Color(0xFFE9FBF4),
        surfaceVariant = Color(0xFF173029),
        onSurfaceVariant = Color(0xFF9AC9B8),
        outline = Color(0xFF285246),
        outlineVariant = Color(0xFF1A362E),
    ),
)

private val SunsetCoralSpec = PaletteSpec(
    palette = AppPalette.SUNSET_CORAL,
    previewPrimary = Color(0xFFE11D48),
    previewSecondary = Color(0xFFF59E0B),
    heroGradientLight = listOf(Color(0xFFBE123C), Color(0xFFE11D48), Color(0xFFF97316)),
    heroGradientDark = listOf(Color(0xFF881337), Color(0xFFBE123C), Color(0xFFC2410C)),
    lightColors = lightColorScheme(
        primary = Color(0xFFE11D48),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E9),
        onPrimaryContainer = Color(0xFF700A23),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF78350F),
        tertiary = Color(0xFF7C3AED),
        onTertiary = Color.White,
        background = Color(0xFFFFF5F7),
        onBackground = Color(0xFF260D15),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF260D15),
        surfaceVariant = Color(0xFFFFE5EC),
        onSurfaceVariant = Color(0xFF6B3D4B),
        outline = Color(0xFFF6B9C7),
        outlineVariant = Color(0xFFFCD8E0),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFFFB7185),
        onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFF5F1027),
        onPrimaryContainer = Color(0xFFFFE4E9),
        secondary = Color(0xFFFBBF24),
        onSecondary = Color(0xFF3E2200),
        secondaryContainer = Color(0xFF4B2E08),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = Color(0xFFA78BFA),
        onTertiary = Color(0xFF250B57),
        background = Color(0xFF14090D),
        onBackground = Color(0xFFFFEFF3),
        surface = Color(0xFF211017),
        onSurface = Color(0xFFFFEFF3),
        surfaceVariant = Color(0xFF321823),
        onSurfaceVariant = Color(0xFFDCAAB8),
        outline = Color(0xFF5A2B3D),
        outlineVariant = Color(0xFF391B26),
    ),
)

private val MysticAmethystSpec = PaletteSpec(
    palette = AppPalette.MYSTIC_AMETHYST,
    previewPrimary = Color(0xFF7C3AED),
    previewSecondary = Color(0xFF06B6D4),
    heroGradientLight = listOf(Color(0xFF5B21B6), Color(0xFF7C3AED), Color(0xFF06B6D4)),
    heroGradientDark = listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF0E7490)),
    lightColors = lightColorScheme(
        primary = Color(0xFF7C3AED),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF3B0764),
        secondary = Color(0xFF0891B2),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCFFAFE),
        onSecondaryContainer = Color(0xFF164E63),
        tertiary = LiveCrimson,
        onTertiary = Color.White,
        background = Color(0xFFF6F3FF),
        onBackground = Color(0xFF1B1230),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1B1230),
        surfaceVariant = Color(0xFFEBE4FF),
        onSurfaceVariant = Color(0xFF55467A),
        outline = Color(0xFFCABCF7),
        outlineVariant = Color(0xFFE1D8FC),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFFA78BFA),
        onPrimary = Color(0xFF24095E),
        primaryContainer = Color(0xFF341C6E),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFF22D3EE),
        onSecondary = Color(0xFF003640),
        secondaryContainer = Color(0xFF0B4250),
        onSecondaryContainer = Color(0xFFCFFAFE),
        tertiary = Color(0xFFFF5C7A),
        onTertiary = Color(0xFF3B0010),
        background = Color(0xFF0D0A18),
        onBackground = Color(0xFFF3EEFF),
        surface = Color(0xFF171229),
        onSurface = Color(0xFFF3EEFF),
        surfaceVariant = Color(0xFF241C3E),
        onSurfaceVariant = Color(0xFFB8A9DC),
        outline = Color(0xFF42346E),
        outlineVariant = Color(0xFF292046),
    ),
)

private val GoldenAmberSpec = PaletteSpec(
    palette = AppPalette.GOLDEN_AMBER,
    previewPrimary = Color(0xFFEA580C),
    previewSecondary = Color(0xFF0D9488),
    heroGradientLight = listOf(Color(0xFFC2410C), Color(0xFFF97316), Color(0xFFF59E0B)),
    heroGradientDark = listOf(Color(0xFF9A3412), Color(0xFFEA580C), Color(0xFFB45309)),
    lightColors = lightColorScheme(
        primary = Color(0xFFEA580C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE8D6),
        onPrimaryContainer = Color(0xFF6B2200),
        secondary = Color(0xFF0D9488),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF115E59),
        tertiary = LiveCrimson,
        onTertiary = Color.White,
        background = Color(0xFFFFF8F0),
        onBackground = Color(0xFF24160A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF24160A),
        surfaceVariant = Color(0xFFFDEBD8),
        onSurfaceVariant = Color(0xFF6E4E34),
        outline = Color(0xFFF0C6A0),
        outlineVariant = Color(0xFFF7DFC7),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFFFB923C),
        onPrimary = Color(0xFF431400),
        primaryContainer = Color(0xFF5A2506),
        onPrimaryContainer = Color(0xFFFFE8D6),
        secondary = Color(0xFF2DD4BF),
        onSecondary = Color(0xFF003731),
        secondaryContainer = Color(0xFF0A4640),
        onSecondaryContainer = Color(0xFFCCFBF1),
        tertiary = Color(0xFFFF5C7A),
        onTertiary = Color(0xFF3B0010),
        background = Color(0xFF140E09),
        onBackground = Color(0xFFFFF3E6),
        surface = Color(0xFF21170F),
        onSurface = Color(0xFFFFF3E6),
        surfaceVariant = Color(0xFF302216),
        onSurfaceVariant = Color(0xFFD5B698),
        outline = Color(0xFF573E29),
        outlineVariant = Color(0xFF38281A),
    ),
)

private val OceanTealSpec = PaletteSpec(
    palette = AppPalette.OCEAN_TEAL,
    previewPrimary = Color(0xFF0284C7),
    previewSecondary = Color(0xFFDB2777),
    heroGradientLight = listOf(Color(0xFF0369A1), Color(0xFF0EA5E9), Color(0xFF06B6D4)),
    heroGradientDark = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF0E7490)),
    lightColors = lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF083A5E),
        secondary = Color(0xFFDB2777),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFCE7F3),
        onSecondaryContainer = Color(0xFF70143D),
        tertiary = LiveCrimson,
        onTertiary = Color.White,
        background = Color(0xFFF0F9FF),
        onBackground = Color(0xFF0B1F2E),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0B1F2E),
        surfaceVariant = Color(0xFFDDF1FC),
        onSurfaceVariant = Color(0xFF3B5C73),
        outline = Color(0xFFAAD6F2),
        outlineVariant = Color(0xFFCDE9F9),
    ),
    darkColors = darkColorScheme(
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF003049),
        primaryContainer = Color(0xFF0A3E5C),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = Color(0xFFF472B6),
        onSecondary = Color(0xFF4A0727),
        secondaryContainer = Color(0xFF5E1237),
        onSecondaryContainer = Color(0xFFFCE7F3),
        tertiary = Color(0xFFFF5C7A),
        onTertiary = Color(0xFF3B0010),
        background = Color(0xFF07121A),
        onBackground = Color(0xFFEBF7FF),
        surface = Color(0xFF0E1E2B),
        onSurface = Color(0xFFEBF7FF),
        surfaceVariant = Color(0xFF172D3F),
        onSurfaceVariant = Color(0xFF9AC2DC),
        outline = Color(0xFF294E6B),
        outlineVariant = Color(0xFF1B3447),
    ),
)

fun AppPalette.toSpec(): PaletteSpec = when (this) {
    AppPalette.ROYAL_SAPPHIRE -> RoyalSapphireSpec
    AppPalette.VIVID_EMERALD -> VividEmeraldSpec
    AppPalette.SUNSET_CORAL -> SunsetCoralSpec
    AppPalette.MYSTIC_AMETHYST -> MysticAmethystSpec
    AppPalette.GOLDEN_AMBER -> GoldenAmberSpec
    AppPalette.OCEAN_TEAL -> OceanTealSpec
}

fun HighlightColor.toDisplayTint(isDarkMode: Boolean): Color {
    return when (this) {
        HighlightColor.AMBER -> if (isDarkMode) Color(0x5CFBBF24) else Color(0x73FDE047)
        HighlightColor.SAGE -> if (isDarkMode) Color(0x5C34D399) else Color(0x6B6EE7B7)
        HighlightColor.SKY -> if (isDarkMode) Color(0x5C38BDF8) else Color(0x6B7DD3FC)
        HighlightColor.ROSE -> if (isDarkMode) Color(0x5CFB7185) else Color(0x6BFDA4AF)
        HighlightColor.LAVENDER -> if (isDarkMode) Color(0x5CA78BFA) else Color(0x6BC4B5FD)
    }
}

fun HighlightColor.toSwatchColor(): Color = when (this) {
    HighlightColor.AMBER -> Color(0xFFF59E0B)
    HighlightColor.SAGE -> Color(0xFF10B981)
    HighlightColor.SKY -> Color(0xFF0EA5E9)
    HighlightColor.ROSE -> Color(0xFFF43F5E)
    HighlightColor.LAVENDER -> Color(0xFF8B5CF6)
}
