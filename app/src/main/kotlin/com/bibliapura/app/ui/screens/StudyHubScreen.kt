package com.bibliapura.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.ReadingPlanType
import com.bibliapura.app.ui.BibliaUiState
import com.bibliapura.app.ui.theme.LocalVisualTheme
import com.bibliapura.app.ui.theme.ScriptureFontFamily
import com.bibliapura.app.ui.theme.toSwatchColor

@Composable
fun StudyHubScreen(
    state: BibliaUiState,
    onOpenVerse: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onSelectReadingPlan: (ReadingPlanType) -> Unit,
    onToggleChapterRead: (bookId: Int, chapter: Int) -> Unit,
    onShuffleDailyVerse: () -> Unit,
    onShareDailyVerseCard: (reference: String, text: String) -> Unit,
    onRemoveFavorite: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Plan y Hoy",
        "Favoritos (${state.favorites.size})",
        "Subrayados (${state.highlights.size})",
        "Notas (${state.notes.size})",
    )
    val visualTheme = LocalVisualTheme.current
    val heroColors = if (visualTheme.isDarkMode) {
        visualTheme.spec.heroGradientDark
    } else {
        visualTheme.spec.heroGradientLight
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "Mi Estudio y Plan Diario",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Plan de lectura, versículo del día, favoritos, subrayados y notas",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 12.dp,
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (selectedTab) {
                0 -> {
                    // 1. Daily Verse Card
                    val daily = state.dailyVerse
                    if (daily != null) {
                        item(key = "daily_verse_hub") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Brush.linearGradient(heroColors))
                                    .padding(18.dp),
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White.copy(alpha = 0.22f),
                                        ) {
                                            Text(
                                                text = "VERSÍCULO DEL DÍA · ${daily.dateLabel}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = onShuffleDailyVerse,
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = "Otro versículo",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "«${daily.text}»",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = daily.reference,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White.copy(alpha = 0.95f),
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onOpenVerse(daily.bookId, daily.chapter, daily.verse) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.White,
                                                contentColor = visualTheme.spec.previewPrimary,
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text("Leer capítulo")
                                        }
                                        OutlinedButton(
                                            onClick = { onShareDailyVerseCard(daily.reference, daily.text) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Tarjeta")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Reading Plan Selector & Progress Card
                    item(key = "plan_progress") {
                        val stats = state.readingPlanStats
                        val pct = (stats.progressFraction * 100f).toInt()
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stats.activePlan.title,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Día ${stats.currentDay} de ${stats.activePlan.totalDays} · ${stats.completedChaptersInPlan}/${stats.totalChaptersInPlan} capítulos ($pct%)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${stats.streakDays} d",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { stats.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Cambiar plan de lectura:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    ReadingPlanType.entries.forEach { plan ->
                                        val shortLabel = when (plan) {
                                            ReadingPlanType.FULL_BIBLE_365 -> "1 Año"
                                            ReadingPlanType.NEW_TESTAMENT_90 -> "NT 90d"
                                            ReadingPlanType.WISDOM_60 -> "Salmos 60d"
                                        }
                                        FilterChip(
                                            selected = plan == stats.activePlan,
                                            onClick = { onSelectReadingPlan(plan) },
                                            label = { Text(shortLabel) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Today's Assigned Chapters
                    item(key = "today_chapters_hdr") {
                        Text(
                            text = "Lectura sugerida para hoy (Día ${state.readingPlanStats.currentDay})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    items(state.readingPlanStats.todayChapters, key = { "plan_${it.chapterKey}" }) { chRef ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (chRef.isRead) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenVerse(chRef.bookId, chRef.chapter, 1) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                IconButton(
                                    onClick = { onToggleChapterRead(chRef.bookId, chRef.chapter) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = if (chRef.isRead) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = "Marcar capítulo leído",
                                        tint = if (chRef.isRead) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chRef.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (chRef.isRead) "Completado · Toca para releer" else "Toca para empezar a leer",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val favList = state.favorites.values.sortedByDescending { it.updatedAt }
                    if (favList.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.Bookmark,
                                title = "Aún no tienes favoritos",
                                subtitle = "Toca cualquier versículo mientras lees para guardarlo en tus favoritos.",
                            )
                        }
                    } else {
                        items(favList, key = { "fav_${it.verseKey}" }) { fav ->
                            val preview = state.studyVersePreviews[fav.verseKey]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenVerse(fav.bookId, fav.chapter, fav.verse) },
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = preview?.reference ?: "Libro ${fav.bookId} ${fav.chapter}:${fav.verse}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(
                                            onClick = { onRemoveFavorite(fav.bookId, fav.chapter, fav.verse) },
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Quitar favorito",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (preview != null) {
                                        Text(
                                            text = preview.text,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val hlList = state.highlights.values.sortedByDescending { it.updatedAt }
                    if (hlList.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.BorderColor,
                                title = "Sin versículos subrayados",
                                subtitle = "Selecciona un versículo en la lectura y elige entre 5 colores vivos.",
                            )
                        }
                    } else {
                        items(hlList, key = { "hl_${it.verseKey}" }) { hl ->
                            val preview = state.studyVersePreviews[hl.verseKey]
                            val color = HighlightColor.fromKey(hl.colorKey) ?: HighlightColor.AMBER
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenVerse(hl.bookId, hl.chapter, hl.verse) },
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(color.toSwatchColor()),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = preview?.reference ?: "Libro ${hl.bookId} ${hl.chapter}:${hl.verse}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = color.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (preview != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = preview.text,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (state.notes.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.EditNote,
                                title = "Sin notas personales todavía",
                                subtitle = "Toca cualquier versículo para escribir tus reflexiones y apuntes de estudio.",
                            )
                        }
                    } else {
                        items(state.notes, key = { "note_${it.id}" }) { note ->
                            val preview = state.studyVersePreviews[note.verseKey]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenVerse(note.bookId, note.chapter, note.verse) },
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = preview?.reference ?: "Libro ${note.bookId} ${note.chapter}:${note.verse}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Eliminar nota",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (preview != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "«${preview.text}»",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStudyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
