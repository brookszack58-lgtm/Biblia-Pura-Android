package com.bibliapura.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bibliapura.app.data.db.BibleDatabaseHelper
import com.bibliapura.app.data.db.UserStudyDatabaseHelper
import com.bibliapura.app.data.sync.CloudSyncEngine
import com.bibliapura.app.domain.BibleQueryParser
import com.bibliapura.app.domain.OriginalLanguageHelper
import com.bibliapura.app.domain.ReadingPlanEngine
import com.bibliapura.app.model.AppPalette
import com.bibliapura.app.model.Book
import com.bibliapura.app.model.CrossReferenceItem
import com.bibliapura.app.model.DailyVerse
import com.bibliapura.app.model.FavoriteItem
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.HighlightItem
import com.bibliapura.app.model.LexiconEntry
import com.bibliapura.app.model.LiveVoiceEvent
import com.bibliapura.app.model.NoteItem
import com.bibliapura.app.model.OmittedNote
import com.bibliapura.app.model.OriginalWordToken
import com.bibliapura.app.model.ParsedBibleIntent
import com.bibliapura.app.model.ReadingPlanStats
import com.bibliapura.app.model.ReadingPlanType
import com.bibliapura.app.model.ReadingPreferences
import com.bibliapura.app.model.SearchResult
import com.bibliapura.app.model.SyncStatusSummary
import com.bibliapura.app.model.UserAccount
import com.bibliapura.app.model.Verse
import com.bibliapura.app.model.VoiceAction
import com.bibliapura.app.voice.LiveVoiceController
import com.bibliapura.app.voice.LiveVoiceHardwareState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MainTab(val label: String) {
    READER("Lectura"),
    SEARCH("Buscar"),
    STUDY("Estudio"),
    ACCOUNT("Cuenta"),
}

data class ShareCardTarget(
    val reference: String,
    val verseText: String,
)

data class BibliaUiState(
    val isLoading: Boolean = true,
    val activeTab: MainTab = MainTab.READER,
    val books: List<Book> = emptyList(),
    val currentBook: Book? = null,
    val currentChapter: Int = 1,
    val scrollToVerse: Int? = null,
    val chapterVerses: List<Verse> = emptyList(),
    val chapterOmittedNotes: List<OmittedNote> = emptyList(),
    val allOmittedNotes: List<OmittedNote> = emptyList(),
    val metadata: Map<String, String> = emptyMap(),

    // Fast search state
    val searchQuery: String = "",
    val searchTestamentFilter: String? = null,
    val directJumpPreview: ParsedBibleIntent.PassageRef? = null,
    val directJumpVerses: List<SearchResult> = emptyList(),
    val searchResults: List<SearchResult> = emptyList(),
    val searchDurationMs: Long = 0L,
    val recentSearches: List<String> = emptyList(),

    // Personal study state (offline-first SQLite)
    val favorites: Map<String, FavoriteItem> = emptyMap(),
    val highlights: Map<String, HighlightItem> = emptyMap(),
    val notes: List<NoteItem> = emptyList(),
    val studyVersePreviews: Map<String, SearchResult> = emptyMap(),

    // Feature 1: Offline Cross-References
    val crossRefVerse: Verse? = null,
    val crossRefBookName: String = "",
    val crossReferences: List<CrossReferenceItem> = emptyList(),
    val selectedVerseCrossRefCount: Int = 0,

    // Feature 2: Original Hebrew (WLC) & Critical Greek (StatResGNT) + Strong's Lexicon
    val originalStudyVerse: Verse? = null,
    val originalStudyBookName: String = "",
    val originalWordTokens: List<OriginalWordToken> = emptyList(),
    val originalTransliteration: String = "",
    val selectedOriginalWord: OriginalWordToken? = null,
    val lexiconEntriesForWord: List<LexiconEntry> = emptyList(),
    val lexiconSearchQuery: String = "",
    val lexiconSearchResults: List<LexiconEntry> = emptyList(),

    // Feature 3: Daily Verse, Reading Plans, and HD Verse Card Share
    val dailyVerse: DailyVerse? = null,
    val showDailyVerseBanner: Boolean = true,
    val readingPlanStats: ReadingPlanStats = ReadingPlanStats(),
    val shareCardTarget: ShareCardTarget? = null,

    // Reading preferences, vivid palette & Night Mode
    val preferences: ReadingPreferences = ReadingPreferences(),
    val activePalette: AppPalette = AppPalette.ROYAL_SAPPHIRE,
    val isDarkMode: Boolean = false,

    // Account & cloud sync
    val account: UserAccount = UserAccount(),
    val syncStatus: SyncStatusSummary = SyncStatusSummary(),
    val snackbarMessage: String? = null,

    // Live Voice ("En Vivo") state
    val isLiveVoiceSheetOpen: Boolean = false,
    val voiceHardware: LiveVoiceHardwareState = LiveVoiceHardwareState(),
    val liveVoiceFeed: List<LiveVoiceEvent> = emptyList(),
    val liveInstantPreview: List<SearchResult> = emptyList(),

    // Active sheets
    val isBookPickerOpen: Boolean = false,
    val isAppearanceSheetOpen: Boolean = false,
    val selectedVerseForActions: Verse? = null,
)

class BibliaViewModel(application: Application) : AndroidViewModel(application) {

    private val bibleDb = BibleDatabaseHelper(application)
    private val userDb = UserStudyDatabaseHelper(application)
    private val syncEngine = CloudSyncEngine(application, userDb)

    private val _uiState = MutableStateFlow(BibliaUiState())
    val uiState: StateFlow<BibliaUiState> = _uiState.asStateFlow()

    private var maxVersesByChapter: Map<Pair<Int, Int>, Int> = emptyMap()
    private var searchJob: Job? = null
    private var partialLiveJob: Job? = null
    private var lexiconSearchJob: Job? = null
    private var dailyVerseOffset = 0

    private var lastVoiceBookId: Int? = null
    private var lastVoiceChapter: Int? = null
    private var lastVoiceRefAtMs: Long = 0L

    private val voiceController = LiveVoiceController(
        context = application,
        onFinalHypotheses = { hypotheses -> handleLiveVoiceHypotheses(hypotheses, isFinal = true) },
        onPartialHypotheses = { partials -> handleLiveVoiceHypotheses(partials, isFinal = false) },
    )

    init {
        viewModelScope.launch {
            voiceController.state.collect { hw ->
                _uiState.update { it.copy(voiceHardware = hw) }
            }
        }
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch(Dispatchers.IO) {
            val books = bibleDb.getAllBooks()
            maxVersesByChapter = bibleDb.getMaxVerseByBookChapter()
            val allOmitted = bibleDb.getAllOmittedNotes()
            val metadata = bibleDb.getMetadata()
            val (account, _) = userDb.getAccount()
            val prefs = userDb.getPreferences(account.uid)
            val recent = userDb.getRecentSearches()

            val targetBook = books.firstOrNull { it.id == prefs.bookId } ?: books.first()
            val targetChapter = prefs.chapter.coerceIn(1, targetBook.chapterCount)
            val verses = bibleDb.getChapterVerses(targetBook.id, targetChapter)
            val omitted = bibleDb.getOmittedNotes(targetBook.id, targetChapter)

            val studySnapshot = loadStudySnapshot(account.uid)
            val daily = loadDailyVerse(books, offset = 0)
            val planStats = loadReadingPlanStats(account.uid, books)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    books = books,
                    currentBook = targetBook,
                    currentChapter = targetChapter,
                    scrollToVerse = prefs.verse.takeIf { v -> v > 1 },
                    chapterVerses = verses,
                    chapterOmittedNotes = omitted,
                    allOmittedNotes = allOmitted,
                    metadata = metadata,
                    recentSearches = recent,
                    favorites = studySnapshot.favorites,
                    highlights = studySnapshot.highlights,
                    notes = studySnapshot.notes,
                    studyVersePreviews = studySnapshot.previews,
                    dailyVerse = daily,
                    readingPlanStats = planStats,
                    preferences = prefs,
                    activePalette = AppPalette.fromKey(prefs.paletteKey),
                    isDarkMode = prefs.isDarkMode || prefs.themeKey == "dark",
                    account = account,
                    syncStatus = syncEngine.currentStatus(),
                )
            }
        }
    }

    private fun loadDailyVerse(books: List<Book>, offset: Int): DailyVerse? {
        val today = LocalDate.now()
        val (bid, ch, v) = ReadingPlanEngine.pickDailyVerseCoord(today.dayOfYear + offset)
        val verseObj = bibleDb.getVerse(bid, ch, v) ?: return null
        val bookName = books.firstOrNull { it.id == bid }?.name ?: return null
        val fmt = DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es"))
        return DailyVerse(
            bookId = bid,
            bookName = bookName,
            chapter = ch,
            verse = v,
            text = verseObj.text,
            dateLabel = if (offset == 0) "Hoy · ${today.format(fmt)}" else "Inspiración bíblica",
        )
    }

    private fun loadReadingPlanStats(uid: String, books: List<Book>): ReadingPlanStats {
        val todayEpoch = LocalDate.now().toEpochDay()
        val (planKey, startEpoch) = userDb.getReadingPlanState(uid, todayEpoch)
        val plan = ReadingPlanType.fromKey(planKey)
        val readKeys = userDb.getReadChapterKeys(uid)
        val allPlanChapters = ReadingPlanEngine.getAllChaptersForPlan(plan, books)
        val planKeySet = allPlanChapters.map { it.chapterKey }.toHashSet()
        val completedInPlan = readKeys.count { it in planKeySet }

        val elapsedDays = (todayEpoch - startEpoch).coerceAtLeast(0L).toInt() + 1
        val currentDay = elapsedDays.coerceIn(1, plan.totalDays)
        val todayChapters = ReadingPlanEngine.getChaptersForDay(plan, currentDay, books, readKeys)
        val streak = ReadingPlanEngine.calculateStreak(userDb.getReadEpochDaysDesc(uid), todayEpoch)

        return ReadingPlanStats(
            activePlan = plan,
            currentDay = currentDay,
            totalChaptersInPlan = allPlanChapters.size,
            completedChaptersInPlan = completedInPlan,
            streakDays = streak,
            todayChapters = todayChapters,
            readChapterKeys = readKeys,
        )
    }

    private data class StudySnapshot(
        val favorites: Map<String, FavoriteItem>,
        val highlights: Map<String, HighlightItem>,
        val notes: List<NoteItem>,
        val previews: Map<String, SearchResult>,
    )

    private fun loadStudySnapshot(uid: String): StudySnapshot {
        val favs = userDb.getActiveFavorites(uid).associateBy { it.verseKey }
        val hls = userDb.getActiveHighlights(uid).associateBy { it.verseKey }
        val notes = userDb.getActiveNotes(uid)

        val keys = (favs.keys + hls.keys + notes.map { it.verseKey }).toSet()
        val booksById = bibleDb.getAllBooks().associateBy { it.id }
        val previews = mutableMapOf<String, SearchResult>()
        for (key in keys) {
            val parts = key.split(":")
            if (parts.size == 3) {
                val bid = parts[0].toIntOrNull() ?: continue
                val ch = parts[1].toIntOrNull() ?: continue
                val v = parts[2].toIntOrNull() ?: continue
                val verse = bibleDb.getVerse(bid, ch, v) ?: continue
                val book = booksById[bid] ?: continue
                previews[key] = SearchResult(
                    bookId = bid,
                    bookName = book.name,
                    bookShortName = book.shortName,
                    testament = book.testament,
                    chapter = ch,
                    verse = v,
                    text = verse.text,
                )
            }
        }
        return StudySnapshot(favs, hls, notes, previews)
    }

    // region Navigation & Reading

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openPassage(bookId: Int, chapter: Int, verse: Int? = null, switchToReader: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val book = bibleDb.getBook(bookId) ?: return@launch
            val safeChapter = chapter.coerceIn(1, book.chapterCount)
            val verses = bibleDb.getChapterVerses(book.id, safeChapter)
            val omitted = bibleDb.getOmittedNotes(book.id, safeChapter)

            val uid = _uiState.value.account.uid
            val updatedPrefs = _uiState.value.preferences.copy(
                ownerUid = uid,
                bookId = book.id,
                chapter = safeChapter,
                verse = verse ?: 1,
            )
            userDb.savePreferences(updatedPrefs, markDirty = true)

            _uiState.update {
                it.copy(
                    activeTab = if (switchToReader) MainTab.READER else it.activeTab,
                    currentBook = book,
                    currentChapter = safeChapter,
                    scrollToVerse = verse,
                    chapterVerses = verses,
                    chapterOmittedNotes = omitted,
                    preferences = updatedPrefs,
                    isBookPickerOpen = false,
                    crossRefVerse = null,
                    originalStudyVerse = null,
                    selectedVerseForActions = null,
                    syncStatus = syncEngine.currentStatus(),
                )
            }
        }
    }

    fun consumeScrollTarget() {
        _uiState.update { it.copy(scrollToVerse = null) }
    }

    fun goToNextChapter() {
        val state = _uiState.value
        val cur = state.currentBook ?: return
        if (state.currentChapter < cur.chapterCount) {
            openPassage(cur.id, state.currentChapter + 1)
        } else {
            val nextBook = state.books.firstOrNull { it.id == cur.id + 1 }
            if (nextBook != null) openPassage(nextBook.id, 1)
        }
    }

    fun goToPreviousChapter() {
        val state = _uiState.value
        val cur = state.currentBook ?: return
        if (state.currentChapter > 1) {
            openPassage(cur.id, state.currentChapter - 1)
        } else {
            val prevBook = state.books.firstOrNull { it.id == cur.id - 1 }
            if (prevBook != null) openPassage(prevBook.id, prevBook.chapterCount)
        }
    }

    fun setBookPickerOpen(open: Boolean) {
        _uiState.update { it.copy(isBookPickerOpen = open) }
    }

    fun setAppearanceSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isAppearanceSheetOpen = open) }
    }

    fun selectVerseForActions(verse: Verse?) {
        _uiState.update { it.copy(selectedVerseForActions = verse, selectedVerseCrossRefCount = 0) }
        if (verse != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val count = bibleDb.getCrossReferences(verse.bookId, verse.chapter, verse.verse).size
                _uiState.update { state ->
                    if (state.selectedVerseForActions?.verseKey == verse.verseKey) {
                        state.copy(selectedVerseCrossRefCount = count)
                    } else state
                }
            }
        }
    }

    fun selectPalette(palette: AppPalette) {
        val updated = _uiState.value.preferences.copy(
            ownerUid = _uiState.value.account.uid,
            paletteKey = palette.key,
        )
        _uiState.update {
            it.copy(
                activePalette = palette,
                preferences = updated,
                snackbarMessage = "Paleta: ${palette.label}",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            userDb.savePreferences(updated, markDirty = true)
            _uiState.update { it.copy(syncStatus = syncEngine.currentStatus()) }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        val updated = _uiState.value.preferences.copy(
            ownerUid = _uiState.value.account.uid,
            isDarkMode = enabled,
            themeKey = if (enabled) "dark" else "light",
        )
        _uiState.update {
            it.copy(
                isDarkMode = enabled,
                preferences = updated,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            userDb.savePreferences(updated, markDirty = true)
            _uiState.update { it.copy(syncStatus = syncEngine.currentStatus()) }
        }
    }

    fun toggleDarkMode() {
        setDarkMode(!_uiState.value.isDarkMode)
    }

    fun updateFontSize(sp: Float) {
        val clamped = sp.coerceIn(14f, 28f)
        val updated = _uiState.value.preferences.copy(
            ownerUid = _uiState.value.account.uid,
            fontSizeSp = clamped,
        )
        _uiState.update { it.copy(preferences = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            userDb.savePreferences(updated, markDirty = true)
        }
    }

    fun toggleManuscriptNotes(show: Boolean) {
        val updated = _uiState.value.preferences.copy(
            ownerUid = _uiState.value.account.uid,
            showManuscriptNotes = show,
        )
        _uiState.update { it.copy(preferences = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            userDb.savePreferences(updated, markDirty = true)
        }
    }

    // endregion

    // region Feature 1: Offline Cross-References

    fun openCrossReferences(verse: Verse) {
        val bookName = _uiState.value.books.firstOrNull { it.id == verse.bookId }?.name
            ?: _uiState.value.currentBook?.name.orEmpty()
        _uiState.update {
            it.copy(
                selectedVerseForActions = null,
                crossRefVerse = verse,
                crossRefBookName = bookName,
                crossReferences = emptyList(),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val refs = bibleDb.getCrossReferences(verse.bookId, verse.chapter, verse.verse)
            _uiState.update { it.copy(crossReferences = refs) }
        }
    }

    fun closeCrossReferences() {
        _uiState.update { it.copy(crossRefVerse = null, crossReferences = emptyList()) }
    }

    // endregion

    // region Feature 2: Original Hebrew (WLC) & Critical Greek (StatResGNT) + Strong's Lexicon

    fun openOriginalStudy(verse: Verse) {
        val bookName = _uiState.value.books.firstOrNull { it.id == verse.bookId }?.name
            ?: _uiState.value.currentBook?.name.orEmpty()
        val orig = verse.originalText.orEmpty()
        val tokens = OriginalLanguageHelper.tokenizeVerse(orig, verse.isHebrew)
        val translit = OriginalLanguageHelper.transliterateVerse(orig, verse.isHebrew)
        val firstWord = tokens.firstOrNull()

        _uiState.update {
            it.copy(
                selectedVerseForActions = null,
                originalStudyVerse = verse,
                originalStudyBookName = bookName,
                originalWordTokens = tokens,
                originalTransliteration = translit,
                selectedOriginalWord = firstWord,
                lexiconEntriesForWord = emptyList(),
                lexiconSearchQuery = "",
                lexiconSearchResults = emptyList(),
            )
        }
        if (firstWord != null) {
            lookupLexiconWord(firstWord, verse.isHebrew)
        }
    }

    fun closeOriginalStudy() {
        _uiState.update {
            it.copy(
                originalStudyVerse = null,
                originalWordTokens = emptyList(),
                selectedOriginalWord = null,
                lexiconEntriesForWord = emptyList(),
                lexiconSearchQuery = "",
                lexiconSearchResults = emptyList(),
            )
        }
    }

    fun selectOriginalWord(token: OriginalWordToken) {
        val verse = _uiState.value.originalStudyVerse ?: return
        _uiState.update { it.copy(selectedOriginalWord = token) }
        lookupLexiconWord(token, verse.isHebrew)
    }

    private fun lookupLexiconWord(token: OriginalWordToken, isHebrew: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val matches = bibleDb.lookupLexiconForWord(token.surface, isHebrew)
            _uiState.update { it.copy(lexiconEntriesForWord = matches) }
        }
    }

    fun onLexiconSearchChanged(query: String) {
        _uiState.update { it.copy(lexiconSearchQuery = query) }
        lexiconSearchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(lexiconSearchResults = emptyList()) }
            return
        }
        lexiconSearchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(100L)
            val res = bibleDb.searchLexicon(query)
            _uiState.update { it.copy(lexiconSearchResults = res) }
        }
    }

    // endregion

    // region Feature 3: Daily Verse, Reading Plans, and HD Verse Cards

    fun dismissDailyVerseBanner() {
        _uiState.update { it.copy(showDailyVerseBanner = false) }
    }

    fun shuffleDailyVerse() {
        dailyVerseOffset += 7
        viewModelScope.launch(Dispatchers.IO) {
            val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
            val next = loadDailyVerse(books, dailyVerseOffset)
            _uiState.update { it.copy(dailyVerse = next) }
        }
    }

    fun selectReadingPlan(plan: ReadingPlanType) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            val today = LocalDate.now().toEpochDay()
            userDb.setActiveReadingPlan(uid, plan.key, today)
            val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
            val stats = loadReadingPlanStats(uid, books)
            _uiState.update {
                it.copy(
                    readingPlanStats = stats,
                    snackbarMessage = "Plan activo: ${plan.title}",
                )
            }
        }
    }

    fun toggleChapterRead(bookId: Int, chapter: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            val today = LocalDate.now().toEpochDay()
            val markedRead = userDb.toggleChapterRead(uid, bookId, chapter, today)
            val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
            val stats = loadReadingPlanStats(uid, books)
            val bName = books.firstOrNull { it.id == bookId }?.name.orEmpty()
            _uiState.update {
                it.copy(
                    readingPlanStats = stats,
                    snackbarMessage = if (markedRead) {
                        "Capítulo completado: $bName $chapter"
                    } else {
                        "Desmarcado: $bName $chapter"
                    },
                )
            }
        }
    }

    fun openShareCard(reference: String, verseText: String) {
        _uiState.update {
            it.copy(
                selectedVerseForActions = null,
                shareCardTarget = ShareCardTarget(reference = reference, verseText = verseText),
            )
        }
    }

    fun closeShareCard() {
        _uiState.update { it.copy(shareCardTarget = null) }
    }

    // endregion

    // region Fast Search (< 5ms FTS4 + Smart Reference Parser)

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        runFastSearch(query, _uiState.value.searchTestamentFilter, saveHistory = false)
    }

    fun onSearchSubmitted(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        runFastSearch(query, _uiState.value.searchTestamentFilter, saveHistory = true)
    }

    fun setSearchTestamentFilter(filter: String?) {
        _uiState.update { it.copy(searchTestamentFilter = filter) }
        runFastSearch(_uiState.value.searchQuery, filter, saveHistory = false)
    }

    private fun runFastSearch(query: String, testamentFilter: String?, saveHistory: Boolean) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update {
                it.copy(
                    directJumpPreview = null,
                    directJumpVerses = emptyList(),
                    searchResults = emptyList(),
                    searchDurationMs = 0L,
                )
            }
            return
        }
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            if (!saveHistory) delay(70L)
            val t0 = System.nanoTime()
            val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
            if (maxVersesByChapter.isEmpty()) {
                maxVersesByChapter = bibleDb.getMaxVerseByBookChapter()
            }
            val parsed = BibleQueryParser.parse(query, books, maxVersesByChapter)

            var jumpRef: ParsedBibleIntent.PassageRef? = null
            var jumpVerses: List<SearchResult> = emptyList()
            var fullTextResults: List<SearchResult> = emptyList()

            when (parsed) {
                is ParsedBibleIntent.PassageRef -> {
                    jumpRef = parsed
                    val sv = parsed.startVerse ?: 1
                    val ev = parsed.endVerse ?: (parsed.startVerse ?: 3)
                    jumpVerses = bibleDb.getVersesInRange(parsed.bookId, parsed.chapter, sv, ev)
                }
                is ParsedBibleIntent.KeywordSearch -> {
                    fullTextResults = bibleDb.searchFullText(parsed.cleanedQuery, testamentFilter, limit = 90)
                }
                else -> {
                    fullTextResults = bibleDb.searchFullText(query, testamentFilter, limit = 90)
                }
            }

            if (saveHistory) {
                userDb.addRecentSearch(query)
            }
            val recent = if (saveHistory) userDb.getRecentSearches() else _uiState.value.recentSearches
            val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)

            _uiState.update {
                it.copy(
                    directJumpPreview = jumpRef,
                    directJumpVerses = jumpVerses,
                    searchResults = fullTextResults,
                    searchDurationMs = elapsedMs,
                    recentSearches = recent,
                )
            }
        }
    }

    // endregion

    // region Live Voice ("En Vivo") Mode

    fun openLiveVoiceSheet(autoStartMic: Boolean = true) {
        _uiState.update { it.copy(isLiveVoiceSheetOpen = true) }
        if (autoStartMic) {
            voiceController.startLiveMode()
        }
    }

    fun closeLiveVoiceSheet() {
        voiceController.stopLiveMode()
        _uiState.update { it.copy(isLiveVoiceSheetOpen = false) }
    }

    fun toggleLiveListening() {
        if (_uiState.value.voiceHardware.isLiveLoopActive) {
            voiceController.stopLiveMode()
        } else {
            voiceController.startLiveMode()
        }
    }

    fun speakPassage(text: String) {
        voiceController.speakText(text)
    }

    fun stopSpeaking() {
        voiceController.stopSpeaking()
    }

    fun readCurrentChapterAloud() {
        val state = _uiState.value
        val bookName = state.currentBook?.name ?: return
        val preview = state.chapterVerses.take(12).joinToString(" ") { it.text }
        if (preview.isNotBlank()) {
            voiceController.speakText("$bookName, capítulo ${state.currentChapter}. $preview")
        }
    }

    fun submitTypedLiveVoicePhrase(phrase: String) {
        if (phrase.isBlank()) return
        handleLiveVoiceHypotheses(listOf(phrase), isFinal = true)
    }

    private fun activeVoiceContext(): Pair<Int?, Int?> {
        val ageMs = System.currentTimeMillis() - lastVoiceRefAtMs
        return if (ageMs <= 12_000L) lastVoiceBookId to lastVoiceChapter else null to null
    }

    private fun handleLiveVoiceHypotheses(hypotheses: List<String>, isFinal: Boolean) {
        if (hypotheses.isEmpty()) return

        if (!isFinal) {
            partialLiveJob?.cancel()
            partialLiveJob = viewModelScope.launch(Dispatchers.IO) {
                val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
                if (maxVersesByChapter.isEmpty()) {
                    maxVersesByChapter = bibleDb.getMaxVerseByBookChapter()
                }
                val (ctxBook, ctxCh) = activeVoiceContext()
                val (_, parsed) = BibleQueryParser.parseBestHypothesis(
                    hypotheses = hypotheses,
                    books = books,
                    maxVersesByChapter = maxVersesByChapter,
                    contextBookId = ctxBook,
                    contextChapter = ctxCh,
                )
                val instant = when (parsed) {
                    is ParsedBibleIntent.PassageRef -> {
                        val sv = parsed.startVerse ?: 1
                        val ev = parsed.endVerse ?: (parsed.startVerse ?: 2)
                        bibleDb.getVersesInRange(parsed.bookId, parsed.chapter, sv, ev)
                    }
                    is ParsedBibleIntent.KeywordSearch -> {
                        if (parsed.tokens.isNotEmpty() && parsed.cleanedQuery.length >= 4) {
                            bibleDb.searchFullText(parsed.cleanedQuery, limit = 4)
                        } else {
                            emptyList()
                        }
                    }
                    else -> emptyList()
                }
                _uiState.update { it.copy(liveInstantPreview = instant) }
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
            if (maxVersesByChapter.isEmpty()) {
                maxVersesByChapter = bibleDb.getMaxVerseByBookChapter()
            }
            val (ctxBook, ctxCh) = activeVoiceContext()
            val (bestSpoken, parsed) = BibleQueryParser.parseBestHypothesis(
                hypotheses = hypotheses,
                books = books,
                maxVersesByChapter = maxVersesByChapter,
                contextBookId = ctxBook,
                contextChapter = ctxCh,
            )
            val nowId = System.currentTimeMillis()

            val event = when (parsed) {
                is ParsedBibleIntent.VoiceCommand -> {
                    withContext(Dispatchers.Main) {
                        when (parsed.action) {
                            VoiceAction.NEXT_CHAPTER -> goToNextChapter()
                            VoiceAction.PREV_CHAPTER -> goToPreviousChapter()
                            VoiceAction.READ_ALOUD -> readCurrentChapterAloud()
                            VoiceAction.STOP_READING -> stopSpeaking()
                            VoiceAction.SAVE_FAVORITE -> {
                                val first = _uiState.value.chapterVerses.firstOrNull()
                                if (first != null) toggleFavorite(first)
                            }
                            VoiceAction.OPEN_NOTES -> {
                                closeLiveVoiceSheet()
                                selectTab(MainTab.STUDY)
                            }
                            VoiceAction.OPEN_LAST_FOUND -> {
                                val latest = _uiState.value.liveVoiceFeed.firstOrNull()?.passages?.firstOrNull()
                                if (latest != null) {
                                    closeLiveVoiceSheet()
                                    openPassage(latest.bookId, latest.chapter, latest.verse)
                                }
                            }
                        }
                    }
                    LiveVoiceEvent(
                        id = nowId,
                        spokenText = bestSpoken,
                        summary = when (parsed.action) {
                            VoiceAction.NEXT_CHAPTER -> "Avanzando al siguiente capítulo"
                            VoiceAction.PREV_CHAPTER -> "Volviendo al capítulo anterior"
                            VoiceAction.READ_ALOUD -> "Leyendo pasaje en voz alta"
                            VoiceAction.STOP_READING -> "Lectura en voz alta detenida"
                            VoiceAction.SAVE_FAVORITE -> "Guardado en favoritos"
                            VoiceAction.OPEN_NOTES -> "Abriendo tus notas de estudio"
                            VoiceAction.OPEN_LAST_FOUND -> "Abriendo el pasaje en la lectura"
                        },
                    )
                }

                is ParsedBibleIntent.PassageRef -> {
                    lastVoiceBookId = parsed.bookId
                    lastVoiceChapter = parsed.chapter
                    lastVoiceRefAtMs = nowId

                    val sv = parsed.startVerse ?: 1
                    val ev = parsed.endVerse ?: (parsed.startVerse ?: 3)
                    val hits = bibleDb.getVersesInRange(parsed.bookId, parsed.chapter, sv, ev)
                    val omitted = if (hits.isEmpty() && parsed.startVerse != null) {
                        bibleDb.getOmittedNotes(parsed.bookId, parsed.chapter).firstOrNull {
                            parsed.startVerse in it.verseStart..it.verseEnd
                        }
                    } else null

                    val summary = when {
                        omitted != null ->
                            "${omitted.label}: omitido por no figurar en los manuscritos antiguos (${omitted.manuscripts})."
                        parsed.startVerse != null ->
                            "Encontrado: ${parsed.formatReference()}"
                        else ->
                            "Mostrando ${parsed.formatReference()} (puedes decir solo el número de versículo para ir directo)"
                    }
                    LiveVoiceEvent(
                        id = nowId,
                        spokenText = bestSpoken,
                        summary = summary,
                        passages = hits,
                        directRef = parsed,
                        alternateRefs = parsed.alternates,
                    )
                }

                is ParsedBibleIntent.KeywordSearch -> {
                    val hits = bibleDb.searchFullText(parsed.cleanedQuery, limit = 6)
                    val summary = if (hits.isEmpty()) {
                        "No encontré coincidencias para «${parsed.cleanedQuery}». Prueba diciendo una cita (ej. «1 Juan 5:7») o una palabra clave."
                    } else {
                        "${hits.size} pasajes rápidos sobre «${parsed.cleanedQuery}»:"
                    }
                    LiveVoiceEvent(
                        id = nowId,
                        spokenText = bestSpoken,
                        summary = summary,
                        passages = hits,
                    )
                }

                null -> LiveVoiceEvent(
                    id = nowId,
                    spokenText = bestSpoken,
                    summary = "Dime una cita (ej. «1 Juan 5:7», «Salmo 23») o un tema (ej. «amor y perdón»).",
                )
            }

            _uiState.update { state ->
                state.copy(
                    liveInstantPreview = emptyList(),
                    liveVoiceFeed = (listOf(event) + state.liveVoiceFeed).take(20),
                )
            }
        }
    }

    // endregion

    // region Personal Study Actions (Favorites, Highlights, Notes)

    fun toggleFavorite(verse: Verse) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            val added = userDb.toggleFavorite(uid, verse.bookId, verse.chapter, verse.verse)
            refreshStudyAndSync(
                toast = if (added) "Guardado en favoritos" else "Eliminado de favoritos",
            )
        }
    }

    fun toggleFavoriteByCoords(bookId: Int, chapter: Int, verse: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            val added = userDb.toggleFavorite(uid, bookId, chapter, verse)
            refreshStudyAndSync(
                toast = if (added) "Guardado en favoritos" else "Eliminado de favoritos",
            )
        }
    }

    fun setHighlight(verse: Verse, color: HighlightColor?) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            userDb.setHighlight(uid, verse.bookId, verse.chapter, verse.verse, color)
            refreshStudyAndSync(
                toast = if (color != null) "Subrayado en ${color.label}" else "Subrayado quitado",
            )
        }
    }

    fun saveNote(verse: Verse, content: String, existingNoteId: String? = null) {
        if (content.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            userDb.saveNote(uid, verse.bookId, verse.chapter, verse.verse, content, existingNoteId)
            refreshStudyAndSync(toast = "Nota guardada")
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.account.uid
            userDb.deleteNote(uid, noteId)
            refreshStudyAndSync(toast = "Nota eliminada")
        }
    }

    private fun refreshStudyAndSync(toast: String? = null) {
        val uid = _uiState.value.account.uid
        val snapshot = loadStudySnapshot(uid)
        _uiState.update {
            it.copy(
                favorites = snapshot.favorites,
                highlights = snapshot.highlights,
                notes = snapshot.notes,
                studyVersePreviews = snapshot.previews,
                syncStatus = syncEngine.currentStatus(),
                snackbarMessage = toast ?: it.snackbarMessage,
            )
        }
    }

    // endregion

    // region Account, Cloud Sync & Portable Backup

    fun updateLocalName(name: String) {
        viewModelScope.launch {
            val updated = syncEngine.updateLocalDisplayName(name)
            _uiState.update {
                it.copy(
                    account = updated,
                    snackbarMessage = "Perfil actualizado: ${updated.displayName}",
                )
            }
        }
    }

    fun signInCloud(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = syncEngine.currentStatus(isSyncing = true)) }
            val result = syncEngine.signInWithEmail(email, password)
            result.onSuccess { acc ->
                _uiState.update { it.copy(account = acc, snackbarMessage = "Sesión iniciada: ${acc.displayName}") }
                triggerCloudSync()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        syncStatus = syncEngine.currentStatus(),
                        snackbarMessage = err.message ?: "No se pudo iniciar sesión",
                    )
                }
            }
        }
    }

    fun registerCloud(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = syncEngine.currentStatus(isSyncing = true)) }
            val result = syncEngine.registerWithEmail(displayName, email, password)
            result.onSuccess { acc ->
                _uiState.update { it.copy(account = acc, snackbarMessage = "Cuenta creada: ${acc.displayName}") }
                triggerCloudSync()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        syncStatus = syncEngine.currentStatus(),
                        snackbarMessage = err.message ?: "No se pudo crear la cuenta",
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val local = syncEngine.signOutToLocal()
            withContext(Dispatchers.IO) {
                val snap = loadStudySnapshot(local.uid)
                val books = _uiState.value.books.ifEmpty { bibleDb.getAllBooks() }
                val planStats = loadReadingPlanStats(local.uid, books)
                _uiState.update {
                    it.copy(
                        account = local,
                        favorites = snap.favorites,
                        highlights = snap.highlights,
                        notes = snap.notes,
                        studyVersePreviews = snap.previews,
                        readingPlanStats = planStats,
                        syncStatus = syncEngine.currentStatus(),
                        snackbarMessage = "Sesión cerrada · Modo local activo",
                    )
                }
            }
        }
    }

    fun triggerCloudSync() {
        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = syncEngine.currentStatus(isSyncing = true)) }
            val result = syncEngine.syncNow()
            withContext(Dispatchers.IO) {
                val snap = loadStudySnapshot(_uiState.value.account.uid)
                result.onSuccess { status ->
                    _uiState.update {
                        it.copy(
                            favorites = snap.favorites,
                            highlights = snap.highlights,
                            notes = snap.notes,
                            studyVersePreviews = snap.previews,
                            syncStatus = status,
                            snackbarMessage = status.statusMessage,
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            syncStatus = syncEngine.currentStatus(overrideMessage = "Error de sincronización"),
                            snackbarMessage = err.message ?: "No se pudo sincronizar",
                        )
                    }
                }
            }
        }
    }

    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val json = userDb.exportBackupJson(_uiState.value.account.uid)
            withContext(Dispatchers.Main) {
                onReady(json)
            }
        }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val count = userDb.importBackupJson(_uiState.value.account.uid, rawJson)
                refreshStudyAndSync(toast = "Respaldo importado ($count elementos)")
            }.onFailure {
                _uiState.update { it.copy(snackbarMessage = "JSON de respaldo inválido") }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // endregion

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
