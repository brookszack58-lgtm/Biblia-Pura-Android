package com.bibliapura.app.model

import kotlinx.serialization.Serializable

enum class AppPalette(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    ROYAL_SAPPHIRE("royal_sapphire", "Zafiro Real", "Azul cobalto y oro radiante"),
    VIVID_EMERALD("vivid_emerald", "Esmeralda Viva", "Verde esmeralda y coral cálido"),
    SUNSET_CORAL("sunset_coral", "Atardecer Coral", "Carmesí vivo y ámbar solar"),
    MYSTIC_AMETHYST("mystic_amethyst", "Amatista Mística", "Violeta real y turquesa vivo"),
    GOLDEN_AMBER("golden_amber", "Ámbar Solar", "Naranja dorado y verde océano"),
    OCEAN_TEAL("ocean_teal", "Océano Turquesa", "Azul eléctrico y fucsia vivo"),
    ;

    companion object {
        fun fromKey(key: String?): AppPalette = entries.firstOrNull { it.key == key } ?: ROYAL_SAPPHIRE
    }
}

enum class ReadingTheme(val key: String, val label: String) {
    LIGHT("light", "Día"),
    SEPIA("sepia", "Sepia"),
    DARK("dark", "Noche"),
    ;

    companion object {
        fun fromKey(key: String?): ReadingTheme = entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

enum class HighlightColor(val key: String, val label: String) {
    AMBER("amber", "Sol"),
    SAGE("sage", "Menta"),
    SKY("sky", "Cielo"),
    ROSE("rose", "Coral"),
    LAVENDER("lavender", "Violeta"),
    ;

    companion object {
        fun fromKey(key: String?): HighlightColor? = entries.firstOrNull { it.key == key }
    }
}

enum class SyncState(val code: Int) {
    SYNCED(0),
    PENDING_UPSERT(1),
    PENDING_DELETE(2),
    ;

    companion object {
        fun fromCode(code: Int): SyncState = entries.firstOrNull { it.code == code } ?: PENDING_UPSERT
    }
}

data class Book(
    val id: Int,
    val code: String,
    val name: String,
    val nameNorm: String,
    val shortName: String,
    val testament: String, // "AT" or "NT"
    val category: String,
    val chapterCount: Int,
    val verseCount: Int,
    val aliases: List<String>,
)

data class Verse(
    val id: Int,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String,
    val originalText: String? = null,
    val footnote: String? = null,
) {
    val verseKey: String get() = "$bookId:$chapter:$verse"
    val isHebrew: Boolean get() = bookId <= 39
}

data class OmittedNote(
    val id: Int,
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int,
    val label: String,
    val reason: String,
    val manuscripts: String,
)

data class CrossReferenceItem(
    val toBookId: Int,
    val toBookName: String,
    val toTestament: String,
    val toChapter: Int,
    val toVerseStart: Int,
    val toVerseEnd: Int,
    val votes: Int,
    val previewText: String,
) {
    val reference: String
        get() = if (toVerseEnd > toVerseStart) {
            "$toBookName $toChapter:$toVerseStart–$toVerseEnd"
        } else {
            "$toBookName $toChapter:$toVerseStart"
        }
}

data class LexiconEntry(
    val code: String,
    val lang: String, // "he" or "gr"
    val lemma: String,
    val translit: String,
    val glossEs: String?,
    val definition: String,
)

data class OriginalWordToken(
    val surface: String,
    val normalized: String,
    val translit: String,
)

enum class ReadingPlanType(
    val key: String,
    val title: String,
    val subtitle: String,
    val totalDays: Int,
) {
    FULL_BIBLE_365("full_365", "Biblia Completa (1 Año)", "66 libros · 1,189 capítulos de Génesis a Apocalipsis", 365),
    NEW_TESTAMENT_90("nt_90", "Nuevo Testamento (90 Días)", "27 libros · 260 capítulos de Mateo a Apocalipsis", 90),
    WISDOM_60("wisdom_60", "Salmos y Proverbios (60 Días)", "181 capítulos de oración y sabiduría diaria", 60),
    ;

    companion object {
        fun fromKey(key: String?): ReadingPlanType = entries.firstOrNull { it.key == key } ?: FULL_BIBLE_365
    }
}

data class PlanChapterRef(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val isRead: Boolean = false,
) {
    val chapterKey: String get() = "$bookId:$chapter"
    val label: String get() = "$bookName $chapter"
}

data class ReadingPlanStats(
    val activePlan: ReadingPlanType = ReadingPlanType.FULL_BIBLE_365,
    val currentDay: Int = 1,
    val totalChaptersInPlan: Int = 1189,
    val completedChaptersInPlan: Int = 0,
    val streakDays: Int = 0,
    val todayChapters: List<PlanChapterRef> = emptyList(),
    val readChapterKeys: Set<String> = emptySet(),
) {
    val progressFraction: Float
        get() = if (totalChaptersInPlan > 0) {
            (completedChaptersInPlan.toFloat() / totalChaptersInPlan.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class DailyVerse(
    val bookId: Int,
    val bookName: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
    val dateLabel: String,
) {
    val reference: String get() = "$bookName $chapter:$verse"
}

data class SearchResult(
    val bookId: Int,
    val bookName: String,
    val bookShortName: String,
    val testament: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
) {
    val reference: String get() = "$bookName $chapter:$verse"
    val verseKey: String get() = "$bookId:$chapter:$verse"
}

@Serializable
data class FavoriteItem(
    val verseKey: String,
    val ownerUid: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncState: Int = SyncState.PENDING_UPSERT.code,
)

@Serializable
data class HighlightItem(
    val verseKey: String,
    val ownerUid: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val colorKey: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncState: Int = SyncState.PENDING_UPSERT.code,
)

@Serializable
data class NoteItem(
    val id: String,
    val verseKey: String,
    val ownerUid: String,
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncState: Int = SyncState.PENDING_UPSERT.code,
)

@Serializable
data class ReadingPreferences(
    val ownerUid: String = LOCAL_GUEST_UID,
    val bookId: Int = 1,
    val chapter: Int = 1,
    val verse: Int = 1,
    val fontSizeSp: Float = 19f,
    val themeKey: String = ReadingTheme.LIGHT.key,
    val paletteKey: String = AppPalette.ROYAL_SAPPHIRE.key,
    val isDarkMode: Boolean = false,
    val showManuscriptNotes: Boolean = true,
    val updatedAt: Long = 0L,
    val syncState: Int = SyncState.SYNCED.code,
)

data class UserAccount(
    val uid: String = LOCAL_GUEST_UID,
    val displayName: String = "Lector Local",
    val email: String? = null,
    val isCloudSignedIn: Boolean = false,
)

data class SyncStatusSummary(
    val isCloudConfigured: Boolean = false,
    val isSyncing: Boolean = false,
    val pendingChangesCount: Int = 0,
    val lastSyncedAt: Long? = null,
    val statusMessage: String = "Base de datos local activa (100% sin conexión)",
)

@Serializable
data class BackupPayload(
    val exportedAt: Long,
    val appVersion: String,
    val favorites: List<FavoriteItem>,
    val highlights: List<HighlightItem>,
    val notes: List<NoteItem>,
    val preferences: ReadingPreferences,
)

enum class VoiceAction {
    NEXT_CHAPTER,
    PREV_CHAPTER,
    READ_ALOUD,
    STOP_READING,
    SAVE_FAVORITE,
    OPEN_NOTES,
    OPEN_LAST_FOUND,
}

sealed interface ParsedBibleIntent {
    data class PassageRef(
        val bookId: Int,
        val bookName: String,
        val chapter: Int,
        val startVerse: Int? = null,
        val endVerse: Int? = null,
        val alternates: List<PassageRef> = emptyList(),
    ) : ParsedBibleIntent {
        fun formatReference(): String = buildString {
            append("$bookName $chapter")
            if (startVerse != null) {
                append(":$startVerse")
                if (endVerse != null && endVerse != startVerse) {
                    append("–$endVerse")
                }
            }
        }
    }

    data class KeywordSearch(
        val cleanedQuery: String,
        val tokens: List<String>,
    ) : ParsedBibleIntent

    data class VoiceCommand(val action: VoiceAction) : ParsedBibleIntent
}

data class LiveVoiceEvent(
    val id: Long,
    val spokenText: String,
    val summary: String,
    val passages: List<SearchResult> = emptyList(),
    val directRef: ParsedBibleIntent.PassageRef? = null,
    val alternateRefs: List<ParsedBibleIntent.PassageRef> = emptyList(),
)

const val LOCAL_GUEST_UID = "local_guest"
