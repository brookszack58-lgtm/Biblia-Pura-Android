package com.bibliapura.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.ReadingTheme

// Pergamino Claro (Light Editorial)
val ParchmentBg = Color(0xFFFAF7F0)
val ParchmentSurface = Color(0xFFF3EDE1)
val ParchmentCard = Color(0xFFFFFFFF)
val ParchmentInk = Color(0xFF1F1A14)
val ParchmentInkMuted = Color(0xFF6B5E4F)
val BronzePrimary = Color(0xFF8A5424)
val BronzeContainer = Color(0xFFF4DFC8)
val OliveSecondary = Color(0xFF4A6347)
val OliveContainer = Color(0xFFDCE8D9)
val LiveCrimson = Color(0xFFC63B2F)

// Sepia Estudio
val SepiaBg = Color(0xFFF3EBD8)
val SepiaSurface = Color(0xFFE9DEC5)
val SepiaCard = Color(0xFFF8F2E4)
val SepiaInk = Color(0xFF2B2116)
val SepiaInkMuted = Color(0xFF6E5C47)

// Noche Profunda (OLED Dark)
val NightBg = Color(0xFF121110)
val NightSurface = Color(0xFF1C1A17)
val NightCard = Color(0xFF23201C)
val NightInk = Color(0xFFEDE6D9)
val NightInkMuted = Color(0xFFA99D8C)
val NightAmberPrimary = Color(0xFFD9A362)
val NightAmberContainer = Color(0xFF3E2D18)
val NightSageSecondary = Color(0xFF8FB38A)

fun HighlightColor.toDisplayTint(theme: ReadingTheme): Color {
    val isDark = theme == ReadingTheme.DARK
    return when (this) {
        HighlightColor.AMBER -> if (isDark) Color(0x55E5A93B) else Color(0x66F7C95B)
        HighlightColor.SAGE -> if (isDark) Color(0x555EA369) else Color(0x668ED399)
        HighlightColor.SKY -> if (isDark) Color(0x554E95D9) else Color(0x668AC6F7)
        HighlightColor.ROSE -> if (isDark) Color(0x55D96B82) else Color(0x66F5A2B4)
        HighlightColor.LAVENDER -> if (isDark) Color(0x559D7AD9) else Color(0x66C7AEF5)
    }
}

fun HighlightColor.toSwatchColor(): Color = when (this) {
    HighlightColor.AMBER -> Color(0xFFE7B23B)
    HighlightColor.SAGE -> Color(0xFF68B474)
    HighlightColor.SKY -> Color(0xFF5FA6E8)
    HighlightColor.ROSE -> Color(0xFFE47991)
    HighlightColor.LAVENDER -> Color(0xFFA788E8)
}
