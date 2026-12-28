package com.bibliapura.app.domain

import com.bibliapura.app.model.Book
import com.bibliapura.app.model.ReadingPlanType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OriginalLanguageAndPlanTest {

    @Test
    fun tokenizesAndTransliteratesHebrewGenesis1_1() {
        val gen11 = "בְּרֵאשִׁ֖ית בָּרָ֣א אֱלֹהִ֑ים אֵ֥ת הַשָּׁמַ֖יִם וְאֵ֥ת הָאָֽרֶץ׃"
        val tokens = OriginalLanguageHelper.tokenizeVerse(gen11, isHebrew = true)
        assertEquals(7, tokens.size)
        assertEquals("בראשית", tokens[0].normalized)
        assertTrue(tokens[0].translit.contains("reshit"))
        assertEquals("אלהים", tokens[2].normalized)

        // Prefix stripping: "השמים" (the heavens) must yield root "שמים" for Strong's lookup
        val stems = OriginalLanguageHelper.candidateLookupKeys(tokens[4].surface, isHebrew = true)
        assertTrue("Expected root שמים in $stems", stems.contains("שמים"))
    }

    @Test
    fun tokenizesAndTransliteratesCriticalGreekJohn3_16() {
        val jhn316 = "Οὕτως γὰρ ἠγάπησεν ὁ Θεὸς τὸν κόσμον"
        val tokens = OriginalLanguageHelper.tokenizeVerse(jhn316, isHebrew = false)
        assertEquals(7, tokens.size)
        assertEquals("hutos", tokens[0].translit)
        assertEquals("ho", tokens[3].translit)
        assertEquals("theos", tokens[4].translit)
        assertEquals("θεοσ", tokens[4].normalized)
        assertEquals("iesus", OriginalLanguageHelper.transliterateGreekWord("Ἰησοῦς"))

        // Accusative "κόσμον" must generate nominative "κοσμοσ" for Strong's lookup
        val stems = OriginalLanguageHelper.candidateLookupKeys(tokens[6].surface, isHebrew = false)
        assertTrue("Expected nominative κοσμοσ in $stems", stems.contains("κοσμοσ"))
    }

    @Test
    fun readingPlansCoverExactCanonicalChapterTotals() {
        // Minimal 66-book chapter-count fixture matching canonical counts (total = 1189)
        val chapterCounts = listOf(
            50, 40, 27, 36, 34, 24, 21, 4, 31, 24, 22, 25, 29, 36, 10, 13, 10, 42, 150, 31,
            12, 8, 66, 52, 5, 48, 12, 14, 3, 9, 1, 4, 7, 3, 3, 3, 2, 14, 4,
            28, 16, 24, 21, 28, 16, 16, 13, 6, 6, 4, 4, 5, 3, 6, 4, 3, 1, 13, 5, 5, 3, 5, 1, 1, 1, 22,
        )
        val books = chapterCounts.mapIndexed { idx, ch ->
            val id = idx + 1
            Book(id, "B$id", "Libro $id", "libro $id", "L$id", if (id <= 39) "AT" else "NT", "Cat", ch, ch * 20, emptyList())
        }

        assertEquals(1189, ReadingPlanEngine.getAllChaptersForPlan(ReadingPlanType.FULL_BIBLE_365, books).size)
        assertEquals(260, ReadingPlanEngine.getAllChaptersForPlan(ReadingPlanType.NEW_TESTAMENT_90, books).size)
        assertEquals(181, ReadingPlanEngine.getAllChaptersForPlan(ReadingPlanType.WISDOM_60, books).size)

        // Verify all 365 days partition all 1,189 chapters without gaps
        val scheduled = (1..365).flatMap { d ->
            ReadingPlanEngine.getChaptersForDay(ReadingPlanType.FULL_BIBLE_365, d, books)
        }
        assertEquals(1189, scheduled.size)
        assertEquals("1:1", scheduled.first().chapterKey)
        assertEquals("66:22", scheduled.last().chapterKey)
    }

    @Test
    fun calculatesDailyStreakAccurately() {
        val today = 20_000L
        assertEquals(3, ReadingPlanEngine.calculateStreak(listOf(today, today - 1, today - 2, today - 5), today))
        assertEquals(2, ReadingPlanEngine.calculateStreak(listOf(today - 1, today - 2), today))
        assertEquals(0, ReadingPlanEngine.calculateStreak(listOf(today - 3, today - 4), today))
    }

    @Test
    fun dailyVerseBankNeverContainsOmittedScribalVerses() {
        for (day in 0..365) {
            val (bookId, ch, v) = ReadingPlanEngine.pickDailyVerseCoord(day)
            assertTrue(bookId in 1..66)
            assertTrue(!(bookId == 41 && ch == 16 && v >= 9))
            assertTrue(!(bookId == 43 && ((ch == 7 && v == 53) || (ch == 8 && v <= 11))))
            assertTrue(!(bookId == 44 && ch == 8 && v == 37))
        }
    }
}
