package com.bibliapura.app.domain

import com.bibliapura.app.model.Book
import com.bibliapura.app.model.ParsedBibleIntent
import com.bibliapura.app.model.VoiceAction
import java.text.Normalizer

/**
 * High-accuracy Spanish Bible citation, spoken voice, and keyword parser.
 *
 * Specifically engineered for real-time Android SpeechRecognizer transcripts:
 * - Splits merged chapter+verse digits using exact canonical chapter & verse bounds
 *   (e.g., "1 Juan 57" -> 1 Juan 5:7, "Juan 316" -> Juan 3:16, "Salmo 231" -> Salmos 23:1,
 *   "Romanos 828" -> Romanos 8:28, "Filipenses 413" -> Filipenses 4:13, "Salmo 119105" -> 119:105).
 * - Evaluates all ASR hypotheses (up to 5 candidates) and picks the strongest valid citation.
 * - Handles Spanish ordinals ("primera de", "1 de", "1ª", "2da"), spoken separators ("dos puntos",
 *   "punto", "coma", "con", "y"), phonetic Latin American ASR variants, mid-sentence mentions,
 *   and two-turn paused utterances ("1 Juan" followed by "5 7" or "57").
 */
object BibleQueryParser {

    private val FILLER_PREFIXES = listOf(
        "buscame el libro de", "buscame en el libro de", "buscame en", "buscame",
        "busca el libro de", "busca en el libro de", "busca versiculos sobre",
        "busca versiculos de", "busca textos sobre", "busca textos de",
        "busca sobre", "busca en", "busca", "buscar versiculos sobre", "buscar",
        "leeme el libro de", "leeme en", "leeme", "lee el libro de", "lee",
        "muestrame el libro de", "muestrame", "abre el libro de", "abre en", "abre",
        "ir a", "ve a", "llevame a", "quiero leer", "quiero ver", "quiero buscar",
        "necesito un texto sobre", "necesito versiculos sobre", "necesito buscar",
        "que dice en el libro de", "que dice en", "que dice el", "que dice la", "que dice",
        "donde dice", "donde esta", "donde habla de", "donde habla sobre",
        "hablame de", "estaba hablando de", "citame", "dime", "en el libro de",
        "el libro de", "evangelio segun", "evangelio de", "carta a los", "carta de",
        "epistola a los", "epistola de", "libro de",
    )

    private val STOP_WORDS = setOf(
        "de", "del", "la", "las", "el", "los", "un", "una", "unos", "unas",
        "en", "por", "para", "con", "sin", "sobre", "que", "cual", "como",
        "donde", "cuando", "quien", "este", "esta", "eso", "esa", "al", "y",
        "o", "a", "se", "su", "sus", "mi", "mis", "tu", "tus", "me", "te",
        "nos", "le", "les", "lo", "versiculo", "versiculos", "verso", "versos",
        "capitulo", "capitulos", "texto", "textos", "cita", "citas", "pasaje",
        "biblia", "dice", "habla", "acerca", "buscame", "busca", "buscar",
        "quiero", "necesito", "puedes", "favor", "porfavor", "hola", "oye",
        "mira", "fijate", "ahorita", "verdad", "entonces", "bueno", "pues",
    )

    // Normalize spoken & ASR ordinal prefixes before numbered books:
    // "primera de Juan", "1 de Juan", "1ra de Juan", "1a Juan", "uno de Juan" -> "1 juan"
    private val ORDINAL_BOOK_PREFIXES = listOf(
        Regex("\\b(primera|primero|primer|1ra|1ro|1a|1o|uno|1)\\s+(?:carta\\s+|epistola\\s+|libro\\s+)?(?:de\\s+los\\s+|a\\s+los\\s+|de\\s+)") to "1 ",
        Regex("\\b(primera|primero|primer|1ra|1ro|1a|1o)\\s+") to "1 ",
        Regex("\\b(segunda|segundo|2da|2do|2a|2o|dos|2)\\s+(?:carta\\s+|epistola\\s+|libro\\s+)?(?:de\\s+los\\s+|a\\s+los\\s+|de\\s+)") to "2 ",
        Regex("\\b(segunda|segundo|2da|2do|2a|2o)\\s+") to "2 ",
        Regex("\\b(tercera|tercero|tercer|3ra|3ro|3a|3o|tres|3)\\s+(?:carta\\s+|epistola\\s+|libro\\s+)?(?:de\\s+los\\s+|a\\s+los\\s+|de\\s+)") to "3 ",
        Regex("\\b(tercera|tercero|tercer|3ra|3ro|3a|3o)\\s+") to "3 ",
    )

    // Extra phonetic aliases commonly produced by Spanish Android SpeechRecognizer
    private val EXTRA_PHONETIC_ALIASES: Map<String, List<String>> = mapOf(
        "GEN" to listOf("genecis", "jenesis"),
        "EXO" to listOf("ecsodo"),
        "LEV" to listOf("lebitico"),
        "DEU" to listOf("deuteronimo"),
        "EZR" to listOf("ezdras"),
        "NEH" to listOf("nemias"),
        "EST" to listOf("esther"),
        "JOB" to listOf("jop"),
        "PSA" to listOf("psalmos", "psalmo"),
        "ECC" to listOf("eclesiaste"),
        "ISA" to listOf("izaias"),
        "JER" to listOf("geremias"),
        "EZK" to listOf("esequiel"),
        "HOS" to listOf("oceas"),
        "MIC" to listOf("mikeas"),
        "NAM" to listOf("naum"),
        "HAB" to listOf("abacuc", "habacuk"),
        "ZEP" to listOf("zofonias"),
        "HAG" to listOf("ajeo"),
        "ZEC" to listOf("sacarias"),
        "MAL" to listOf("malakias"),
        "ACT" to listOf("echos"),
        "EPH" to listOf("efecios"),
        "PHP" to listOf("filipences"),
        "COL" to listOf("colosences"),
        "1TH" to listOf("1 tesalonicences"),
        "2TH" to listOf("2 tesalonicences"),
        "PHM" to listOf("philemon"),
        "HEB" to listOf("ebreos"),
        "REV" to listOf("apocalipsi", "apocalipcis"),
    )

    fun normalize(input: String): String {
        val pre = input
            .replace('ª', 'a')
            .replace('º', 'o')
            .replace('—', '-')
            .replace('–', '-')
        val decomposed = Normalizer.normalize(pre.lowercase(), Normalizer.Form.NFD)
        val noDiacritics = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noDiacritics
            .replace(Regex("[^a-z0-9:\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Evaluates multiple ASR candidate transcriptions (e.g. ["1 Juan 57", "1 Juan 5:7"])
     * and returns the best parsed intent along with the matched display text.
     */
    fun parseBestHypothesis(
        hypotheses: List<String>,
        books: List<Book>,
        maxVersesByChapter: Map<Pair<Int, Int>, Int> = emptyMap(),
        contextBookId: Int? = null,
        contextChapter: Int? = null,
    ): Pair<String, ParsedBibleIntent?> {
        val cleanedList = hypotheses.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanedList.isEmpty()) return "" to null

        var bestText = cleanedList.first()
        var bestIntent: ParsedBibleIntent? = null
        var bestScore = Int.MIN_VALUE

        for ((index, candidate) in cleanedList.withIndex()) {
            val intent = parse(
                rawInput = candidate,
                books = books,
                maxVersesByChapter = maxVersesByChapter,
                contextBookId = contextBookId,
                contextChapter = contextChapter,
            ) ?: continue

            val score = when (intent) {
                is ParsedBibleIntent.VoiceCommand -> 95 - index * 2
                is ParsedBibleIntent.PassageRef -> {
                    var s = 100 - index * 3
                    if (intent.startVerse != null) s += 20
                    if (intent.endVerse != null) s += 5
                    // Prefer candidates that had explicit ":" or clear separation (no ambiguity alternates)
                    if (intent.alternates.isEmpty()) s += 10
                    if (candidate.contains(":")) s += 8
                    s
                }
                is ParsedBibleIntent.KeywordSearch -> 20 - index * 2
            }

            if (score > bestScore) {
                bestScore = score
                bestText = candidate
                bestIntent = intent
            }
        }
        return bestText to bestIntent
    }

    fun parse(
        rawInput: String,
        books: List<Book>,
        maxVersesByChapter: Map<Pair<Int, Int>, Int> = emptyMap(),
        contextBookId: Int? = null,
        contextChapter: Int? = null,
    ): ParsedBibleIntent? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val normalized = normalize(trimmed)
        if (normalized.isEmpty()) return null

        // 1. Check voice navigation commands
        detectVoiceCommand(normalized)?.let { return ParsedBibleIntent.VoiceCommand(it) }

        // 2. Try parsing a Bible book/chapter/verse reference anywhere inside the utterance
        parsePassageReference(normalized, books, maxVersesByChapter)?.let { return it }

        // 3. Two-turn follow-up context (e.g. user paused after "1 Juan", then said "5 7" or "57" or "versículo 7")
        if (contextBookId != null) {
            val contextBook = books.firstOrNull { it.id == contextBookId }
            if (contextBook != null) {
                parseNumericFollowUp(normalized, contextBook, contextChapter, maxVersesByChapter)
                    ?.let { return it }
            }
        }

        // 4. Fallback to ultra-fast FTS4 keyword search
        val cleaned = stripFillerPrefixes(normalized)
        val rawTokens = cleaned
            .replace(Regex("[:\\-]"), " ")
            .split(" ")
            .filter { it.length >= 2 }

        val meaningful = rawTokens.filterNot { it in STOP_WORDS }
        val finalTokens = if (meaningful.isNotEmpty()) meaningful else rawTokens
        if (finalTokens.isEmpty()) return null

        return ParsedBibleIntent.KeywordSearch(
            cleanedQuery = finalTokens.joinToString(" "),
            tokens = finalTokens,
        )
    }

    private fun detectVoiceCommand(norm: String): VoiceAction? {
        return when {
            norm.contains("siguiente capitulo") || norm.contains("proximo capitulo") || norm == "siguiente" ->
                VoiceAction.NEXT_CHAPTER
            norm.contains("capitulo anterior") || norm.contains("anterior capitulo") || norm == "anterior" ->
                VoiceAction.PREV_CHAPTER
            norm.contains("leer en voz alta") || norm.contains("leelo en voz alta") ||
                norm.contains("lee este capitulo") || norm.contains("reproducir audio") ||
                norm == "leelo" ->
                VoiceAction.READ_ALOUD
            norm.contains("deten la lectura") || norm.contains("parar lectura") ||
                norm.contains("callate") || norm.contains("silencio") || norm.contains("detener audio") ->
                VoiceAction.STOP_READING
            norm.contains("guardar en favoritos") || norm.contains("agrega a favoritos") ||
                norm.contains("marcar favorito") ->
                VoiceAction.SAVE_FAVORITE
            norm.contains("abrir notas") || norm.contains("ver mis notas") ->
                VoiceAction.OPEN_NOTES
            norm == "abrelo" || norm == "abrirlo" || norm == "abrir capitulo" ||
                norm == "ir ahi" || norm == "llevame ahi" ->
                VoiceAction.OPEN_LAST_FOUND
            else -> null
        }
    }

    private fun stripFillerPrefixes(norm: String): String {
        var cur = norm
        var changed = true
        while (changed) {
            changed = false
            for (prefix in FILLER_PREFIXES) {
                if (cur.startsWith("$prefix ")) {
                    cur = cur.removePrefix("$prefix ").trim()
                    changed = true
                    break
                }
            }
        }
        return cur
    }

    private fun normalizeCitationConnectors(input: String): String {
        var s = input
        for ((regex, repl) in ORDINAL_BOOK_PREFIXES) {
            s = regex.replace(s, repl)
        }
        return s
            .replace(Regex("\\bdos\\s+puntos\\b"), ":")
            .replace(Regex("\\bpunto\\b"), ":")
            .replace(Regex("\\bcoma\\b"), ":")
            .replace(Regex("\\bcapitulos?\\b"), " ")
            .replace(Regex("\\bversiculos?\\b"), ":")
            .replace(Regex("\\bversos?\\b"), ":")
            .replace(Regex("\\bdel\\b"), " ")
            .replace(Regex("\\bhasta\\s+el\\b"), "-")
            .replace(Regex("\\bhasta\\b"), "-")
            .replace(Regex("\\bal\\b"), "-")
            .replace(Regex("\\ben\\s+el\\b"), " ")
            .replace(Regex("(\\d)\\s+a\\s+(\\d)"), "$1-$2")
            .replace(Regex("\\s*:\\s*"), ":")
            .replace(Regex("\\s*-\\s*"), "-")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parsePassageReference(
        norm: String,
        books: List<Book>,
        maxVersesByChapter: Map<Pair<Int, Int>, Int>,
    ): ParsedBibleIntent.PassageRef? {
        val candidate = normalizeCitationConnectors(stripFillerPrefixes(norm))

        // Build alias lookup sorted longest-first so "1 juan" matches before "juan"
        val aliasEntries = mutableListOf<Pair<String, Book>>()
        for (book in books) {
            aliasEntries.add(book.nameNorm to book)
            for (alias in book.aliases) {
                val aNorm = normalize(alias)
                if (aNorm.isNotEmpty()) aliasEntries.add(aNorm to book)
            }
            for (extra in EXTRA_PHONETIC_ALIASES[book.code].orEmpty()) {
                aliasEntries.add(extra to book)
            }
        }
        aliasEntries.sortByDescending { it.first.length }

        for ((alias, book) in aliasEntries) {
            val pattern = Regex("(^|\\s)${Regex.escape(alias)}(\\s|:|$)")
            val match = pattern.find(candidate) ?: continue
            val afterBook = candidate.substring(match.range.last + 1).trimStart(' ', ':').trim()

            // Convert spoken Spanish number words to digits (handles "cinco siete", "tres dieciseis", "5 y 7", etc.)
            val numericTail = convertSpanishWordsToNumbers(afterBook)

            if (numericTail.isEmpty()) {
                if (alias.length >= 3 && (candidate == alias || candidate.removePrefix("el ").removePrefix("la ") == alias)) {
                    return ParsedBibleIntent.PassageRef(
                        bookId = book.id,
                        bookName = book.name,
                        chapter = 1,
                    )
                }
                continue
            }

            // Skip tiny 2-letter book abbreviations unless numbers start immediately after
            if (alias.length <= 2 && !numericTail.first().isDigit()) {
                continue
            }

            resolveNumericTailForBook(numericTail, book, maxVersesByChapter)?.let { return it }
        }
        return null
    }

    /**
     * Handles two-turn paused utterances when user says e.g. "1 Juan" (turn 1) then "57" or "versículo 7" (turn 2).
     */
    private fun parseNumericFollowUp(
        norm: String,
        book: Book,
        contextChapter: Int?,
        maxVersesByChapter: Map<Pair<Int, Int>, Int>,
    ): ParsedBibleIntent.PassageRef? {
        val mentionsVerseOnly = norm.startsWith("versiculo") || norm.startsWith("verso")
        val cleaned = normalizeCitationConnectors(norm).trimStart(':')
        val numericTail = convertSpanishWordsToNumbers(cleaned)
        if (numericTail.isEmpty() || !numericTail.first().isDigit()) return null

        // Make sure the utterance is actually mostly numeric (not a long keyword sentence containing one number)
        val alphaWords = norm.split(" ").filter {
            it.any { ch -> ch.isLetter() } && it !in setOf(
                "capitulo", "versiculo", "verso", "del", "al", "hasta", "con", "y", "el", "dos", "puntos",
                "uno", "un", "una", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve",
                "diez", "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete", "dieciocho",
                "diecinueve", "veinte", "veintiuno", "veintidos", "veintitres", "veinticuatro", "veinticinco",
                "veintiseis", "veintisiete", "veintiocho", "veintinueve", "treinta", "cuarenta", "cincuenta",
                "sesenta", "setenta", "ochenta", "noventa", "cien", "ciento",
            )
        }
        if (alphaWords.isNotEmpty()) return null

        if (mentionsVerseOnly && contextChapter != null) {
            val vMatch = Regex("^(\\d{1,3})(?:-(\\d{1,3}))?").find(numericTail) ?: return null
            val sv = vMatch.groupValues[1].toIntOrNull() ?: return null
            val ev = vMatch.groupValues[2].toIntOrNull()
            return ParsedBibleIntent.PassageRef(
                bookId = book.id,
                bookName = book.name,
                chapter = contextChapter.coerceIn(1, book.chapterCount),
                startVerse = sv,
                endVerse = ev?.takeIf { it >= sv },
            )
        }

        return resolveNumericTailForBook(numericTail, book, maxVersesByChapter)
    }

    /**
     * Resolves a normalized numeric tail (e.g., "5:7", "5 7", "57", "316", "13 4-8", "119105")
     * against the target book's exact chapter count and per-chapter verse bounds.
     */
    private fun resolveNumericTailForBook(
        numericTail: String,
        book: Book,
        maxVersesByChapter: Map<Pair<Int, Int>, Int>,
    ): ParsedBibleIntent.PassageRef? {
        // Case A: Explicit chapter + verse (separated by ":" or space): "5:7", "5 7", "13:4-8", "13 4-8"
        val explicitMatch = Regex("^(\\d{1,3})(?::|\\s+)(\\d{1,3})(?:-(\\d{1,3}))?").find(numericTail)
        if (explicitMatch != null) {
            val ch = explicitMatch.groupValues[1].toIntOrNull()
            val sv = explicitMatch.groupValues[2].toIntOrNull()
            val ev = explicitMatch.groupValues[3].toIntOrNull()
            if (ch != null && sv != null && ch in 1..book.chapterCount) {
                val maxV = maxVersesByChapter[book.id to ch] ?: 176
                if (sv in 1..maxV) {
                    return ParsedBibleIntent.PassageRef(
                        bookId = book.id,
                        bookName = book.name,
                        chapter = ch,
                        startVerse = sv,
                        endVerse = ev?.takeIf { it >= sv },
                    )
                }
            }
        }

        // Case B: Single number (could be chapter like "23", OR merged chapter+verse like "57" for 1 Juan 5:7,
        // "316" for Juan 3:16, "828" for Romanos 8:28, "231" for Salmo 23:1, "119105" for Salmo 119:105!)
        val singleMatch = Regex("^(\\d{1,6})(?:-(\\d{1,3}))?").find(numericTail) ?: return null
        val digits = singleMatch.groupValues[1]
        val endRange = singleMatch.groupValues[2].toIntOrNull()
        val num = digits.toIntOrNull() ?: return null

        // If the number is valid as a chapter number in this book (e.g. "Salmo 23", "Juan 3")
        if (num in 1..book.chapterCount) {
            // Check if there's an endRange -> e.g. "1 Juan 5-7" (sometimes ASR puts hyphen between chapter and verse!)
            if (endRange != null) {
                // If single-chapter book like "Judas 24-25"
                if (book.chapterCount == 1) {
                    return ParsedBibleIntent.PassageRef(book.id, book.name, 1, num, endRange.takeIf { it >= num })
                }
                // Treat "Juan 5-7" as chapter 5 verse 7 if endRange is valid verse in chapter num
                val maxV = maxVersesByChapter[book.id to num] ?: 176
                if (endRange in 1..maxV) {
                    return ParsedBibleIntent.PassageRef(book.id, book.name, num, endRange)
                }
            }
            return ParsedBibleIntent.PassageRef(
                bookId = book.id,
                bookName = book.name,
                chapter = num,
            )
        }

        // Single-chapter books shortcut: "Judas 24" -> Judas 1:24, "Filemón 15" -> Filemón 1:15
        if (book.chapterCount == 1) {
            val maxV = maxVersesByChapter[book.id to 1] ?: 60
            if (num in 1..maxV) {
                return ParsedBibleIntent.PassageRef(
                    bookId = book.id,
                    bookName = book.name,
                    chapter = 1,
                    startVerse = num,
                    endVerse = endRange?.takeIf { it >= num },
                )
            }
        }

        // Case C: SMART MERGED-DIGIT SPLITTER!
        // When Android SpeechRecognizer glues chapter + verse together (e.g. "1 Juan 57" -> "5" + "7",
        // "Juan 316" -> "3" + "16", "Salmos 231" -> "23" + "1", "Mateo 2819" -> "28" + "19")
        if (digits.length in 2..6) {
            val candidates = splitMergedChapterVerse(digits, book, maxVersesByChapter, endRange)
            if (candidates.isNotEmpty()) {
                val primary = candidates.first()
                val alts = candidates.drop(1)
                return primary.copy(alternates = alts)
            }
        }

        return null
    }

    /**
     * Generates all valid (chapter, verse) splits of a glued digit string like "57", "316", "231", "119105"
     * using exact chapter & verse boundaries of the book, ranked by natural likelihood.
     */
    private fun splitMergedChapterVerse(
        digits: String,
        book: Book,
        maxVersesByChapter: Map<Pair<Int, Int>, Int>,
        endRange: Int?,
    ): List<ParsedBibleIntent.PassageRef> {
        val valid = mutableListOf<Pair<Int, ParsedBibleIntent.PassageRef>>()

        for (splitIdx in 1 until digits.length) {
            val chPart = digits.substring(0, splitIdx)
            val vPart = digits.substring(splitIdx)
            if (chPart.startsWith("0") || vPart.startsWith("0")) continue

            val ch = chPart.toIntOrNull() ?: continue
            val v = vPart.toIntOrNull() ?: continue
            if (ch !in 1..book.chapterCount) continue

            val maxV = maxVersesByChapter[book.id to ch] ?: 176
            if (v !in 1..maxV) continue

            // Scoring heuristic when 2 splits are both valid (e.g. "214" in Apocalipsis -> 21:4 vs 2:14):
            // Favor balanced splits where chapter isn't disproportionately tiny compared to a multi-digit verse,
            // and prefer splits with exact verse-table validation.
            var priority = 50
            if (v <= 50) priority += 10
            if (chPart.length == vPart.length) priority += 8
            if (digits.length == 3 && chPart.length == 1 && vPart.length == 2 && v in 10..39) {
                // Classic 3-digit references like "316" (3:16), "828" (8:28), "413" (4:13), "126" (1:26)
                priority += 6
            }
            if (digits.length == 3 && chPart.length == 2 && vPart.length == 1 && ch >= 10) {
                // Classic late-chapter references like "231" (23:1), "214" (21:4), "535" (53:5)
                priority += 5
            }

            valid.add(
                priority to ParsedBibleIntent.PassageRef(
                    bookId = book.id,
                    bookName = book.name,
                    chapter = ch,
                    startVerse = v,
                    endVerse = endRange?.takeIf { it >= v && it <= maxV },
                ),
            )
        }

        return valid
            .sortedByDescending { it.first }
            .map { it.second }
            .distinctBy { it.chapter to it.startVerse }
    }

    /**
     * Converts Spanish spoken numbers (1..176, covering Psalm 119:176 and Psalm 150)
     * into digits while preserving range hyphens and colons.
     * Example: "cinco siete" -> "5 7", "5 y 7" -> "5 7", "tres dieciseis" -> "3 16",
     * "ciento diecinueve ciento cinco" -> "119 105", "trece cuatro - ocho" -> "13 4-8".
     */
    fun convertSpanishWordsToNumbers(input: String): String {
        if (input.isEmpty()) return ""
        val tokens = input
            .replace("-", " - ")
            .replace(":", " : ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        val out = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if (t == "-" || t == ":" || t.all { it.isDigit() }) {
                out.add(t)
                i++
                continue
            }

            val (num, consumed) = consumeSpanishNumber(tokens, i)
            if (num != null && consumed > 0) {
                out.add(num.toString())
                i += consumed
            } else if (t == "con" || t == "y" || t == "el") {
                // Skip spoken connectors between chapter and verse: "cinco con siete", "5 y 7", "5 el 7"
                i++
            } else {
                if (out.isNotEmpty()) break
                i++
            }
        }
        return out.joinToString(" ").replace(" : ", ":").replace(" - ", "-")
    }

    private fun consumeSpanishNumber(tokens: List<String>, start: Int): Pair<Int?, Int> {
        val units = mapOf(
            "uno" to 1, "un" to 1, "una" to 1, "primero" to 1, "primera" to 1,
            "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
            "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9,
        )
        val teensAndTwenties = mapOf(
            "diez" to 10, "once" to 11, "doce" to 12, "trece" to 13, "catorce" to 14,
            "quince" to 15, "dieciseis" to 16, "diecisiete" to 17, "dieciocho" to 18, "diecinueve" to 19,
            "veinte" to 20, "veintiuno" to 21, "veintiun" to 21, "veintidos" to 22, "veintitres" to 23,
            "veinticuatro" to 24, "veinticinco" to 25, "veintiseis" to 26, "veintisiete" to 27,
            "veintiocho" to 28, "veintinueve" to 29,
        )
        val tens = mapOf(
            "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50,
            "sesenta" to 60, "setenta" to 70, "ochenta" to 80, "noventa" to 90,
        )

        var idx = start
        var total = 0
        var matched = false

        if (idx < tokens.size && (tokens[idx] == "cien" || tokens[idx] == "ciento")) {
            total += 100
            idx++
            matched = true
            if (tokens[idx - 1] == "cien") {
                return total to (idx - start)
            }
        }

        if (idx < tokens.size && tens.containsKey(tokens[idx])) {
            total += tens.getValue(tokens[idx])
            idx++
            matched = true
            if (idx + 1 < tokens.size && tokens[idx] == "y" && units.containsKey(tokens[idx + 1])) {
                total += units.getValue(tokens[idx + 1])
                idx += 2
            }
            return total to (idx - start)
        }

        if (idx < tokens.size && teensAndTwenties.containsKey(tokens[idx])) {
            total += teensAndTwenties.getValue(tokens[idx])
            idx++
            return total to (idx - start)
        }

        if (idx < tokens.size && units.containsKey(tokens[idx])) {
            total += units.getValue(tokens[idx])
            idx++
            return total to (idx - start)
        }

        return if (matched) total to (idx - start) else null to 0
    }
}
