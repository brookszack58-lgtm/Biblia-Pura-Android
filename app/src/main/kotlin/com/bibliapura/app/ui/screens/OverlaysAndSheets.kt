package com.bibliapura.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bibliapura.app.domain.BibleQueryParser
import com.bibliapura.app.model.AppPalette
import com.bibliapura.app.model.Book
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.SearchResult
import com.bibliapura.app.model.Verse
import com.bibliapura.app.ui.BibliaUiState
import com.bibliapura.app.ui.theme.LiveCoralEnd
import com.bibliapura.app.ui.theme.LiveCrimson
import com.bibliapura.app.ui.theme.ScriptureFontFamily
import com.bibliapura.app.ui.theme.toSpec
import com.bibliapura.app.ui.theme.toSwatchColor

/**
 * "En Vivo" real-time conversational voice assistant sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveVoiceSheet(
    state: BibliaUiState,
    onDismiss: () -> Unit,
    onToggleMic: () -> Unit,
    onSubmitTypedPhrase: (String) -> Unit,
    onOpenPassage: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onSpeakPassage: (String) -> Unit,
    onToggleFavorite: (bookId: Int, chapter: Int, verse: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var typedPhrase by remember { mutableStateOf("") }
    val hw = state.voiceHardware
    val liveBrush = Brush.horizontalGradient(listOf(LiveCrimson, LiveCoralEnd))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (hw.isLiveLoopActive) liveBrush else Brush.horizontalGradient(
                                listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (hw.isLiveLoopActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hw.isLiveLoopActive) "EN VIVO" else "VOZ EN PAUSA",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hw.isLiveLoopActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar modo en vivo")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Text(
                        text = hw.statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(42.dp),
                    ) {
                        val weights = listOf(0.45f, 0.7f, 0.9f, 1.0f, 0.85f, 1.0f, 0.8f, 0.65f, 0.45f)
                        weights.forEach { w ->
                            val targetHeight = if (hw.isListening) {
                                (10f + hw.rmsLevel * 30f * w).dp
                            } else if (hw.isLiveLoopActive) {
                                (10f * w + 4f).dp
                            } else {
                                6.dp
                            }
                            val animH by animateDpAsState(
                                targetValue = targetHeight,
                                animationSpec = tween(durationMillis = 120),
                                label = "wave",
                            )
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(animH)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (hw.isLiveLoopActive) {
                                            Brush.verticalGradient(listOf(LiveCrimson, LiveCoralEnd))
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline),
                                            )
                                        },
                                    ),
                            )
                        }
                    }

                    if (hw.partialTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "«${hw.partialTranscript}»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onToggleMic,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hw.isLiveLoopActive) LiveCrimson else MaterialTheme.colorScheme.primary,
                        ),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Icon(
                            imageVector = if (hw.isLiveLoopActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (hw.isLiveLoopActive) "Pausar escucha en vivo" else "Activar escucha en vivo")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (state.liveInstantPreview.isNotEmpty()) {
                    item(key = "live_preview_hdr") {
                        Text(
                            text = "Detectado mientras hablas…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(state.liveInstantPreview, key = { "inst_${it.verseKey}" }) { item ->
                        LivePassageCard(
                            item = item,
                            isFavorite = state.favorites.containsKey(item.verseKey),
                            onOpen = {
                                onDismiss()
                                onOpenPassage(item.bookId, item.chapter, item.verse)
                            },
                            onSpeak = { onSpeakPassage("${item.reference}. ${item.text}") },
                            onFavorite = { onToggleFavorite(item.bookId, item.chapter, item.verse) },
                        )
                    }
                }

                if (state.liveVoiceFeed.isEmpty() && state.liveInstantPreview.isEmpty()) {
                    item(key = "voice_tips") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Habla con naturalidad mientras conversas",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Ejemplos que entiende al instante:\n• «Búscame 1 Juan 5:7»\n• «Qué dice el Salmo veintitrés»\n• «Primera de Corintios trece del cuatro al ocho»\n• «Versículos sobre la paz y el perdón»\n• «Ábrelo», «Siguiente capítulo» o «Léelo en voz alta»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                items(state.liveVoiceFeed, key = { "evt_${it.id}" }) { event ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Tú: «${event.spokenText}»",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = event.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }

                        if (event.alternateRefs.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                event.alternateRefs.take(2).forEach { alt ->
                                    AssistChip(
                                        onClick = {
                                            onDismiss()
                                            onOpenPassage(alt.bookId, alt.chapter, alt.startVerse)
                                        },
                                        label = { Text("¿Quisiste decir ${alt.formatReference()}?") },
                                    )
                                }
                            }
                        }

                        event.passages.forEach { hit ->
                            LivePassageCard(
                                item = hit,
                                isFavorite = state.favorites.containsKey(hit.verseKey),
                                onOpen = {
                                    onDismiss()
                                    onOpenPassage(hit.bookId, hit.chapter, hit.verse)
                                },
                                onSpeak = { onSpeakPassage("${hit.reference}. ${hit.text}") },
                                onFavorite = { onToggleFavorite(hit.bookId, hit.chapter, hit.verse) },
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp, top = 6.dp),
            ) {
                OutlinedTextField(
                    value = typedPhrase,
                    onValueChange = { typedPhrase = it },
                    placeholder = { Text("O escribe: «búscame 1 Juan 5:7»…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (typedPhrase.isNotBlank()) {
                            onSubmitTypedPhrase(typedPhrase)
                            typedPhrase = ""
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Enviar frase",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun LivePassageCard(
    item: SearchResult,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onSpeak: () -> Unit,
    onFavorite: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = item.reference,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Escuchar versículo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onFavorite, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Toca para abrir el capítulo completo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookChapterPickerSheet(
    books: List<Book>,
    currentBook: Book?,
    onSelect: (bookId: Int, chapter: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var testamentFilter by remember { mutableStateOf("ALL") }
    var filterQuery by remember { mutableStateOf("") }
    var pickedBook by remember { mutableStateOf<Book?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 16.dp),
        ) {
            val selected = pickedBook
            if (selected == null) {
                Text(
                    text = "Libros de la Biblia (66)",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Filtrar libro (ej. Salmos, Mateo, Apocalipsis)…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = testamentFilter == "ALL",
                        onClick = { testamentFilter = "ALL" },
                        label = { Text("Todos (66)") },
                    )
                    FilterChip(
                        selected = testamentFilter == "AT",
                        onClick = { testamentFilter = "AT" },
                        label = { Text("Antiguo (39)") },
                    )
                    FilterChip(
                        selected = testamentFilter == "NT",
                        onClick = { testamentFilter = "NT" },
                        label = { Text("Nuevo (27)") },
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                val normFilter = BibleQueryParser.normalize(filterQuery)
                val filtered = books.filter { b ->
                    (testamentFilter == "ALL" || b.testament == testamentFilter) &&
                        (normFilter.isEmpty() || b.nameNorm.contains(normFilter) || b.aliases.any { it.contains(normFilter) })
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(filtered, key = { it.id }) { book ->
                        val isCurrent = book.id == currentBook?.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (book.chapterCount == 1) {
                                        onSelect(book.id, 1)
                                    } else {
                                        pickedBook = book
                                    }
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (book.testament == "AT") {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                ) {
                                    Text(
                                        text = book.testament,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (book.testament == "AT") {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = book.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${book.chapterCount} cap.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { pickedBook = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver a libros")
                    }
                    Text(
                        text = "${selected.name} · Elige capítulo",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val chapters = (1..selected.chapterCount).toList()
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 62.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(chapters) { ch ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .height(50.dp)
                                .clickable { onSelect(selected.id, ch) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseActionSheet(
    verse: Verse,
    bookName: String,
    isFavorite: Boolean,
    currentHighlight: HighlightColor?,
    existingNoteText: String,
    existingNoteId: String?,
    crossRefCount: Int,
    onToggleFavorite: () -> Unit,
    onSelectHighlight: (HighlightColor?) -> Unit,
    onSaveNote: (String, String?) -> Unit,
    onOpenCrossReferences: () -> Unit,
    onOpenOriginalStudy: () -> Unit,
    onOpenShareCard: () -> Unit,
    onSpeakVerse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var noteDraft by remember(verse.verseKey, existingNoteText) { mutableStateOf(existingNoteText) }
    val reference = "$bookName ${verse.chapter}:${verse.verse}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = reference,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = verse.text,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 4,
            )

            verse.footnote?.let { fn ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nota de traducción: $fn",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Deep Study & Share Cards Row: Cross-References · Original Hebrew/Greek · HD Verse Card
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenCrossReferences),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    ) {
                        Text(
                            text = if (crossRefCount > 0) "Referencias ($crossRefCount)" else "Referencias",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        Text(
                            text = "Cruzadas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenOriginalStudy),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    ) {
                        Text(
                            text = if (verse.isHebrew) "Hebreo" else "Griego",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                        )
                        Text(
                            text = "Original + Strong",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenShareCard),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    ) {
                        Text(
                            text = "Tarjeta",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "Imagen HD",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Subrayar con color vivo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HighlightColor.entries.forEach { color ->
                    val selected = color == currentHighlight
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color.toSwatchColor())
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { onSelectHighlight(if (selected) null else color) },
                    )
                }
                if (currentHighlight != null) {
                    OutlinedButton(
                        onClick = { onSelectHighlight(null) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Quitar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFavorite) "En favoritos" else "Favorito")
                }

                IconButton(onClick = onSpeakVerse) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Escuchar")
                }

                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText(reference, "$reference — ${verse.text}"))
                    },
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar")
                }

                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "$reference\n«${verse.text}»")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Compartir versículo"))
                    },
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Compartir")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("Nota personal sobre $reference") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onSaveNote(noteDraft, existingNoteId)
                    onDismiss()
                },
                enabled = noteDraft.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
            ) {
                Text(if (existingNoteId != null) "Actualizar nota" else "Guardar nota personal")
            }
        }
    }
}

/**
 * Upgraded Palette Studio & Night Mode sheet with 6 vibrant color palettes,
 * dedicated Night Mode toggle card, live font slider, and manuscript notes switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingAppearanceSheet(
    currentPalette: AppPalette,
    isDarkMode: Boolean,
    fontSizeSp: Float,
    showManuscriptNotes: Boolean,
    onSelectPalette: (AppPalette) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleManuscriptNotes: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Text(
                text = "Paletas de Colores y Modo Noche",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Personaliza el estilo con colores vivos para día o noche",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Prominent Dedicated Night Mode Toggle Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSetDarkMode(!isDarkMode) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDarkMode) "Modo Noche activado" else "Modo Día activado",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = if (isDarkMode) {
                                "Fondo oscuro profundo con acentos vivos"
                            } else {
                                "Activa el modo noche para leer sin cansar la vista"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = onSetDarkMode,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Elige tu paleta de colores",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            // 6 Vivid Palette Cards in a 2-column grid
            val palettes = AppPalette.entries
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                palettes.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        pair.forEach { pal ->
                            val spec = pal.toSpec()
                            val selected = pal == currentPalette
                            val grad = if (isDarkMode) spec.heroGradientDark else spec.heroGradientLight

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) spec.previewPrimary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clickable { onSelectPalette(pal) },
                            ) {
                                Column {
                                    // Live gradient preview header
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .background(Brush.horizontalGradient(grad))
                                            .padding(horizontal = 10.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.align(Alignment.CenterStart),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(spec.previewPrimary)
                                                    .border(1.5.dp, Color.White, CircleShape),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(spec.previewSecondary)
                                                    .border(1.5.dp, Color.White, CircleShape),
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Paleta activa",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .align(Alignment.CenterEnd),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = pal.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = pal.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Tamaño de letra: ${fontSizeSp.toInt()} pt",
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = fontSizeSp,
                onValueChange = onFontSizeChange,
                valueRange = 14f..28f,
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mostrar avisos de manuscritos",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Explica brevemente cuando un versículo fue omitido por no figurar en manuscritos antiguos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = showManuscriptNotes,
                    onCheckedChange = onToggleManuscriptNotes,
                )
            }
        }
    }
}
