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
        Book(62, "1JN", "1 Juan", "1 juan", "1 Jn", "NT", "Epístolas", 5, 105, listOf("1 juan", "primera de juan", "1 jn")),
        Book(65, "JUD", "Judas", "judas", "Jud", "NT", "Epístolas", 1, 25, listOf("judas", "jud")),
        Book(66, "REV", "Apocalipsis", "apocalipsis", "Apoc", "NT", "Profecía", 22, 404, listOf("apocalipsis", "apoc", "revelacion")),
    )

    @Test
    fun parsesDirectCitationWithColon() {
        val intent = BibleQueryParser.parse("Juan 3:16", sampleBooks)
        assertEquals(
            ParsedBibleIntent.PassageRef(43, "Juan", 3, 16, null),
            intent,
        )
    }

    @Test
    fun parsesNaturalSpokenSpanishWithNumbers() {
        val intent = BibleQueryParser.parse("búscame primera de corintios trece del cuatro al ocho", sampleBooks)
        assertEquals(
            ParsedBibleIntent.PassageRef(46, "1 Corintios", 13, 4, 8),
            intent,
        )
    }

    @Test
    fun parsesSpokenPsalmAbove100() {
        val intent = BibleQueryParser.parse("qué dice el salmo ciento diecinueve ciento cinco", sampleBooks)
        assertEquals(
            ParsedBibleIntent.PassageRef(19, "Salmos", 119, 105, null),
            intent,
        )
    }

    @Test
    fun distinguishesFirstJohnFromGospelOfJohn() {
        val intent = BibleQueryParser.parse("primera de juan cinco siete", sampleBooks)
        assertEquals(
            ParsedBibleIntent.PassageRef(62, "1 Juan", 5, 7, null),
            intent,
        )
    }

    @Test
    fun parsesSingleChapterBookShortcut() {
        val intent = BibleQueryParser.parse("Judas 24", sampleBooks)
        assertEquals(
            ParsedBibleIntent.PassageRef(65, "Judas", 1, 24, null),
            intent,
        )
    }

    @Test
    fun parsesVoiceNavigationCommands() {
        assertEquals(
            ParsedBibleIntent.VoiceCommand(VoiceAction.NEXT_CHAPTER),
            BibleQueryParser.parse("siguiente capítulo", sampleBooks),
        )
        assertEquals(
            ParsedBibleIntent.VoiceCommand(VoiceAction.READ_ALOUD),
            BibleQueryParser.parse("léelo en voz alta", sampleBooks),
        )
    }

    @Test
    fun fallsBackToCleanKeywordSearchForTopics() {
        val intent = BibleQueryParser.parse("búscame versículos sobre el amor y el perdón", sampleBooks)
        assertTrue(intent is ParsedBibleIntent.KeywordSearch)
        val kw = intent as ParsedBibleIntent.KeywordSearch
        assertEquals(listOf("amor", "perdon"), kw.tokens)
    }
}
