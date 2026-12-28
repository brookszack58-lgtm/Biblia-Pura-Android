package com.bibliapura.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.ui.BibliaViewModel
import com.bibliapura.app.ui.MainTab
import com.bibliapura.app.ui.screens.AccountSyncScreen
import com.bibliapura.app.ui.screens.BookChapterPickerSheet
import com.bibliapura.app.ui.screens.CrossReferencesSheet
import com.bibliapura.app.ui.screens.FastSearchScreen
import com.bibliapura.app.ui.screens.LiveVoiceSheet
import com.bibliapura.app.ui.screens.OriginalLanguageStudySheet
import com.bibliapura.app.ui.screens.ReaderScreen
import com.bibliapura.app.ui.screens.ReadingAppearanceSheet
import com.bibliapura.app.ui.screens.ShareVerseCardSheet
import com.bibliapura.app.ui.screens.StudyHubScreen
import com.bibliapura.app.ui.screens.VerseActionSheet
import com.bibliapura.app.ui.theme.BibliaPuraTheme
import com.bibliapura.app.ui.theme.LiveCoralEnd
import com.bibliapura.app.ui.theme.LiveCrimson

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BibliaPuraApp()
        }
    }
}

@Composable
private fun BibliaPuraApp(viewModel: BibliaViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.openLiveVoiceSheet(autoStartMic = granted)
    }

    fun launchLiveVoice() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.openLiveVoiceSheet(autoStartMic = true)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BibliaPuraTheme(
        palette = state.activePalette,
        isDarkMode = state.isDarkMode,
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (!state.isLoading) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.horizontalGradient(listOf(LiveCrimson, LiveCoralEnd)))
                            .clickable { launchLiveVoice() },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Modo En Vivo",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "En Vivo",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    MainTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            MainTab.READER -> Icons.Rounded.AutoStories
                            MainTab.SEARCH -> Icons.Rounded.Search
                            MainTab.STUDY -> Icons.Rounded.Bookmarks
                            MainTab.ACCOUNT -> Icons.Rounded.AccountCircle
                        }
                        NavigationBarItem(
                            selected = state.activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else {
                    when (state.activeTab) {
                        MainTab.READER -> ReaderScreen(
                            state = state,
                            onOpenBookPicker = { viewModel.setBookPickerOpen(true) },
                            onOpenSearch = { viewModel.selectTab(MainTab.SEARCH) },
                            onOpenAppearance = { viewModel.setAppearanceSheetOpen(true) },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onPrevChapter = { viewModel.goToPreviousChapter() },
                            onNextChapter = { viewModel.goToNextChapter() },
                            onToggleCurrentChapterRead = {
                                val b = state.currentBook
                                if (b != null) viewModel.toggleChapterRead(b.id, state.currentChapter)
                            },
                            onOpenDailyVerse = { bId, ch, v -> viewModel.openPassage(bId, ch, v) },
                            onShareDailyVerseCard = { ref, txt -> viewModel.openShareCard(ref, txt) },
                            onDismissDailyVerse = { viewModel.dismissDailyVerseBanner() },
                            onSelectVerse = { viewModel.selectVerseForActions(it) },
                            onReadChapterAloud = { viewModel.readCurrentChapterAloud() },
                            onStopSpeaking = { viewModel.stopSpeaking() },
                            onScrollConsumed = { viewModel.consumeScrollTarget() },
                        )

                        MainTab.SEARCH -> FastSearchScreen(
                            state = state,
                            onQueryChange = { viewModel.onSearchQueryChanged(it) },
                            onQuerySubmit = { viewModel.onSearchSubmitted(it) },
                            onTestamentFilterChange = { viewModel.setSearchTestamentFilter(it) },
                            onOpenResult = { bId, ch, v -> viewModel.openPassage(bId, ch, v) },
                            onOpenLiveVoice = { launchLiveVoice() },
                        )

                        MainTab.STUDY -> StudyHubScreen(
                            state = state,
                            onOpenVerse = { bId, ch, v -> viewModel.openPassage(bId, ch, v) },
                            onSelectReadingPlan = { viewModel.selectReadingPlan(it) },
                            onToggleChapterRead = { bId, ch -> viewModel.toggleChapterRead(bId, ch) },
                            onShuffleDailyVerse = { viewModel.shuffleDailyVerse() },
                            onShareDailyVerseCard = { ref, txt -> viewModel.openShareCard(ref, txt) },
                            onRemoveFavorite = { bId, ch, v -> viewModel.toggleFavoriteByCoords(bId, ch, v) },
                            onDeleteNote = { viewModel.deleteNote(it) },
                        )

                        MainTab.ACCOUNT -> AccountSyncScreen(
                            state = state,
                            onUpdateLocalName = { viewModel.updateLocalName(it) },
                            onSignInCloud = { email, pass -> viewModel.signInCloud(email, pass) },
                            onRegisterCloud = { name, email, pass -> viewModel.registerCloud(name, email, pass) },
                            onSignOut = { viewModel.signOut() },
                            onSyncNow = { viewModel.triggerCloudSync() },
                            onExportBackup = { cb -> viewModel.exportBackupJson(cb) },
                            onImportBackup = { json -> viewModel.importBackupJson(json) },
                            onOpenOmittedPassage = { bId, ch -> viewModel.openPassage(bId, ch) },
                        )
                    }
                }
            }
        }

        if (state.isBookPickerOpen) {
            BookChapterPickerSheet(
                books = state.books,
                currentBook = state.currentBook,
                onSelect = { bookId, ch -> viewModel.openPassage(bookId, ch) },
                onDismiss = { viewModel.setBookPickerOpen(false) },
            )
        }

        if (state.isAppearanceSheetOpen) {
            ReadingAppearanceSheet(
                currentPalette = state.activePalette,
                isDarkMode = state.isDarkMode,
                fontSizeSp = state.preferences.fontSizeSp,
                showManuscriptNotes = state.preferences.showManuscriptNotes,
                onSelectPalette = { viewModel.selectPalette(it) },
                onSetDarkMode = { viewModel.setDarkMode(it) },
                onFontSizeChange = { viewModel.updateFontSize(it) },
                onToggleManuscriptNotes = { viewModel.toggleManuscriptNotes(it) },
                onDismiss = { viewModel.setAppearanceSheetOpen(false) },
            )
        }

        val selectedVerse = state.selectedVerseForActions
        if (selectedVerse != null) {
            val bName = state.currentBook?.name.orEmpty()
            val existingNote = state.notes.firstOrNull { it.verseKey == selectedVerse.verseKey }
            VerseActionSheet(
                verse = selectedVerse,
                bookName = bName,
                isFavorite = state.favorites.containsKey(selectedVerse.verseKey),
                currentHighlight = HighlightColor.fromKey(state.highlights[selectedVerse.verseKey]?.colorKey),
                existingNoteText = existingNote?.content.orEmpty(),
                existingNoteId = existingNote?.id,
                crossRefCount = state.selectedVerseCrossRefCount,
                onToggleFavorite = { viewModel.toggleFavorite(selectedVerse) },
                onSelectHighlight = { viewModel.setHighlight(selectedVerse, it) },
                onSaveNote = { content, id -> viewModel.saveNote(selectedVerse, content, id) },
                onOpenCrossReferences = { viewModel.openCrossReferences(selectedVerse) },
                onOpenOriginalStudy = { viewModel.openOriginalStudy(selectedVerse) },
                onOpenShareCard = {
                    viewModel.openShareCard("$bName ${selectedVerse.chapter}:${selectedVerse.verse}", selectedVerse.text)
                },
                onSpeakVerse = {
                    viewModel.speakPassage("$bName ${selectedVerse.chapter}:${selectedVerse.verse}. ${selectedVerse.text}")
                },
                onDismiss = { viewModel.selectVerseForActions(null) },
            )
        }

        val crossRefVerse = state.crossRefVerse
        if (crossRefVerse != null) {
            CrossReferencesSheet(
                sourceVerse = crossRefVerse,
                sourceBookName = state.crossRefBookName,
                crossReferences = state.crossReferences,
                onOpenReference = { bId, ch, v -> viewModel.openPassage(bId, ch, v) },
                onDismiss = { viewModel.closeCrossReferences() },
            )
        }

        val origVerse = state.originalStudyVerse
        if (origVerse != null) {
            OriginalLanguageStudySheet(
                verse = origVerse,
                bookName = state.originalStudyBookName,
                tokens = state.originalWordTokens,
                fullTransliteration = state.originalTransliteration,
                selectedWord = state.selectedOriginalWord,
                lexiconMatches = state.lexiconEntriesForWord,
                lexiconSearchQuery = state.lexiconSearchQuery,
                lexiconSearchResults = state.lexiconSearchResults,
                onSelectWord = { viewModel.selectOriginalWord(it) },
                onLexiconSearchChange = { viewModel.onLexiconSearchChanged(it) },
                onDismiss = { viewModel.closeOriginalStudy() },
            )
        }

        val cardTarget = state.shareCardTarget
        if (cardTarget != null) {
            ShareVerseCardSheet(
                target = cardTarget,
                initialPalette = state.activePalette,
                initialDarkStyle = state.isDarkMode,
                onDismiss = { viewModel.closeShareCard() },
            )
        }

        if (state.isLiveVoiceSheetOpen) {
            LiveVoiceSheet(
                state = state,
                onDismiss = { viewModel.closeLiveVoiceSheet() },
                onToggleMic = { viewModel.toggleLiveListening() },
                onSubmitTypedPhrase = { viewModel.submitTypedLiveVoicePhrase(it) },
                onOpenPassage = { bId, ch, v -> viewModel.openPassage(bId, ch, v) },
                onSpeakPassage = { viewModel.speakPassage(it) },
                onToggleFavorite = { bId, ch, v -> viewModel.toggleFavoriteByCoords(bId, ch, v) },
            )
        }
    }
}
