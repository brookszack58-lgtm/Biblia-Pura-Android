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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.ui.BibliaUiState
import com.bibliapura.app.ui.theme.ScriptureFontFamily
import com.bibliapura.app.ui.theme.toSwatchColor

@Composable
fun StudyHubScreen(
    state: BibliaUiState,
    onOpenVerse: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onRemoveFavorite: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Favoritos (${state.favorites.size})",
        "Subrayados (${state.highlights.size})",
        "Notas (${state.notes.size})",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "Mi Estudio",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Guardado al instante en tu dispositivo · Listo para sincronizar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (selectedTab) {
                0 -> {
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

                1 -> {
                    val hlList = state.highlights.values.sortedByDescending { it.updatedAt }
                    if (hlList.isEmpty()) {
                        item {
                            EmptyStudyCard(
                                icon = Icons.Rounded.BorderColor,
                                title = "Sin versículos subrayados",
                                subtitle = "Selecciona un versículo en la lectura y elige entre 5 colores de subrayado.",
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
