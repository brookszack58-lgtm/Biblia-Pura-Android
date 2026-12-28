package com.bibliapura.app.domain

import com.bibliapura.app.model.OriginalWordToken
import java.text.Normalizer

/**
 * Pure-Kotlin Biblical Hebrew (WLC) and Koine Greek (StatResGNT) tokenizer,
 * phonetic transliterator, and morphological lookup stemmer for offline Strong's study.
 */
object OriginalLanguageHelper {

    fun normalizeHebrew(input: String): String =
        buildString {
            for (c in input) {
                if (c in '\u05D0'..'\u05EA') append(c)
            }
        }

    fun normalizeGreek(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return buildString {
            for (c in decomposed) {
                if (c == 'ς') {
                    append('σ')
                } else if (c in '\u03B1'..'\u03C9') {
                    append(c)
                }
            }
        }
    }

    fun tokenizeVerse(originalText: String, isHebrew: Boolean): List<OriginalWordToken> {
        if (originalText.isBlank()) return emptyList()
        val rawTokens = if (isHebrew) {
            originalText
                .replace('\u05BE', ' ') // Hebrew maqaf
                .replace('\u05C3', ' ') // sof pasuq
                .split(Regex("\\s+"))
        } else {
            originalText
                .replace(Regex("[,.;:·?!«»\"'()\\[\\]—–ʼ’]"), " ")
                .split(Regex("\\s+"))
        }

        return rawTokens.mapNotNull { raw ->
            val clean = raw.trim()
            if (clean.isEmpty()) return@mapNotNull null
            val norm = if (isHebrew) normalizeHebrew(clean) else normalizeGreek(clean)
            if (norm.isEmpty()) return@mapNotNull null
            OriginalWordToken(
                surface = clean,
                normalized = norm,
                translit = if (isHebrew) transliterateHebrewWord(clean) else transliterateGreekWord(clean),
            )
        }
    }

    fun transliterateVerse(originalText: String, isHebrew: Boolean): String =
        tokenizeVerse(originalText, isHebrew).joinToString(" ") { it.translit }

    /**
     * Generates candidate normalized lookup keys in priority order so inflected Hebrew/Greek words
     * match their lexical root in Strong's dictionary.
     */
    fun candidateLookupKeys(surface: String, isHebrew: Boolean): List<String> {
        val norm = if (isHebrew) normalizeHebrew(surface) else normalizeGreek(surface)
        if (norm.isEmpty()) return emptyList()
        val keys = LinkedHashSet<String>()
        keys.add(norm)

        if (isHebrew) {
            // Strip common Hebrew proclitic prefixes: ו (y), ה (el), ב (en), ל (para), כ (como), מ (desde), ש (que)
            val prefixes = setOf('ו', 'ה', 'ב', 'ל', 'כ', 'מ', 'ש')
            var cur = norm
            repeat(2) {
                if (cur.length > 2 && cur.first() in prefixes) {
                    cur = cur.drop(1)
                    keys.add(cur)
                }
            }
            // Strip common plural/pronominal suffixes if stem remains >= 3 consonants
            val suffixes = listOf("ים", "ות", "כם", "הם", "נו", "יו", "יך", "יה", "י", "ו", "ה", "ך")
            for (base in keys.toList()) {
                for (suf in suffixes) {
                    if (base.endsWith(suf) && base.length - suf.length >= 3) {
                        keys.add(base.removeSuffix(suf))
                    }
                }
            }
        } else {
            // Common Koine Greek noun/verb inflections back to nominative/lexical endings
            val replacements = listOf(
                "ου" to "οσ",
                "ων" to "οσ",
                "οι" to "οσ",
                "ον" to "οσ",
                "οισ" to "οσ",
                "ουσ" to "οσ",
                "ω" to "οσ",
                "ησ" to "η",
                "ην" to "η",
                "ασ" to "α",
                "αν" to "α",
                "ατοσ" to "α",
                "ατι" to "α",
                "εσιν" to "ισ",
                "εωσ" to "ισ",
                "εν" to "ω",
                "ει" to "ω",
                "ειν" to "ω",
                "οντεσ" to "ω",
                "ων" to "ω",
            )
            for ((ending, repl) in replacements) {
                if (norm.endsWith(ending) && norm.length - ending.length >= 2) {
                    keys.add(norm.removeSuffix(ending) + repl)
                }
            }
            // Also include prefix stem (first 4-6 chars) for fallback LIKE matching
            if (norm.length >= 5) {
                keys.add(norm.take(norm.length - 2))
            }
        }
        return keys.toList()
    }

    fun transliterateHebrewWord(word: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < word.length) {
            val c = word[i]
            val next = word.getOrNull(i + 1)
            val next2 = word.getOrNull(i + 2)
            // Check Shin/Sin dot right after ש
            if (c == 'ש') {
                val isSin = next == '\u05C2' || next2 == '\u05C2'
                sb.append(if (isSin) "s" else "sh")
                i++
                continue
            }
            val mapped = when (c) {
                'א' -> ""
                'ב' -> if (next == '\u05BC') "b" else "v"
                'ג' -> "g"
                'ד' -> "d"
                'ה' -> "h"
                'ו' -> if (next == '\u05B9') "o" else if (next == '\u05BC') "u" else "v"
                'ז' -> "z"
                'ח' -> "j"
                'ט' -> "t"
                'י' -> "y"
                'כ', 'ך' -> if (next == '\u05BC') "k" else "j"
                'ל' -> "l"
                'מ', 'ם' -> "m"
                'נ', 'ן' -> "n"
                'ס' -> "s"
                'ע' -> ""
                'פ', 'ף' -> if (next == '\u05BC') "p" else "f"
                'צ', 'ץ' -> "ts"
                'ק' -> "q"
                'ר' -> "r"
                'ת' -> "t"
                // Hebrew Nikud vowels
                '\u05B0' -> "e" // sheva
                '\u05B1' -> "e" // hataf segol
                '\u05B2' -> "a" // hataf patah
                '\u05B3' -> "o" // hataf qamats
                '\u05B4' -> "i" // hiriq
                '\u05B5' -> "e" // tsere
                '\u05B6' -> "e" // segol
                '\u05B7' -> "a" // patah
                '\u05B8' -> "a" // qamats
                '\u05B9', '\u05BA' -> "o" // holam
                '\u05BB' -> "u" // qubuts
                else -> ""
            }
            // Avoid double vowel when vav already emitted o/u
            if (mapped.isNotEmpty()) {
                if ((c == '\u05B9' && sb.endsWith("o")) || (c == '\u05BC')) {
                    // skip duplicate
                } else {
                    sb.append(mapped)
                }
            }
            i++
        }
        val res = sb.toString()
            .replace("iy", "i")
            .replace("ey", "e")
            .replace("uu", "u")
            .replace("oo", "o")
        return res.ifEmpty { word }
    }

    fun transliterateGreekWord(word: String): String {
        val decomposed = Normalizer.normalize(word.lowercase(), Normalizer.Form.NFD)
        val hasRoughBreathing = decomposed.contains('\u0314')
        val clean = buildString {
            for (c in decomposed) {
                if (c in '\u03B1'..'\u03C9' || c == 'ς') append(c)
            }
        }
        if (clean.isEmpty()) return word

        val sb = StringBuilder()
        if (hasRoughBreathing) sb.append('h')

        var i = 0
        while (i < clean.length) {
            val c = clean[i]
            val next = clean.getOrNull(i + 1)
            val pair = if (next != null) "$c$next" else ""
            when (pair) {
                "ου" -> { sb.append("u"); i += 2; continue }
                "αι" -> { sb.append("ai"); i += 2; continue }
                "ει" -> { sb.append("ei"); i += 2; continue }
                "οι" -> { sb.append("oi"); i += 2; continue }
                "αυ" -> { sb.append("au"); i += 2; continue }
                "ευ", "ηυ" -> { sb.append("eu"); i += 2; continue }
                "γγ" -> { sb.append("ng"); i += 2; continue }
                "γκ" -> { sb.append("nk"); i += 2; continue }
                "γχ" -> { sb.append("nj"); i += 2; continue }
            }
            val mapped = when (c) {
                'α' -> "a"
                'β' -> "b"
                'γ' -> "g"
                'δ' -> "d"
                'ε' -> "e"
                'ζ' -> "z"
                'η' -> "e"
                'θ' -> "th"
                'ι' -> "i"
                'κ' -> "k"
                'λ' -> "l"
                'μ' -> "m"
                'ν' -> "n"
                'ξ' -> "x"
                'ο' -> "o"
                'π' -> "p"
                'ρ' -> "r"
                'σ', 'ς' -> "s"
                'τ' -> "t"
                'υ' -> "y"
                'φ' -> "f"
                'χ' -> "j"
                'ψ' -> "ps"
                'ω' -> "o"
                else -> ""
            }
            sb.append(mapped)
            i++
        }
        return sb.toString().ifEmpty { word }
    }
}
