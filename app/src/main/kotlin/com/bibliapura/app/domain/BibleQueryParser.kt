package com.bibliapura.app.domain

import com.bibliapura.app.model.Book
import com.bibliapura.app.model.ParsedBibleIntent
import com.bibliapura.app.model.VoiceAction
import java.text.Normalizer

/**
 * Parses both fast typed queries ("Jn 3:16", "Sal 23", "amor paz")
 * and natural spoken Spanish from the "En Vivo" voice mode
 * ("búscame primera de corintios trece del cuatro al ocho",
 *  "qué dice el salmo veintitrés", "siguiente capítulo", etc.).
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
        "nos", "le", "les", "lo", "versiculo", "versiculos", "texto", "textos",
        "biblia", "dice", "habla", "acerca", "buscame", "busca", "buscar",
        "quiero", "puedes", "puedes", "favor", "porfavor", "hola", "oye",
    )

    private val ORDINAL_BOOK_PREFIXES = listOf(
        Regex("\\b(primera|primero|1ra|1ro|1a|1o|uno)\\s+(carta\\s+)?(de\\s+|a\\s+los\\s+|de\\s+los\\s+)?") to "1 ",
        Regex("\\b(segunda|segundo|2da|2do|2a|2o|dos)\\s+(carta\\s+)?(de\\s+|a\\s+los\\s+|de\\s+los\\s+)?") to "2 ",
        Regex("\\b(tercera|tercero|3ra|3ro|3a|3o|tres)\\s+(carta\\s+)?(de\\s+|a\\s+los\\s+|de\\s+los\\s+)?") to "3 ",
    )

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val noDiacritics = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noDiacritics
            .replace(Regex("[^a-z0-9:\\-\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun parse(rawInput: String, books: List<Book>): ParsedBibleIntent? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val normalized = normalize(trimmed)
        if (normalized.isEmpty()) return null

        // 1. Check voice navigation commands first
        detectVoiceCommand(normalized)?.let { return ParsedBibleIntent.VoiceCommand(it) }

        // 2. Try parsing a Bible book/chapter/verse reference anywhere inside the utterance
        parsePassageReference(normalized, books)?.let { return it }

        // 3. Fallback to ultra-fast FTS4 keyword search (stripping conversational filler)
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

    private fun parsePassageReference(norm: String, books: List<Book>): ParsedBibleIntent.PassageRef? {
        // Normalize spoken ordinals before book names and spoken numbers after book names
        var candidate = stripFillerPrefixes(norm)
        for ((regex, repl) in ORDINAL_BOOK_PREFIXES) {
            candidate = regex.replace(candidate, repl)
        }
        candidate = candidate
            .replace(Regex("\\bcapitulos?\\b"), " ")
            .replace(Regex("\\bversiculos?\\b"), " ")
            .replace(Regex("\\bversos?\\b"), " ")
            .replace(Regex("\\bdel\\b"), " ")
            .replace(Regex("\\bhasta\\s+el\\b"), "-")
            .replace(Regex("\\bal\\b"), "-")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Build alias lookup sorted longest-first so "1 juan" matches before "juan"
        val aliasEntries = mutableListOf<Pair<String, Book>>()
        for (book in books) {
            aliasEntries.add(book.nameNorm to book)
            for (alias in book.aliases) {
                val aNorm = normalize(alias)
                if (aNorm.isNotEmpty()) aliasEntries.add(aNorm to book)
            }
        }
        aliasEntries.sortByDescending { it.first.length }

        // Search for any alias matching at word boundaries (even mid-sentence in live speech!)
        for ((alias, book) in aliasEntries) {
            // Avoid matching tiny 2-letter abbreviations like "es", "ex", "is", "os" inside conversational phrases
            // unless followed immediately by a number!
            val pattern = Regex("(^|\\s)${Regex.escape(alias)}(\\s|$)")
            val match = pattern.find(candidate) ?: continue
            val afterBook = candidate.substring(match.range.last + 1).trim()

            // Convert remaining Spanish number words (e.g., "veintitres", "tres dieciseis", "uno al cinco")
            val numericTail = convertSpanishWordsToNumbers(afterBook)

            if (numericTail.isEmpty()) {
                // Only treat bare book name (with no numbers) as a direct jump if it's the full/primary query
                // and alias has at least 3 chars (e.g. "salmos", "apocalipsis", "genesis")
                if (alias.length >= 3 && (candidate == alias || candidate.removePrefix("el ").removePrefix("la ") == alias)) {
                    return ParsedBibleIntent.PassageRef(
                        bookId = book.id,
                        bookName = book.name,
                        chapter = 1,
                    )
                }
                continue
            }

            // Parse chapter[:verse[-endVerse]] or chapter verse[-endVerse]
            val refMatch = Regex("^(\\d{1,3})(?:\\s*[:\\s]\\s*(\\d{1,3})(?:\\s*-\\s*(\\d{1,3}))?)?")
                .find(numericTail)
            if (refMatch != null) {
                val chapter = refMatch.groupValues[1].toIntOrNull() ?: continue
                if (chapter !in 1..book.chapterCount) {
                    // For single-chapter books (Judas, Filemón, Abdías, 2 Juan, 3 Juan), allow "Judas 24" -> 1:24
                    if (book.chapterCount == 1 && chapter in 1..60) {
                        val endV = refMatch.groupValues[2].toIntOrNull()
                        return ParsedBibleIntent.PassageRef(
                            bookId = book.id,
                            bookName = book.name,
                            chapter = 1,
                            startVerse = chapter,
                            endVerse = endV,
                        )
                    }
                    continue
                }
                val startVerse = refMatch.groupValues[2].toIntOrNull()
                val endVerse = refMatch.groupValues[3].toIntOrNull()
                return ParsedBibleIntent.PassageRef(
                    bookId = book.id,
                    bookName = book.name,
                    chapter = chapter,
                    startVerse = startVerse,
                    endVerse = endVerse?.takeIf { startVerse != null && it >= startVerse },
                )
            }
        }
        return null
    }

    /**
     * Converts Spanish spoken numbers (1..176, covering Psalm 119:176 and Psalm 150)
     * into digits while preserving range hyphens and colons.
     * Example: "tres dieciseis" -> "3 16", "ciento diecinueve ciento cinco" -> "119 105",
     * "trece cuatro - ocho" -> "13 4 - 8".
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

            // Try parsing a compound Spanish number starting at i (e.g., "ciento veintitres", "treinta y uno")
            val (num, consumed) = consumeSpanishNumber(tokens, i)
            if (num != null && consumed > 0) {
                out.add(num.toString())
                i += consumed
            } else if (t == "con" || t == "y") {
                // Skip connector words between chapter and verse like "tres con dieciseis"
                i++
            } else {
                // Stop scanning once non-number trailing speech begins after we already got numbers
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

        // Hundreds: "cien" (100) or "ciento ..." (100 + rest)
        if (idx < tokens.size && (tokens[idx] == "cien" || tokens[idx] == "ciento")) {
            total += 100
            idx++
            matched = true
            if (tokens[idx - 1] == "cien") {
                return total to (idx - start)
            }
        }

        // Tens ("treinta y uno")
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

        // Teens / Twenties (10..29)
        if (idx < tokens.size && teensAndTwenties.containsKey(tokens[idx])) {
            total += teensAndTwenties.getValue(tokens[idx])
            idx++
            return total to (idx - start)
        }

        // Units (1..9)
        if (idx < tokens.size && units.containsKey(tokens[idx])) {
            total += units.getValue(tokens[idx])
            idx++
            return total to (idx - start)
        }

        return if (matched) total to (idx - start) else null to 0
    }
}
