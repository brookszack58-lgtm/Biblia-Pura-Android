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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.bibliapura.app.ui.theme.LocalVisualTheme
import com.bibliapura.app.ui.theme.ScriptureFontFamily
import com.bibliapura.app.ui.theme.toDisplayTint

@Composable
fun ReaderScreen(
    state: BibliaUiState,
    onOpenBookPicker: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAppearance: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onToggleCurrentChapterRead: () -> Unit,
    onOpenDailyVerse: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onShareDailyVerseCard: (reference: String, text: String) -> Unit,
    onDismissDailyVerse: () -> Unit,
    onSelectVerse: (Verse) -> Unit,
    onReadChapterAloud: () -> Unit,
    onStopSpeaking: () -> Unit,
    onScrollConsumed: () -> Unit,
) {
    val listState = rememberLazyListState()
    val book = state.currentBook
    val visualTheme = LocalVisualTheme.current
    val heroColors = if (visualTheme.isDarkMode) {
        visualTheme.spec.heroGradientDark
    } else {
        visualTheme.spec.heroGradientLight
    }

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
        // Vibrant Top Bar with 1-tap Night Mode & Palette Switcher
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.horizontalGradient(heroColors))
                        .clickable(onClick = onOpenBookPicker)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (book != null) "${book.name} ${state.currentChapter}" else "Biblia Pura",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Elegir libro y capítulo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 1-Tap Modo Noche Toggle
                IconButton(onClick = onToggleDarkMode) {
                    Icon(
                        imageVector = if (state.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (state.isDarkMode) "Cambiar a modo día" else "Activar modo noche",
                        tint = if (state.isDarkMode) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }

                // Vivid Color Palettes & Typography
                IconButton(onClick = onOpenAppearance) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Paletas de colores y texto",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                // TTS Audio Read Aloud
                IconButton(
                    onClick = if (state.voiceHardware.isSpeakingTts) onStopSpeaking else onReadChapterAloud,
                ) {
                    Icon(
                        imageVector = if (state.voiceHardware.isSpeakingTts) {
                            Icons.Rounded.StopCircle
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (state.voiceHardware.isSpeakingTts) "Detener lectura" else "Escuchar capítulo",
                        tint = if (state.voiceHardware.isSpeakingTts) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Compact Versículo del Día banner (dismissible, 1 tap to read or share HD card)
            val daily = state.dailyVerse
            if (state.showDailyVerseBanner && daily != null) {
                item(key = "reader_daily_verse") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "VERSÍCULO DEL DÍA · ${daily.reference}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onShareDailyVerseCard(daily.reference, daily.text) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = "Crear tarjeta",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onDismissDailyVerse,
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Ocultar",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = "«${daily.text}»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 3,
                                modifier = Modifier
                                    .clickable { onOpenDailyVerse(daily.bookId, daily.chapter, daily.verse) }
                                    .padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // Vibrant Gradient Chapter Hero Banner
            item(key = "header_${book?.id}_${state.currentChapter}") {
                if (book != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(heroColors))
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = if (book.testament == "AT") "ANTIGUO TESTAMENTO" else "NUEVO TESTAMENTO",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    text = book.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${book.name} ${state.currentChapter}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.22f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Texto Crítico fiel a manuscritos antiguos · Sin añadidos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.95f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
                    isDarkMode = state.isDarkMode,
                    onClick = { onSelectVerse(verse) },
                )
            }

            // Reading Plan Check-Off + Vibrant Chapter Navigation Footer
            item(key = "chapter_nav_footer") {
                val chapterKey = if (book != null) "${book.id}:${state.currentChapter}" else ""
                val isChapterRead = chapterKey in state.readingPlanStats.readChapterKeys

                Spacer(modifier = Modifier.height(18.dp))
                OutlinedButton(
                    onClick = onToggleCurrentChapterRead,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = if (isChapterRead) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isChapterRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isChapterRead) "Capítulo marcado como leído ✓" else "Marcar capítulo como leído (Plan)",
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onPrevChapter,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anterior")
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (book != null) "Cap. ${state.currentChapter} / ${book.chapterCount}" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }

                    Button(
                        onClick = onNextChapter,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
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
    isDarkMode: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = highlightColor?.toDisplayTint(isDarkMode) ?: Color.Transparent
    val primaryColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = primaryColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (fontSizeSp * 0.70f).sp,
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
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "Favorito",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Favorito",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (noteCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Notas",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (noteCount == 1) "1 nota" else "$noteCount notas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OmittedManuscriptCard(note: OmittedNote) {
    Card(
        shape = RoundedCornerShape(14.dp),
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
                        .size(9.dp)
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
