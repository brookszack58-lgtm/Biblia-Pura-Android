package com.bibliapura.app.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.bibliapura.app.model.BackupPayload
import com.bibliapura.app.model.FavoriteItem
import com.bibliapura.app.model.HighlightColor
import com.bibliapura.app.model.HighlightItem
import com.bibliapura.app.model.LOCAL_GUEST_UID
import com.bibliapura.app.model.NoteItem
import com.bibliapura.app.model.ReadingPreferences
import com.bibliapura.app.model.SyncState
import com.bibliapura.app.model.UserAccount
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Offline-first local SQLite database (WAL mode) storing user accounts, favorites,
 * highlights, personal notes, reading preferences, recent searches, and outbox sync flags
 * (PENDING_UPSERT, PENDING_DELETE, SYNCED) with tombstone soft deletes for Last-Write-Wins
 * multi-device cloud synchronization.
 */
class UserStudyDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION,
) {
    companion object {
        private const val DB_NAME = "user_study.db"
        private const val DB_VERSION = 3
        private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE account_state (
                slot INTEGER PRIMARY KEY CHECK (slot = 1),
                uid TEXT NOT NULL,
                display_name TEXT NOT NULL,
                email TEXT,
                is_cloud_signed_in INTEGER NOT NULL DEFAULT 0,
                last_synced_at INTEGER
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE favorites (
                verse_key TEXT NOT NULL,
                owner_uid TEXT NOT NULL,
                book_id INTEGER NOT NULL,
                chapter INTEGER NOT NULL,
                verse INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                sync_state INTEGER NOT NULL DEFAULT 1,
                PRIMARY KEY (owner_uid, verse_key)
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE highlights (
                verse_key TEXT NOT NULL,
                owner_uid TEXT NOT NULL,
                book_id INTEGER NOT NULL,
                chapter INTEGER NOT NULL,
                verse INTEGER NOT NULL,
                color_key TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                sync_state INTEGER NOT NULL DEFAULT 1,
                PRIMARY KEY (owner_uid, verse_key)
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE notes (
                id TEXT PRIMARY KEY,
                verse_key TEXT NOT NULL,
                owner_uid TEXT NOT NULL,
                book_id INTEGER NOT NULL,
                chapter INTEGER NOT NULL,
                verse INTEGER NOT NULL,
                content TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER,
                sync_state INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE reading_preferences (
                owner_uid TEXT PRIMARY KEY,
                book_id INTEGER NOT NULL DEFAULT 1,
                chapter INTEGER NOT NULL DEFAULT 1,
                verse INTEGER NOT NULL DEFAULT 1,
                font_size_sp REAL NOT NULL DEFAULT 19.0,
                theme_key TEXT NOT NULL DEFAULT 'light',
                palette_key TEXT NOT NULL DEFAULT 'royal_sapphire',
                is_dark_mode INTEGER NOT NULL DEFAULT 0,
                show_manuscript_notes INTEGER NOT NULL DEFAULT 1,
                updated_at INTEGER NOT NULL DEFAULT 0,
                sync_state INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE recent_searches (
                query TEXT PRIMARY KEY,
                used_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )

        createReadingPlanTables(db)

        db.execSQL("CREATE INDEX idx_notes_owner_verse ON notes(owner_uid, verse_key)")
        db.execSQL("CREATE INDEX idx_fav_sync ON favorites(owner_uid, sync_state)")
        db.execSQL("CREATE INDEX idx_hl_sync ON highlights(owner_uid, sync_state)")
        db.execSQL("CREATE INDEX idx_notes_sync ON notes(owner_uid, sync_state)")

        val cv = ContentValues().apply {
            put("slot", 1)
            put("uid", LOCAL_GUEST_UID)
            put("display_name", "Lector Local")
            put("is_cloud_signed_in", 0)
        }
        db.insert("account_state", null, cv)
    }

    private fun createReadingPlanTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reading_plan_state (
                owner_uid TEXT PRIMARY KEY,
                active_plan TEXT NOT NULL DEFAULT 'full_365',
                started_day_epoch INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS read_chapters (
                owner_uid TEXT NOT NULL,
                chapter_key TEXT NOT NULL,
                read_day_epoch INTEGER NOT NULL,
                read_at INTEGER NOT NULL,
                PRIMARY KEY (owner_uid, chapter_key)
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching {
                db.execSQL("ALTER TABLE reading_preferences ADD COLUMN palette_key TEXT NOT NULL DEFAULT 'royal_sapphire'")
            }
            runCatching {
                db.execSQL("ALTER TABLE reading_preferences ADD COLUMN is_dark_mode INTEGER NOT NULL DEFAULT 0")
            }
            runCatching {
                db.execSQL("UPDATE reading_preferences SET is_dark_mode = 1 WHERE theme_key = 'dark'")
            }
        }
        if (oldVersion < 3) {
            createReadingPlanTables(db)
        }
    }

    // region Account & Sync Metadata

    fun getAccount(): Pair<UserAccount, Long?> {
        readableDatabase.rawQuery(
            "SELECT uid, display_name, email, is_cloud_signed_in, last_synced_at FROM account_state WHERE slot = 1",
            null,
        ).use { c ->
            if (c.moveToFirst()) {
                val account = UserAccount(
                    uid = c.getString(0),
                    displayName = c.getString(1),
                    email = if (c.isNull(2)) null else c.getString(2),
                    isCloudSignedIn = c.getInt(3) == 1,
                )
                val lastSync = if (c.isNull(4)) null else c.getLong(4)
                return account to lastSync
            }
        }
        return UserAccount() to null
    }

    fun saveAccount(account: UserAccount, migrateFromGuest: Boolean = false) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (migrateFromGuest && account.uid != LOCAL_GUEST_UID) {
                migrateGuestRecordsToUser(db, account.uid)
            }
            val cv = ContentValues().apply {
                put("slot", 1)
                put("uid", account.uid)
                put("display_name", account.displayName)
                put("email", account.email)
                put("is_cloud_signed_in", if (account.isCloudSignedIn) 1 else 0)
            }
            db.insertWithOnConflict("account_state", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun migrateGuestRecordsToUser(db: SQLiteDatabase, targetUid: String) {
        val now = System.currentTimeMillis()
        // Move local guest favorites, highlights, and notes to the authenticated UID and queue for cloud push
        db.execSQL(
            """
            INSERT OR IGNORE INTO favorites(verse_key, owner_uid, book_id, chapter, verse, created_at, updated_at, deleted_at, sync_state)
            SELECT verse_key, ?, book_id, chapter, verse, created_at, ?, deleted_at, ?
            FROM favorites WHERE owner_uid = ? AND deleted_at IS NULL
            """.trimIndent(),
            arrayOf<Any>(targetUid, now, SyncState.PENDING_UPSERT.code, LOCAL_GUEST_UID),
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO highlights(verse_key, owner_uid, book_id, chapter, verse, color_key, created_at, updated_at, deleted_at, sync_state)
            SELECT verse_key, ?, book_id, chapter, verse, color_key, created_at, ?, deleted_at, ?
            FROM highlights WHERE owner_uid = ? AND deleted_at IS NULL
            """.trimIndent(),
            arrayOf<Any>(targetUid, now, SyncState.PENDING_UPSERT.code, LOCAL_GUEST_UID),
        )
        db.execSQL(
            "UPDATE notes SET owner_uid = ?, updated_at = ?, sync_state = ? WHERE owner_uid = ? AND deleted_at IS NULL",
            arrayOf<Any>(targetUid, now, SyncState.PENDING_UPSERT.code, LOCAL_GUEST_UID),
        )
    }

    fun updateLastSyncedAt(timestamp: Long) {
        val cv = ContentValues().apply { put("last_synced_at", timestamp) }
        writableDatabase.update("account_state", cv, "slot = 1", null)
    }

    fun countPendingChanges(ownerUid: String): Int {
        var total = 0
        listOf("favorites", "highlights", "notes", "reading_preferences").forEach { table ->
            readableDatabase.rawQuery(
                "SELECT COUNT(*) FROM $table WHERE owner_uid = ? AND sync_state != ?",
                arrayOf(ownerUid, SyncState.SYNCED.code.toString()),
            ).use { c ->
                if (c.moveToFirst()) total += c.getInt(0)
            }
        }
        return total
    }

    // endregion

    // region Favorites

    fun getActiveFavorites(ownerUid: String): List<FavoriteItem> {
        val list = mutableListOf<FavoriteItem>()
        readableDatabase.rawQuery(
            "SELECT verse_key, owner_uid, book_id, chapter, verse, created_at, updated_at, deleted_at, sync_state FROM favorites WHERE owner_uid = ? AND deleted_at IS NULL ORDER BY updated_at DESC",
            arrayOf(ownerUid),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToFavorite(c))
        }
        return list
    }

    fun getDirtyFavorites(ownerUid: String): List<FavoriteItem> {
        val list = mutableListOf<FavoriteItem>()
        readableDatabase.rawQuery(
            "SELECT verse_key, owner_uid, book_id, chapter, verse, created_at, updated_at, deleted_at, sync_state FROM favorites WHERE owner_uid = ? AND sync_state != ?",
            arrayOf(ownerUid, SyncState.SYNCED.code.toString()),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToFavorite(c))
        }
        return list
    }

    fun toggleFavorite(ownerUid: String, bookId: Int, chapter: Int, verse: Int): Boolean {
        val key = "$bookId:$chapter:$verse"
        val now = System.currentTimeMillis()
        val existingActive = readableDatabase.rawQuery(
            "SELECT 1 FROM favorites WHERE owner_uid = ? AND verse_key = ? AND deleted_at IS NULL",
            arrayOf(ownerUid, key),
        ).use { it.moveToFirst() }

        return if (existingActive) {
            val cv = ContentValues().apply {
                put("deleted_at", now)
                put("updated_at", now)
                put("sync_state", SyncState.PENDING_DELETE.code)
            }
            writableDatabase.update("favorites", cv, "owner_uid = ? AND verse_key = ?", arrayOf(ownerUid, key))
            false
        } else {
            val cv = ContentValues().apply {
                put("verse_key", key)
                put("owner_uid", ownerUid)
                put("book_id", bookId)
                put("chapter", chapter)
                put("verse", verse)
                put("created_at", now)
                put("updated_at", now)
                putNull("deleted_at")
                put("sync_state", SyncState.PENDING_UPSERT.code)
            }
            writableDatabase.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun upsertFavoriteFromRemote(item: FavoriteItem) {
        val localUpdatedAt = readableDatabase.rawQuery(
            "SELECT updated_at FROM favorites WHERE owner_uid = ? AND verse_key = ?",
            arrayOf(item.ownerUid, item.verseKey),
        ).use { if (it.moveToFirst()) it.getLong(0) else -1L }

        // Last-Write-Wins conflict resolution
        if (item.updatedAt >= localUpdatedAt) {
            val cv = ContentValues().apply {
                put("verse_key", item.verseKey)
                put("owner_uid", item.ownerUid)
                put("book_id", item.bookId)
                put("chapter", item.chapter)
                put("verse", item.verse)
                put("created_at", item.createdAt)
                put("updated_at", item.updatedAt)
                if (item.deletedAt != null) put("deleted_at", item.deletedAt) else putNull("deleted_at")
                put("sync_state", SyncState.SYNCED.code)
            }
            writableDatabase.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun markFavoriteSynced(ownerUid: String, verseKey: String) {
        val cv = ContentValues().apply { put("sync_state", SyncState.SYNCED.code) }
        writableDatabase.update("favorites", cv, "owner_uid = ? AND verse_key = ?", arrayOf(ownerUid, verseKey))
    }

    private fun cursorToFavorite(c: android.database.Cursor) = FavoriteItem(
        verseKey = c.getString(0),
        ownerUid = c.getString(1),
        bookId = c.getInt(2),
        chapter = c.getInt(3),
        verse = c.getInt(4),
        createdAt = c.getLong(5),
        updatedAt = c.getLong(6),
        deletedAt = if (c.isNull(7)) null else c.getLong(7),
        syncState = c.getInt(8),
    )

    // endregion

    // region Highlights

    fun getActiveHighlights(ownerUid: String): List<HighlightItem> {
        val list = mutableListOf<HighlightItem>()
        readableDatabase.rawQuery(
            "SELECT verse_key, owner_uid, book_id, chapter, verse, color_key, created_at, updated_at, deleted_at, sync_state FROM highlights WHERE owner_uid = ? AND deleted_at IS NULL ORDER BY updated_at DESC",
            arrayOf(ownerUid),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToHighlight(c))
        }
        return list
    }

    fun getDirtyHighlights(ownerUid: String): List<HighlightItem> {
        val list = mutableListOf<HighlightItem>()
        readableDatabase.rawQuery(
            "SELECT verse_key, owner_uid, book_id, chapter, verse, color_key, created_at, updated_at, deleted_at, sync_state FROM highlights WHERE owner_uid = ? AND sync_state != ?",
            arrayOf(ownerUid, SyncState.SYNCED.code.toString()),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToHighlight(c))
        }
        return list
    }

    fun setHighlight(ownerUid: String, bookId: Int, chapter: Int, verse: Int, color: HighlightColor?) {
        val key = "$bookId:$chapter:$verse"
        val now = System.currentTimeMillis()
        if (color == null) {
            val cv = ContentValues().apply {
                put("deleted_at", now)
                put("updated_at", now)
                put("sync_state", SyncState.PENDING_DELETE.code)
            }
            writableDatabase.update("highlights", cv, "owner_uid = ? AND verse_key = ?", arrayOf(ownerUid, key))
        } else {
            val cv = ContentValues().apply {
                put("verse_key", key)
                put("owner_uid", ownerUid)
                put("book_id", bookId)
                put("chapter", chapter)
                put("verse", verse)
                put("color_key", color.key)
                put("created_at", now)
                put("updated_at", now)
                putNull("deleted_at")
                put("sync_state", SyncState.PENDING_UPSERT.code)
            }
            writableDatabase.insertWithOnConflict("highlights", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun upsertHighlightFromRemote(item: HighlightItem) {
        val localUpdatedAt = readableDatabase.rawQuery(
            "SELECT updated_at FROM highlights WHERE owner_uid = ? AND verse_key = ?",
            arrayOf(item.ownerUid, item.verseKey),
        ).use { if (it.moveToFirst()) it.getLong(0) else -1L }

        if (item.updatedAt >= localUpdatedAt) {
            val cv = ContentValues().apply {
                put("verse_key", item.verseKey)
                put("owner_uid", item.ownerUid)
                put("book_id", item.bookId)
                put("chapter", item.chapter)
                put("verse", item.verse)
                put("color_key", item.colorKey)
                put("created_at", item.createdAt)
                put("updated_at", item.updatedAt)
                if (item.deletedAt != null) put("deleted_at", item.deletedAt) else putNull("deleted_at")
                put("sync_state", SyncState.SYNCED.code)
            }
            writableDatabase.insertWithOnConflict("highlights", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun markHighlightSynced(ownerUid: String, verseKey: String) {
        val cv = ContentValues().apply { put("sync_state", SyncState.SYNCED.code) }
        writableDatabase.update("highlights", cv, "owner_uid = ? AND verse_key = ?", arrayOf(ownerUid, verseKey))
    }

    private fun cursorToHighlight(c: android.database.Cursor) = HighlightItem(
        verseKey = c.getString(0),
        ownerUid = c.getString(1),
        bookId = c.getInt(2),
        chapter = c.getInt(3),
        verse = c.getInt(4),
        colorKey = c.getString(5),
        createdAt = c.getLong(6),
        updatedAt = c.getLong(7),
        deletedAt = if (c.isNull(8)) null else c.getLong(8),
        syncState = c.getInt(9),
    )

    // endregion

    // region Notes

    fun getActiveNotes(ownerUid: String): List<NoteItem> {
        val list = mutableListOf<NoteItem>()
        readableDatabase.rawQuery(
            "SELECT id, verse_key, owner_uid, book_id, chapter, verse, content, created_at, updated_at, deleted_at, sync_state FROM notes WHERE owner_uid = ? AND deleted_at IS NULL ORDER BY updated_at DESC",
            arrayOf(ownerUid),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToNote(c))
        }
        return list
    }

    fun getDirtyNotes(ownerUid: String): List<NoteItem> {
        val list = mutableListOf<NoteItem>()
        readableDatabase.rawQuery(
            "SELECT id, verse_key, owner_uid, book_id, chapter, verse, content, created_at, updated_at, deleted_at, sync_state FROM notes WHERE owner_uid = ? AND sync_state != ?",
            arrayOf(ownerUid, SyncState.SYNCED.code.toString()),
        ).use { c ->
            while (c.moveToNext()) list.add(cursorToNote(c))
        }
        return list
    }

    fun saveNote(
        ownerUid: String,
        bookId: Int,
        chapter: Int,
        verse: Int,
        content: String,
        existingNoteId: String? = null,
    ): NoteItem {
        val now = System.currentTimeMillis()
        val id = existingNoteId ?: UUID.randomUUID().toString()
        val key = "$bookId:$chapter:$verse"
        val cleanContent = content.trim().take(5000)
        val item = NoteItem(
            id = id,
            verseKey = key,
            ownerUid = ownerUid,
            bookId = bookId,
            chapter = chapter,
            verse = verse,
            content = cleanContent,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            syncState = SyncState.PENDING_UPSERT.code,
        )
        val cv = ContentValues().apply {
            put("id", item.id)
            put("verse_key", item.verseKey)
            put("owner_uid", item.ownerUid)
            put("book_id", item.bookId)
            put("chapter", item.chapter)
            put("verse", item.verse)
            put("content", item.content)
            put("created_at", item.createdAt)
            put("updated_at", item.updatedAt)
            putNull("deleted_at")
            put("sync_state", item.syncState)
        }
        writableDatabase.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return item
    }

    fun deleteNote(ownerUid: String, noteId: String) {
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("deleted_at", now)
            put("updated_at", now)
            put("sync_state", SyncState.PENDING_DELETE.code)
        }
        writableDatabase.update("notes", cv, "id = ? AND owner_uid = ?", arrayOf(noteId, ownerUid))
    }

    fun upsertNoteFromRemote(item: NoteItem) {
        val localUpdatedAt = readableDatabase.rawQuery(
            "SELECT updated_at FROM notes WHERE id = ?",
            arrayOf(item.id),
        ).use { if (it.moveToFirst()) it.getLong(0) else -1L }

        if (item.updatedAt >= localUpdatedAt) {
            val cv = ContentValues().apply {
                put("id", item.id)
                put("verse_key", item.verseKey)
                put("owner_uid", item.ownerUid)
                put("book_id", item.bookId)
                put("chapter", item.chapter)
                put("verse", item.verse)
                put("content", item.content)
                put("created_at", item.createdAt)
                put("updated_at", item.updatedAt)
                if (item.deletedAt != null) put("deleted_at", item.deletedAt) else putNull("deleted_at")
                put("sync_state", SyncState.SYNCED.code)
            }
            writableDatabase.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun markNoteSynced(noteId: String) {
        val cv = ContentValues().apply { put("sync_state", SyncState.SYNCED.code) }
        writableDatabase.update("notes", cv, "id = ?", arrayOf(noteId))
    }

    private fun cursorToNote(c: android.database.Cursor) = NoteItem(
        id = c.getString(0),
        verseKey = c.getString(1),
        ownerUid = c.getString(2),
        bookId = c.getInt(3),
        chapter = c.getInt(4),
        verse = c.getInt(5),
        content = c.getString(6),
        createdAt = c.getLong(7),
        updatedAt = c.getLong(8),
        deletedAt = if (c.isNull(9)) null else c.getLong(9),
        syncState = c.getInt(10),
    )

    // endregion

    // region Reading Preferences & Recent Searches

    fun getPreferences(ownerUid: String): ReadingPreferences {
        readableDatabase.rawQuery(
            "SELECT owner_uid, book_id, chapter, verse, font_size_sp, theme_key, palette_key, is_dark_mode, show_manuscript_notes, updated_at, sync_state FROM reading_preferences WHERE owner_uid = ?",
            arrayOf(ownerUid),
        ).use { c ->
            if (c.moveToFirst()) {
                val themeKey = c.getString(5)
                return ReadingPreferences(
                    ownerUid = c.getString(0),
                    bookId = c.getInt(1),
                    chapter = c.getInt(2),
                    verse = c.getInt(3),
                    fontSizeSp = c.getFloat(4),
                    themeKey = themeKey,
                    paletteKey = c.getString(6),
                    isDarkMode = c.getInt(7) == 1 || themeKey == "dark",
                    showManuscriptNotes = c.getInt(8) == 1,
                    updatedAt = c.getLong(9),
                    syncState = c.getInt(10),
                )
            }
        }
        return ReadingPreferences(ownerUid = ownerUid)
    }

    fun savePreferences(prefs: ReadingPreferences, markDirty: Boolean = true) {
        val compatThemeKey = if (prefs.isDarkMode) "dark" else "light"
        val cv = ContentValues().apply {
            put("owner_uid", prefs.ownerUid)
            put("book_id", prefs.bookId)
            put("chapter", prefs.chapter)
            put("verse", prefs.verse)
            put("font_size_sp", prefs.fontSizeSp)
            put("theme_key", compatThemeKey)
            put("palette_key", prefs.paletteKey)
            put("is_dark_mode", if (prefs.isDarkMode) 1 else 0)
            put("show_manuscript_notes", if (prefs.showManuscriptNotes) 1 else 0)
            put("updated_at", if (markDirty) System.currentTimeMillis() else prefs.updatedAt)
            put("sync_state", if (markDirty) SyncState.PENDING_UPSERT.code else SyncState.SYNCED.code)
        }
        writableDatabase.insertWithOnConflict("reading_preferences", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val cv = ContentValues().apply {
            put("query", clean)
            put("used_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("recent_searches", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        writableDatabase.execSQL(
            "DELETE FROM recent_searches WHERE query NOT IN (SELECT query FROM recent_searches ORDER BY used_at DESC LIMIT 12)",
        )
    }

    fun getRecentSearches(): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT query FROM recent_searches ORDER BY used_at DESC LIMIT 12", null).use { c ->
            while (c.moveToNext()) list.add(c.getString(0))
        }
        return list
    }

    // endregion

    // region Portable JSON Backup Export / Import

    fun exportBackupJson(ownerUid: String): String {
        val payload = BackupPayload(
            exportedAt = System.currentTimeMillis(),
            appVersion = "1.0.0",
            favorites = getActiveFavorites(ownerUid),
            highlights = getActiveHighlights(ownerUid),
            notes = getActiveNotes(ownerUid),
            preferences = getPreferences(ownerUid),
        )
        return json.encodeToString(payload)
    }

    fun importBackupJson(ownerUid: String, rawJson: String): Int {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        var importedCount = 0
        payload.favorites.forEach {
            upsertFavoriteFromRemote(it.copy(ownerUid = ownerUid, syncState = SyncState.PENDING_UPSERT.code))
            importedCount++
        }
        payload.highlights.forEach {
            upsertHighlightFromRemote(it.copy(ownerUid = ownerUid, syncState = SyncState.PENDING_UPSERT.code))
            importedCount++
        }
        payload.notes.forEach {
            upsertNoteFromRemote(it.copy(ownerUid = ownerUid, syncState = SyncState.PENDING_UPSERT.code))
            importedCount++
        }
        return importedCount
    }

    // region Reading Plans & Chapter Completion

    fun getReadingPlanState(ownerUid: String, todayEpochDay: Long): Pair<String, Long> {
        readableDatabase.rawQuery(
            "SELECT active_plan, started_day_epoch FROM reading_plan_state WHERE owner_uid = ?",
            arrayOf(ownerUid),
        ).use { c ->
            if (c.moveToFirst()) {
                val plan = c.getString(0)
                val startDay = c.getLong(1).takeIf { it > 0L } ?: todayEpochDay
                return plan to startDay
            }
        }
        return "full_365" to todayEpochDay
    }

    fun setActiveReadingPlan(ownerUid: String, planKey: String, todayEpochDay: Long) {
        val cv = ContentValues().apply {
            put("owner_uid", ownerUid)
            put("active_plan", planKey)
            put("started_day_epoch", todayEpochDay)
        }
        writableDatabase.insertWithOnConflict("reading_plan_state", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getReadChapterKeys(ownerUid: String): Set<String> {
        val set = HashSet<String>()
        readableDatabase.rawQuery(
            "SELECT chapter_key FROM read_chapters WHERE owner_uid = ?",
            arrayOf(ownerUid),
        ).use { c ->
            while (c.moveToNext()) set.add(c.getString(0))
        }
        return set
    }

    fun getReadEpochDaysDesc(ownerUid: String): List<Long> {
        val list = mutableListOf<Long>()
        readableDatabase.rawQuery(
            "SELECT DISTINCT read_day_epoch FROM read_chapters WHERE owner_uid = ? ORDER BY read_day_epoch DESC",
            arrayOf(ownerUid),
        ).use { c ->
            while (c.moveToNext()) list.add(c.getLong(0))
        }
        return list
    }

    fun toggleChapterRead(ownerUid: String, bookId: Int, chapter: Int, todayEpochDay: Long): Boolean {
        val key = "$bookId:$chapter"
        val exists = readableDatabase.rawQuery(
            "SELECT 1 FROM read_chapters WHERE owner_uid = ? AND chapter_key = ?",
            arrayOf(ownerUid, key),
        ).use { it.moveToFirst() }
        return if (exists) {
            writableDatabase.delete("read_chapters", "owner_uid = ? AND chapter_key = ?", arrayOf(ownerUid, key))
            false
        } else {
            val cv = ContentValues().apply {
                put("owner_uid", ownerUid)
                put("chapter_key", key)
                put("read_day_epoch", todayEpochDay)
                put("read_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict("read_chapters", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    // endregion
}
