package com.bibliapura.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.bibliapura.app.domain.BibleQueryParser
import com.bibliapura.app.model.SearchResult
import com.bibliapura.app.ui.BibliaUiState
import com.bibliapura.app.ui.theme.ScriptureFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FastSearchScreen(
    state: BibliaUiState,
    onQueryChange: (String) -> Unit,
    onQuerySubmit: (String) -> Unit,
    onTestamentFilterChange: (String?) -> Unit,
    onOpenResult: (bookId: Int, chapter: Int, verse: Int?) -> Unit,
    onOpenLiveVoice: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Búsqueda Rápida",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Cita directa («Jn 3:16», «Sal 23») o palabras clave en toda la Biblia",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Ej. Juan 3:16, Salmo 23, amor y paz…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar")
                        }
                    }
                    IconButton(onClick = onOpenLiveVoice) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Buscar por voz en vivo",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onQuerySubmit(state.searchQuery) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Testament Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = state.searchTestamentFilter == null,
                onClick = { onTestamentFilterChange(null) },
                label = { Text("Toda la Biblia") },
            )
            FilterChip(
                selected = state.searchTestamentFilter == "AT",
                onClick = { onTestamentFilterChange("AT") },
                label = { Text("Antiguo T.") },
            )
            FilterChip(
                selected = state.searchTestamentFilter == "NT",
                onClick = { onTestamentFilterChange("NT") },
                label = { Text("Nuevo T.") },
            )
        }

        if (state.searchQuery.isNotBlank() && state.searchDurationMs > 0L) {
            val count = if (state.directJumpPreview != null) {
                state.directJumpVerses.size
            } else {
                state.searchResults.size
            }
            Text(
                text = "$count resultado(s) en ${state.searchDurationMs} ms",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Direct Scripture Reference Jump Card
            val jump = state.directJumpPreview
            if (jump != null) {
                item(key = "direct_jump") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onQuerySubmit(state.searchQuery)
                                onOpenResult(jump.bookId, jump.chapter, jump.startVerse)
                            },
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val refLabel = buildString {
                                    append("${jump.bookName} ${jump.chapter}")
                                    if (jump.startVerse != null) {
                                        append(":${jump.startVerse}")
                                        if (jump.endVerse != null && jump.endVerse != jump.startVerse) {
                                            append("–${jump.endVerse}")
                                        }
                                    }
                                }
                                Text(
                                    text = "Ir directo a $refLabel",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            if (state.directJumpVerses.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                state.directJumpVerses.take(3).forEach { v ->
                                    Text(
                                        text = "${v.verse}. ${v.text}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 3,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            } else {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Toca para abrir el capítulo (si el versículo fue omitido por crítica textual, verás la nota de manuscritos).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Empty-query suggestions & recent searches
            if (state.searchQuery.isBlank()) {
                if (state.recentSearches.isNotEmpty()) {
                    item(key = "recent_header") {
                        Text(
                            text = "Búsquedas recientes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.recentSearches.forEach { term ->
                                AssistChip(
                                    onClick = { onQueryChange(term) },
                                    label = { Text(term) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                item(key = "quick_examples") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Accesos rápidos",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val quickPrompts = listOf(
                        "Génesis 1:1",
                        "Salmo 23",
                        "Juan 3:16",
                        "Romanos 8:28",
                        "1 Juan 5:7",
                        "Apocalipsis 21:4",
                        "amor y misericordia",
                        "fe y esperanza",
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickPrompts.forEach { sample ->
                            AssistChip(
                                onClick = { onQueryChange(sample) },
                                label = { Text(sample) },
                            )
                        }
                    }
                }
            }

            // Full-Text FTS4 Results
            items(
                items = state.searchResults,
                key = { "sr_${it.verseKey}" },
            ) { item ->
                SearchResultCard(
                    result = item,
                    query = state.searchQuery,
                    onClick = {
                        onQuerySubmit(state.searchQuery)
                        onOpenResult(item.bookId, item.chapter, item.verse)
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchResult,
    query: String,
    onClick: () -> Unit,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val tokens = BibleQueryParser.normalize(query).split(" ").filter { it.length >= 2 }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = result.reference,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = result.testament,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = buildAnnotatedString {
                    val words = result.text.split(" ")
                    words.forEachIndexed { idx, word ->
                        val normWord = BibleQueryParser.normalize(word)
                        val isMatch = tokens.any { tok -> normWord.startsWith(tok) }
                        if (isMatch) {
                            withStyle(
                                SpanStyle(
                                    color = highlightColor,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = ScriptureFontFamily,
                                ),
                            ) {
                                append(word)
                            }
                        } else {
                            withStyle(SpanStyle(fontFamily = ScriptureFontFamily)) {
                                append(word)
                            }
                        }
                        if (idx < words.lastIndex) append(" ")
                    }
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
