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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.OmittedNote
import com.bibliapura.app.model.Verse
import com.bibliapura.app.ui.BibliaUiState
import com.bibliapura.app.ui.theme.ScriptureFontFamily
import com.bibliapura.app.ui.theme.toDisplayTint

@Composable
fun ReaderScreen(
    state: BibliaUiState,
    onOpenBookPicker: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAppearance: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSelectVerse: (Verse) -> Unit,
    onReadChapterAloud: () -> Unit,
    onStopSpeaking: () -> Unit,
    onScrollConsumed: () -> Unit,
) {
    val listState = rememberLazyListState()
    val book = state.currentBook

    LaunchedEffect(book?.id, state.currentChapter, state.scrollToVerse) {
        val targetVerse = state.scrollToVerse
        if (targetVerse != null) {
            val idx = state.chapterVerses.indexOfFirst { it.verse >= targetVerse }
            if (idx >= 0) {
                listState.animateScrollToItem(idx + 1)
            }
            onScrollConsumed()
        } else {
            listState.scrollToItem(0)
        }
    }

    val notesByVerseKey = state.notes.groupBy { it.verseKey }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Editorial Top Bar
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.clickable(onClick = onOpenBookPicker),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (book != null) "${book.name} ${state.currentChapter}" else "Biblia Pura",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Elegir libro y capítulo",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = if (state.voiceHardware.isSpeakingTts) onStopSpeaking else onReadChapterAloud,
                ) {
                    Icon(
                        imageVector = if (state.voiceHardware.isSpeakingTts) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                        contentDescription = if (state.voiceHardware.isSpeakingTts) "Detener lectura" else "Escuchar capítulo",
                        tint = if (state.voiceHardware.isSpeakingTts) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                IconButton(onClick = onOpenAppearance) {
                    Icon(
                        imageVector = Icons.Rounded.TextFields,
                        contentDescription = "Tema y tamaño de letra",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Búsqueda rápida",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Chapter Header
            item(key = "header_${book?.id}_${state.currentChapter}") {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    if (book != null) {
                        Text(
                            text = "${book.category.uppercase()} · ${if (book.testament == "AT") "ANTIGUO TESTAMENTO" else "NUEVO TESTAMENTO"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${book.name} ${state.currentChapter}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Texto Crítico fiel a manuscritos antiguos · Sin añadidos de copistas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Omitted manuscript notes banner (for chapters like Juan 8 where 8:1-11 is omitted)
            if (state.preferences.showManuscriptNotes && state.chapterOmittedNotes.isNotEmpty()) {
                items(
                    items = state.chapterOmittedNotes,
                    key = { "omit_${it.id}" },
                ) { omitted ->
                    OmittedManuscriptCard(omitted)
                }
            }

            // Scripture Verses
            items(
                items = state.chapterVerses,
                key = { "v_${it.bookId}_${it.chapter}_${it.verse}" },
            ) { verse ->
                val isFav = state.favorites.containsKey(verse.verseKey)
                val hlColor = HighlightColor.fromKey(state.highlights[verse.verseKey]?.colorKey)
                val verseNotes = notesByVerseKey[verse.verseKey].orEmpty()

                VerseRow(
                    verse = verse,
                    fontSizeSp = state.preferences.fontSizeSp,
                    isFavorite = isFav,
                    highlightColor = hlColor,
                    noteCount = verseNotes.size,
                    readingTheme = state.readingTheme,
                    onClick = { onSelectVerse(verse) },
                )
            }

            // Previous / Next Chapter Navigation Footer
            item(key = "chapter_nav_footer") {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onPrevChapter,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anterior")
                    }

                    Text(
                        text = if (book != null) "${state.currentChapter} / ${book.chapterCount}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedButton(
                        onClick = onNextChapter,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Siguiente")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseRow(
    verse: Verse,
    fontSizeSp: Float,
    isFavorite: Boolean,
    highlightColor: HighlightColor?,
    noteCount: Int,
    readingTheme: com.bibliapura.app.model.ReadingTheme,
    onClick: () -> Unit,
) {
    val bgColor = highlightColor?.toDisplayTint(readingTheme) ?: MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = primaryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = (fontSizeSp * 0.68f).sp,
                        baselineShift = BaselineShift.Superscript,
                    ),
                ) {
                    append("${verse.verse} ")
                }
                withStyle(
                    SpanStyle(
                        color = textColor,
                        fontFamily = ScriptureFontFamily,
                        fontSize = fontSizeSp.sp,
                    ),
                ) {
                    append(verse.text)
                }
            },
            lineHeight = (fontSizeSp * 1.58f).sp,
        )

        if (isFavorite || noteCount > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isFavorite) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Favorito",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Favorito",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (noteCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Notas",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (noteCount == 1) "1 nota" else "$noteCount notas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OmittedManuscriptCard(note: OmittedNote) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Nota de manuscritos · ${note.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = note.manuscripts,
                style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
