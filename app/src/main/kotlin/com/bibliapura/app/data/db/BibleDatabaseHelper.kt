package com.bibliapura.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.bibliapura.app.domain.BibleQueryParser
import com.bibliapura.app.domain.OriginalLanguageHelper
import com.bibliapura.app.model.Book
import com.bibliapura.app.model.CrossReferenceItem
import com.bibliapura.app.model.LexiconEntry
import com.bibliapura.app.model.OmittedNote
import com.bibliapura.app.model.SearchResult
import com.bibliapura.app.model.Verse
import java.io.File
import java.io.FileOutputStream

/**
 * Local offline accessor for the pre-packaged Critical Text Spanish Bible SQLite database
 * bundled in assets/biblia_pura.db (schema v3):
 * - 66 books, 1,189 chapters, 31,062 Spanish Critical-Text verses (no late scribal additions)
 * - 30,923 matched original Biblical Hebrew (WLC) & Critical Koine Greek (StatResGNT) verses
 * - 193,243 curated offline cross-references across 29,300 verses
 * - 14,197 Strong's Hebrew (8,674) & Greek (5,523) lexicon entries
 * - Automatic first-launch FTS4 index for < 5 ms offline search
 */
class BibleDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_DB_NAME = "biblia_pura.db"
        private const val EXPECTED_SCHEMA_VERSION = "3"
    }

    @Volatile
    private var db: SQLiteDatabase? = null

    @Volatile
    private var cachedBooks: List<Book>? = null

    @Volatile
    private var cachedMaxVerses: Map<Pair<Int, Int>, Int>? = null

    private fun openDatabase(): SQLiteDatabase {
        db?.takeIf { it.isOpen }?.let { return it }
        synchronized(this) {
            db?.takeIf { it.isOpen }?.let { return it }
            val dbFile = context.getDatabasePath(ASSET_DB_NAME)
            if (!dbFile.exists() || !isValidExistingDb(dbFile)) {
                copyDatabaseFromAssets(dbFile)
                buildLocalFtsIndex(dbFile)
            }
            val opened = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            db = opened
            return opened
        }
    }

    private fun isValidExistingDb(file: File): Boolean {
        return try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { testDb ->
                val hasSchema = testDb.rawQuery("SELECT value FROM metadata WHERE key = 'schema_version'", null).use { c ->
                    c.moveToFirst() && c.getString(0) == EXPECTED_SCHEMA_VERSION
                }
                val hasFts = testDb.rawQuery(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'verses_fts'",
                    null,
                ).use { it.moveToFirst() }
                hasSchema && hasFts
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun copyDatabaseFromAssets(targetFile: File) {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "$ASSET_DB_NAME.tmp")
        context.assets.open(ASSET_DB_NAME).use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun buildLocalFtsIndex(dbFile: File) {
        SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { rwDb ->
            rwDb.beginTransaction()
            try {
                rwDb.execSQL("DROP TABLE IF EXISTS verses_fts")
                rwDb.execSQL("CREATE VIRTUAL TABLE verses_fts USING fts4(text_norm)")
                val insertStmt = rwDb.compileStatement("INSERT INTO verses_fts(docid, text_norm) VALUES (?, ?)")
                rwDb.rawQuery("SELECT id, text FROM verses", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val text = cursor.getString(1)
                        insertStmt.clearBindings()
                        insertStmt.bindLong(1, id)
                        insertStmt.bindString(2, BibleQueryParser.normalize(text))
                        insertStmt.executeInsert()
                    }
                }
                insertStmt.close()
                rwDb.setTransactionSuccessful()
            } finally {
                rwDb.endTransaction()
            }
        }
    }

    fun getAllBooks(): List<Book> {
        cachedBooks?.let { return it }
        val result = mutableListOf<Book>()
        openDatabase().rawQuery(
            "SELECT id, code, name, name_norm, short_name, testament, category, chapter_count, verse_count, aliases FROM books ORDER BY id ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    Book(
                        id = cursor.getInt(0),
                        code = cursor.getString(1),
                        name = cursor.getString(2),
                        nameNorm = cursor.getString(3),
                        shortName = cursor.getString(4),
                        testament = cursor.getString(5),
                        category = cursor.getString(6),
                        chapterCount = cursor.getInt(7),
                        verseCount = cursor.getInt(8),
                        aliases = cursor.getString(9).split("|").filter { it.isNotBlank() },
                    ),
                )
            }
        }
        cachedBooks = result
        return result
    }

    fun getMaxVerseByBookChapter(): Map<Pair<Int, Int>, Int> {
        cachedMaxVerses?.let { return it }
        val map = HashMap<Pair<Int, Int>, Int>(1280)
        openDatabase().rawQuery(
            "SELECT book_id, chapter, MAX(verse) FROM verses GROUP BY book_id, chapter",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                map[cursor.getInt(0) to cursor.getInt(1)] = cursor.getInt(2)
            }
        }
        openDatabase().rawQuery(
            "SELECT book_id, chapter, MAX(verse_end) FROM omitted_interpolations GROUP BY book_id, chapter",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val key = cursor.getInt(0) to cursor.getInt(1)
                val endV = cursor.getInt(2)
                if (endV > (map[key] ?: 0)) {
                    map[key] = endV
                }
            }
        }
        cachedMaxVerses = map
        return map
    }

    fun getBook(bookId: Int): Book? = getAllBooks().firstOrNull { it.id == bookId }

    fun getChapterVerses(bookId: Int, chapter: Int): List<Verse> {
        val result = mutableListOf<Verse>()
        openDatabase().rawQuery(
            "SELECT id, book_id, chapter, verse, text, original_text, footnote FROM verses WHERE book_id = ? AND chapter = ? ORDER BY verse ASC",
            arrayOf(bookId.toString(), chapter.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    Verse(
                        id = cursor.getInt(0),
                        bookId = cursor.getInt(1),
                        chapter = cursor.getInt(2),
                        verse = cursor.getInt(3),
                        text = cursor.getString(4),
                        originalText = if (cursor.isNull(5)) null else cursor.getString(5),
                        footnote = if (cursor.isNull(6)) null else cursor.getString(6),
                    ),
                )
            }
        }
        return result
    }

    fun getVerse(bookId: Int, chapter: Int, verse: Int): Verse? {
        openDatabase().rawQuery(
            "SELECT id, book_id, chapter, verse, text, original_text, footnote FROM verses WHERE book_id = ? AND chapter = ? AND verse = ? LIMIT 1",
            arrayOf(bookId.toString(), chapter.toString(), verse.toString()),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return Verse(
                    id = cursor.getInt(0),
                    bookId = cursor.getInt(1),
                    chapter = cursor.getInt(2),
                    verse = cursor.getInt(3),
                    text = cursor.getString(4),
                    originalText = if (cursor.isNull(5)) null else cursor.getString(5),
                    footnote = if (cursor.isNull(6)) null else cursor.getString(6),
                )
            }
        }
        return null
    }

    fun getVersesInRange(bookId: Int, chapter: Int, startVerse: Int, endVerse: Int): List<SearchResult> {
        val book = getBook(bookId) ?: return emptyList()
        val result = mutableListOf<SearchResult>()
        openDatabase().rawQuery(
            "SELECT verse, text FROM verses WHERE book_id = ? AND chapter = ? AND verse BETWEEN ? AND ? ORDER BY verse ASC",
            arrayOf(bookId.toString(), chapter.toString(), startVerse.toString(), endVerse.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    SearchResult(
                        bookId = book.id,
                        bookName = book.name,
                        bookShortName = book.shortName,
                        testament = book.testament,
                        chapter = chapter,
                        verse = cursor.getInt(0),
                        text = cursor.getString(1),
                    ),
                )
            }
        }
        return result
    }

    // region Offline Cross-References (193,243 curated links across all 66 books)

    fun getCrossReferences(bookId: Int, chapter: Int, verse: Int): List<CrossReferenceItem> {
        val fromRef = bookId * 1_000_000 + chapter * 1_000 + verse
        val list = mutableListOf<CrossReferenceItem>()
        openDatabase().rawQuery(
            """
            SELECT c.to_book, b.name, b.testament, c.to_ch, c.to_v, c.to_v_end, c.votes, v.text
            FROM cross_references c
            JOIN books b ON b.id = c.to_book
            JOIN verses v ON v.book_id = c.to_book AND v.chapter = c.to_ch AND v.verse = c.to_v
            WHERE c.from_ref = ?
            ORDER BY c.votes DESC
            LIMIT 10
            """.trimIndent(),
            arrayOf(fromRef.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    CrossReferenceItem(
                        toBookId = c.getInt(0),
                        toBookName = c.getString(1),
                        toTestament = c.getString(2),
                        toChapter = c.getInt(3),
                        toVerseStart = c.getInt(4),
                        toVerseEnd = c.getInt(5),
                        votes = c.getInt(6),
                        previewText = c.getString(7),
                    ),
                )
            }
        }
        return list
    }

    // endregion

    // region Offline Strong's Hebrew & Greek Lexicon (14,197 entries)

    fun lookupLexiconForWord(surface: String, isHebrew: Boolean): List<LexiconEntry> {
        val lang = if (isHebrew) "he" else "gr"
        val candidates = OriginalLanguageHelper.candidateLookupKeys(surface, isHebrew)
        if (candidates.isEmpty()) return emptyList()

        val found = LinkedHashMap<String, LexiconEntry>()
        val dbRef = openDatabase()

        // 1. Exact stem matches in priority order
        for (key in candidates) {
            if (found.size >= 4) break
            dbRef.rawQuery(
                "SELECT code, lang, lemma, translit, gloss_es, definition FROM strongs_lexicon WHERE lang = ? AND lemma_norm = ? LIMIT 4",
                arrayOf(lang, key),
            ).use { c ->
                while (c.moveToNext()) {
                    val entry = cursorToLexicon(c)
                    found.putIfAbsent(entry.code, entry)
                }
            }
        }

        // 2. Prefix fallback if no exact stem matched (useful for conjugated Hebrew/Greek verbs)
        if (found.isEmpty()) {
            val stem = candidates.lastOrNull()?.take(if (isHebrew) 3 else 4).orEmpty()
            if (stem.length >= 2) {
                dbRef.rawQuery(
                    "SELECT code, lang, lemma, translit, gloss_es, definition FROM strongs_lexicon WHERE lang = ? AND lemma_norm LIKE ? ORDER BY LENGTH(lemma_norm) ASC LIMIT 4",
                    arrayOf(lang, "$stem%"),
                ).use { c ->
                    while (c.moveToNext()) {
                        val entry = cursorToLexicon(c)
                        found.putIfAbsent(entry.code, entry)
                    }
                }
            }
        }

        return found.values.toList()
    }

    fun searchLexicon(rawQuery: String, langFilter: String? = null, limit: Int = 25): List<LexiconEntry> {
        val q = rawQuery.trim()
        if (q.isEmpty()) return emptyList()
        val upper = q.uppercase()
        val results = mutableListOf<LexiconEntry>()
        val dbRef = openDatabase()

        // Direct Strong's code lookup (e.g. "H430", "G26", "G3056")
        if (Regex("^[HG]\\d{1,4}$").matches(upper)) {
            dbRef.rawQuery(
                "SELECT code, lang, lemma, translit, gloss_es, definition FROM strongs_lexicon WHERE code = ? LIMIT 1",
                arrayOf(upper),
            ).use { c ->
                while (c.moveToNext()) results.add(cursorToLexicon(c))
            }
            if (results.isNotEmpty()) return results
        }

        val like = "%${q.lowercase()}%"
        val sql = buildString {
            append(
                """
                SELECT code, lang, lemma, translit, gloss_es, definition
                FROM strongs_lexicon
                WHERE (LOWER(code) LIKE ? OR LOWER(translit) LIKE ? OR LOWER(COALESCE(gloss_es, '')) LIKE ? OR LOWER(definition) LIKE ? OR lemma LIKE ?)
                """.trimIndent(),
            )
            if (langFilter != null) append(" AND lang = ?")
            append(" ORDER BY CASE WHEN gloss_es IS NOT NULL THEN 0 ELSE 1 END, LENGTH(code) ASC LIMIT ?")
        }
        val args = if (langFilter != null) {
            arrayOf(like, like, like, like, "%$q%", langFilter, limit.toString())
        } else {
            arrayOf(like, like, like, like, "%$q%", limit.toString())
        }
        dbRef.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) results.add(cursorToLexicon(c))
        }
        return results
    }

    private fun cursorToLexicon(c: android.database.Cursor) = LexiconEntry(
        code = c.getString(0),
        lang = c.getString(1),
        lemma = c.getString(2),
        translit = c.getString(3),
        glossEs = if (c.isNull(4)) null else c.getString(4),
        definition = c.getString(5),
    )

    // endregion

    fun getOmittedNotes(bookId: Int, chapter: Int): List<OmittedNote> {
        val bookName = getBook(bookId)?.name ?: ""
        val result = mutableListOf<OmittedNote>()
        openDatabase().rawQuery(
            "SELECT id, book_id, chapter, verse_start, verse_end, label, reason, manuscripts FROM omitted_interpolations WHERE book_id = ? AND chapter = ? ORDER BY verse_start ASC",
            arrayOf(bookId.toString(), chapter.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    OmittedNote(
                        id = cursor.getInt(0),
                        bookId = cursor.getInt(1),
                        bookName = bookName,
                        chapter = cursor.getInt(2),
                        verseStart = cursor.getInt(3),
                        verseEnd = cursor.getInt(4),
                        label = cursor.getString(5),
                        reason = cursor.getString(6),
                        manuscripts = cursor.getString(7),
                    ),
                )
            }
        }
        return result
    }

    fun getAllOmittedNotes(): List<OmittedNote> {
        val booksById = getAllBooks().associateBy { it.id }
        val result = mutableListOf<OmittedNote>()
        openDatabase().rawQuery(
            "SELECT id, book_id, chapter, verse_start, verse_end, label, reason, manuscripts FROM omitted_interpolations ORDER BY book_id ASC, chapter ASC, verse_start ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val bid = cursor.getInt(1)
                result.add(
                    OmittedNote(
                        id = cursor.getInt(0),
                        bookId = bid,
                        bookName = booksById[bid]?.name ?: "",
                        chapter = cursor.getInt(2),
                        verseStart = cursor.getInt(3),
                        verseEnd = cursor.getInt(4),
                        label = cursor.getString(5),
                        reason = cursor.getString(6),
                        manuscripts = cursor.getString(7),
                    ),
                )
            }
        }
        return result
    }

    fun searchFullText(
        rawQuery: String,
        testamentFilter: String? = null,
        limit: Int = 80,
    ): List<SearchResult> {
        val norm = BibleQueryParser.normalize(rawQuery)
        val tokens = norm.replace(Regex("[:\\-]"), " ")
            .split(" ")
            .filter { it.length >= 2 }
            .distinct()
            .take(8)
        if (tokens.isEmpty()) return emptyList()

        val strictMatch = tokens.joinToString(" ") { "${it.replace("\"", "")}*" }
        val strictResults = runFtsQuery(strictMatch, testamentFilter, limit)
        if (strictResults.isNotEmpty() || tokens.size == 1) {
            return strictResults
        }

        val orMatch = tokens.joinToString(" OR ") { "${it.replace("\"", "")}*" }
        val candidates = runFtsQuery(orMatch, testamentFilter, (limit * 2).coerceAtMost(160))
        return candidates
            .sortedByDescending { res ->
                val normText = BibleQueryParser.normalize(res.text)
                tokens.count { tok -> normText.contains(tok) }
            }
            .take(limit)
    }

    private fun runFtsQuery(
        ftsExpression: String,
        testamentFilter: String?,
        limit: Int,
    ): List<SearchResult> {
        val results = mutableListOf<SearchResult>()
        val sql = buildString {
            append(
                """
                SELECT v.book_id, b.name, b.short_name, b.testament, v.chapter, v.verse, v.text
                FROM verses_fts f
                JOIN verses v ON v.id = f.docid
                JOIN books b ON b.id = v.book_id
                WHERE verses_fts MATCH ?
                """.trimIndent(),
            )
            if (testamentFilter != null) {
                append(" AND b.testament = ?")
            }
            append(" ORDER BY v.book_id ASC, v.chapter ASC, v.verse ASC LIMIT ?")
        }

        val args = if (testamentFilter != null) {
            arrayOf(ftsExpression, testamentFilter, limit.toString())
        } else {
            arrayOf(ftsExpression, limit.toString())
        }

        try {
            openDatabase().rawQuery(sql, args).use { cursor ->
                while (cursor.moveToNext()) {
                    results.add(
                        SearchResult(
                            bookId = cursor.getInt(0),
                            bookName = cursor.getString(1),
                            bookShortName = cursor.getString(2),
                            testament = cursor.getString(3),
                            chapter = cursor.getInt(4),
                            verse = cursor.getInt(5),
                            text = cursor.getString(6),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            // Safe fallback
        }
        return results
    }

    fun getMetadata(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        openDatabase().rawQuery("SELECT key, value FROM metadata", null).use { cursor ->
            while (cursor.moveToNext()) {
                map[cursor.getString(0)] = cursor.getString(1)
            }
        }
        return map
    }
}
