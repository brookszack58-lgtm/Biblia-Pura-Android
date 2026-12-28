package com.bibliapura.app.domain

import com.bibliapura.app.model.Book
import com.bibliapura.app.model.ParsedBibleIntent
import com.bibliapura.app.model.VoiceAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleQueryParserTest {

    private val sampleBooks = listOf(
        Book(1, "GEN", "Génesis", "genesis", "Gén", "AT", "Pentateuco", 50, 1533, listOf("genesis", "gen", "gn")),
        Book(19, "PSA", "Salmos", "salmos", "Sal", "AT", "Poéticos", 150, 2461, listOf("salmos", "salmo", "sal")),
        Book(43, "JHN", "Juan", "juan", "Jn", "NT", "Evangelios", 21, 866, listOf("juan", "jn")),
        Book(45, "ROM", "Romanos", "romanos", "Rom", "NT", "Epístolas", 16, 431, listOf("romanos", "rom")),
        Book(46, "1CO", "1 Corintios", "1 corintios", "1 Cor", "NT", "Epístolas", 16, 437, listOf("1 corintios", "primera de corintios", "1 cor")),
        Book(49, "EPH", "Efesios", "efesios", "Efe", "NT", "Epístolas", 6, 155, listOf("efesios", "efe")),
        Book(50, "PHP", "Filipenses", "filipenses", "Fil", "NT", "Epístolas", 4, 104, listOf("filipenses", "fil")),
        Book(58, "HEB", "Hebreos", "hebreos", "Heb", "NT", "Epístolas", 13, 303, listOf("hebreos", "heb")),
        Book(62, "1JN", "1 Juan", "1 juan", "1 Jn", "NT", "Epístolas", 5, 105, listOf("1 juan", "primera de juan", "1 jn")),
        Book(65, "JUD", "Judas", "judas", "Jud", "NT", "Epístolas", 1, 25, listOf("judas", "jud")),
        Book(66, "REV", "Apocalipsis", "apocalipsis", "Apoc", "NT", "Profecía", 22, 404, listOf("apocalipsis", "apoc", "revelacion")),
    )

    private val maxVerses = mapOf(
        (1 to 1) to 31,
        (19 to 2) to 12,
        (19 to 23) to 6,
        (19 to 119) to 176,
        (43 to 3) to 36,
        (45 to 8) to 39,
        (46 to 13) to 13,
        (49 to 2) to 22,
        (50 to 4) to 23,
        (58 to 11) to 40,
        (62 to 5) to 21,
        (65 to 1) to 25,
        (66 to 2) to 29,
        (66 to 21) to 27,
    )

    @Test
    fun parsesDirectCitationWithColon() {
        val intent = BibleQueryParser.parse("Juan 3:16", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(43, "Juan", 3, 16, null), intent)
    }

    @Test
    fun splitsMergedDigitsForFirstJohn57() {
        // Exact bug reported by user: saying "búscame 1 Juan 5:7" transcribed as "1 Juan 57"
        val intent = BibleQueryParser.parse("búscame 1 Juan 57", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), intent)
    }

    @Test
    fun splitsMergedDigitsWithOrdinalPrefix1DeJuan57() {
        val intent = BibleQueryParser.parse("búscame 1 de Juan 57", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), intent)
    }

    @Test
    fun splitsMergedDigitsForJuan316AndRomanos828AndFilipenses413() {
        assertEquals(
            ParsedBibleIntent.PassageRef(43, "Juan", 3, 16, null),
            BibleQueryParser.parse("Juan 316", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.PassageRef(45, "Romanos", 8, 28, null),
            BibleQueryParser.parse("Romanos 828", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.PassageRef(50, "Filipenses", 4, 13, null),
            BibleQueryParser.parse("Filipenses 413", sampleBooks, maxVerses),
        )
    }

    @Test
    fun disambiguatesPsalm231UsingChapterVerseBounds() {
        // Salmos 2 only has 12 verses, so 231 can ONLY be Salmos 23:1!
        val intent = BibleQueryParser.parse("Salmo 231", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(19, "Salmos", 23, 1, null), intent)
    }

    @Test
    fun splitsSixDigitPsalm119105() {
        val intent = BibleQueryParser.parse("Salmos 119105", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(19, "Salmos", 119, 105, null), intent)
    }

    @Test
    fun providesAlternateForAmbiguousMergedReference() {
        // Apocalipsis 214 can be 2:14 or 21:4 (both valid!)
        val intent = BibleQueryParser.parse("Apocalipsis 214", sampleBooks, maxVerses) as ParsedBibleIntent.PassageRef
        val allRefs = (listOf(intent) + intent.alternates).map { it.chapter to it.startVerse }.toSet()
        assertEquals(setOf(2 to 14, 21 to 4), allRefs)
    }

    @Test
    fun parsesSpokenSeparatorsDosPuntosYCon() {
        assertEquals(
            ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null),
            BibleQueryParser.parse("1 Juan 5 dos puntos 7", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null),
            BibleQueryParser.parse("primera de Juan 5 y 7", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null),
            BibleQueryParser.parse("1ª de Juan 5.7", sampleBooks, maxVerses),
        )
    }

    @Test
    fun parsesNaturalSpokenSpanishWithNumbersAndRange() {
        val intent = BibleQueryParser.parse("búscame primera de corintios trece del cuatro al ocho", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(46, "1 Corintios", 13, 4, 8), intent)
    }

    @Test
    fun parsesSpokenPsalmAbove100() {
        val intent = BibleQueryParser.parse("qué dice el salmo ciento diecinueve ciento cinco", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(19, "Salmos", 119, 105, null), intent)
    }

    @Test
    fun parsesMidSentenceConversationalMention() {
        val intent = BibleQueryParser.parse("estábamos hablando ahorita de primera de Juan 57 y me encantó", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), intent)
    }

    @Test
    fun parsesPhoneticAsrMishearings() {
        assertEquals(
            ParsedBibleIntent.PassageRef(49, "Efesios", 2, 8, null),
            BibleQueryParser.parse("efecios 28", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.PassageRef(58, "Hebreos", 11, 1, null),
            BibleQueryParser.parse("ebreos 11 1", sampleBooks, maxVerses),
        )
    }

    @Test
    fun picksBestHypothesisFromAsrAlternatives() {
        val (matchedText, intent) = BibleQueryParser.parseBestHypothesis(
            hypotheses = listOf("1 Juan 57", "1 Juan 5:7", "primera Juan 57"),
            books = sampleBooks,
            maxVersesByChapter = maxVerses,
        )
        assertEquals("1 Juan 5:7", matchedText)
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), intent)
    }

    @Test
    fun stitchesTwoTurnPausedReference() {
        // User paused after "1 Juan", then said "57" or "versículo 7"
        val followMerged = BibleQueryParser.parse(
            rawInput = "57",
            books = sampleBooks,
            maxVersesByChapter = maxVerses,
            contextBookId = 62,
            contextChapter = 1,
        )
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), followMerged)

        val followVerse = BibleQueryParser.parse(
            rawInput = "versículo 7",
            books = sampleBooks,
            maxVersesByChapter = maxVerses,
            contextBookId = 62,
            contextChapter = 5,
        )
        assertEquals(ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null), followVerse)
    }

    @Test
    fun parsesSingleChapterBookShortcut() {
        val intent = BibleQueryParser.parse("Judas 24", sampleBooks, maxVerses)
        assertEquals(ParsedBibleIntent.PassageRef(65, "Judas", 1, 24, null), intent)
    }

    @Test
    fun parsesVoiceNavigationCommands() {
        assertEquals(
            ParsedBibleIntent.VoiceCommand(VoiceAction.NEXT_CHAPTER),
            BibleQueryParser.parse("siguiente capítulo", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.VoiceCommand(VoiceAction.READ_ALOUD),
            BibleQueryParser.parse("léelo en voz alta", sampleBooks, maxVerses),
        )
        assertEquals(
            ParsedBibleIntent.VoiceCommand(VoiceAction.OPEN_LAST_FOUND),
            BibleQueryParser.parse("ábrelo", sampleBooks, maxVerses),
        )
    }

    @Test
    fun fallsBackToCleanKeywordSearchForTopics() {
        val intent = BibleQueryParser.parse("necesito un texto sobre el amor y el perdón", sampleBooks, maxVerses)
        assertTrue(intent is ParsedBibleIntent.KeywordSearch)
        val kw = intent as ParsedBibleIntent.KeywordSearch
        assertEquals(listOf("amor", "perdon"), kw.tokens)
    }
}
