package com.foodscan.ai.domain.analysis

import java.text.Normalizer
import java.util.Locale

/** Text normalisation and multilingual term matching shared by all analyzers. */
object TextTools {

    private val marks = Regex("\\p{Mn}+")
    private val spaces = Regex("\\s+")
    private val arabicRange = '؀'..'ۿ'

    /**
     * Lower-cases, strips Latin accents and Arabic diacritics, unifies Arabic letter variants
     * (أ إ آ → ا, ة → ه, ى → ي) and collapses whitespace, so "Blé", "ble" and "BLÉ" all match.
     */
    fun normalize(input: String): String {
        var t = input.lowercase(Locale.ROOT)
            .replace("œ", "oe").replace("æ", "ae").replace("ß", "ss")
            .replace('’', '\'').replace('‘', '\'').replace('ʼ', '\'')
            .replace('_', ' ')
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replace(marks, "")
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي').replace("ـ", "")
        return t.replace(spaces, " ").trim()
    }

    fun isArabic(term: String): Boolean = term.any { it in arabicRange }

    /** Regex for a term with letter boundaries (Latin) or plain containment (Arabic, which glues prefixes like ال / و). */
    fun termRegex(term: String): Regex =
        if (isArabic(term)) Regex(Regex.escape(term))
        else Regex(
            (if (term.first().isLetter()) "(?<!\\p{L})" else "") + Regex.escape(term) +
                (if (term.last().isLetter()) "(?!\\p{L})" else ""),
        )

    class TermSet(terms: Collection<String>) {
        private val compiled: List<Pair<String, Regex>> =
            terms.map { normalize(it) }.distinct().sortedByDescending { it.length }.map { it to termRegex(it) }

        /** All terms found, longest first (so "wheat flour" is reported rather than just "wheat"). */
        fun findIn(normalizedText: String): List<String> =
            compiled.filter { it.second.containsMatchIn(normalizedText) }.map { it.first }

        fun matches(normalizedText: String): Boolean = compiled.any { it.second.containsMatchIn(normalizedText) }

        /** Every match position, for context-window checks. */
        fun occurrences(normalizedText: String): List<Pair<String, IntRange>> =
            compiled.flatMap { (term, rx) -> rx.findAll(normalizedText).map { term to it.range }.toList() }
    }

    // ---------------------------------------------------------- precautionary statements

    private val precautionTriggers = TermSet(
        listOf(
            "may contain", "may also contain", "can contain", "might contain", "contains traces",
            "traces of", "trace of", "may be present", "produced in a factory", "made in a factory",
            "manufactured in a factory", "produced in a facility", "made in a facility",
            "manufactured in a facility", "processed in a facility", "made on equipment",
            "made on shared equipment", "made on a line", "same production line",
            "peut contenir", "peut aussi contenir", "traces de", "traces d'", "traces eventuelles",
            "traces possibles", "presence eventuelle", "fabrique dans un atelier", "dans un atelier qui",
            "dans une usine qui", "dans un site qui", "puede contener", "trazas de", "puede tener trazas",
            "elaborado en una planta", "fabricado en una planta", "en una planta que", "en instalaciones que",
            "قد يحتوي", "قد تحتوي", "اثار من", "يحتوي على اثار", "مصنع يستخدم", "مصنع يتعامل", "مصنع ينتج",
        ),
    )

    /**
     * Splits normalised text into the composition part and precautionary ("may contain...") segments.
     * A segment runs from the trigger to the next full stop / semicolon / line break (max 220 chars).
     */
    fun splitPrecautions(normalizedText: String): Pair<String, List<String>> {
        val segments = precautionRanges(normalizedText)
        if (segments.isEmpty()) return normalizedText to emptyList()
        val main = StringBuilder(normalizedText)
        for (s in segments.asReversed()) main.replace(s.first, s.last + 1, " ")
        return main.toString() to segments.map { normalizedText.substring(it) }
    }

    /** Character-by-character normalisation that keeps string length, so ranges map back to the original. */
    fun normalizeSameLength(input: String): String = buildString(input.length) {
        for (c in input) {
            val n = normalize(c.toString())
            append(if (n.length == 1) n[0] else if (n.isEmpty()) ' ' else c.lowercaseChar())
        }
    }

    /** Original (un-normalised) text with "may contain…" statements removed, for display lists. */
    fun stripPrecautionsRaw(raw: String): String {
        val ranges = precautionRanges(normalizeSameLength(raw))
        if (ranges.isEmpty()) return raw
        val sb = StringBuilder(raw)
        for (s in ranges.asReversed()) sb.replace(s.first, s.last + 1, " ")
        return sb.toString()
    }

    private fun precautionRanges(normalizedText: String): List<IntRange> {
        val ranges = precautionTriggers.occurrences(normalizedText).map { it.second }.sortedBy { it.first }
        if (ranges.isEmpty()) return emptyList()
        val segments = mutableListOf<IntRange>()
        for (r in ranges) {
            if (segments.isNotEmpty() && r.first <= segments.last().last) continue
            var end = r.first
            val limit = minOf(normalizedText.length, r.first + 220)
            while (end < limit) {
                val c = normalizedText[end]
                if (c == ';' || c == '\n' || c == '؛') break
                if (c == '.' && !(end + 1 < normalizedText.length && normalizedText[end + 1].isDigit())) break
                end++
            }
            segments += r.first until end
        }
        return segments
    }

    /**
     * Text belonging to the same ingredient as [range]: back to the previous delimiter and forward to
     * the next one, following a parenthesis that opens right after the term ("starch (corn)").
     */
    fun ingredientContext(text: String, range: IntRange): String {
        var start = range.first
        while (start > 0 && text[start - 1] !in ",;:(،") start--
        var end = range.last + 1
        var depth = 0
        while (end < text.length) {
            val c = text[end]
            if (c == '(' || c == '[') depth++
            if (c == ')' || c == ']') { if (depth == 0) break; depth-- }
            if (depth == 0 && (c == ',' || c == ';' || c == '.' || c == '،')) break
            end++
        }
        return text.substring(start, end)
    }

    /** Splits an ingredient list into top-level ingredients, respecting parentheses. */
    fun splitIngredients(raw: String): List<String> {
        val cleaned = raw.replace(Regex("^\\s*(ingredients?|ingredientes|ingrédients|المكونات|مكونات)\\s*[:：]", RegexOption.IGNORE_CASE), "")
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var depth = 0
        for ((i, c) in cleaned.withIndex()) {
            val sentenceEnd = c == '.' && i + 1 < cleaned.length && cleaned[i + 1].isWhitespace()
            when {
                c == '(' || c == '[' -> { depth++; cur.append(c) }
                c == ')' || c == ']' -> { depth = maxOf(0, depth - 1); cur.append(c) }
                depth == 0 && (c == ',' || c == ';' || c == '،' || c == '\n' || sentenceEnd) -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
        }
        out += cur.toString()
        return out.map { it.trim().trimEnd('.', '*').trim() }.filter { it.length > 1 }
    }
}
