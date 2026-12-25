package com.jan.quicktra.presentation.main.words

import com.jan.quicktra.domain.model.TranslatedWord

// How good a match is. Closeness, the share of the text that was typed, decides between equals.
private const val EXACT = 1f
private const val WHOLE_WORD = 0.9f
private const val START = 0.8f
private const val START_OF_WORD = 0.7f
private const val INSIDE = 0.6f
private const val MISSPELLED = 0.5f
private const val MISSPELLED_START = 0.45f
private const val PER_TYPO = 0.1f
private const val CLOSENESS = 0.05f

/**
 * Finds [words] by how they are written, read or translated. Case, accents and the kind of kana make
 * no difference, and longer queries may be misspelled.
 */
internal class WordSearch(private val words: List<TranslatedWord>) {

    private val entries = words.map { word ->
        val texts = listOf(word.word, word.reading, word.meaning).map { it.simplified() }
        Entry(word, texts.filter { it.isNotEmpty() }.distinct().map(::SearchText))
    }

    /** The words that match [query], best first, and equally good ones in their order. All if it is blank. */
    fun find(query: String): List<TranslatedWord> {
        val text = SearchText(query.simplified())
        if (text.whole.isEmpty()) return words
        return ranked { it.score(text) }
            // Nothing is all of it, such as for a phrase. Then its single words are the best there is.
            .ifEmpty { ranked { entry -> text.words.maxOf { entry.score(it) } } }
    }

    private fun ranked(score: (Entry) -> Float): List<TranslatedWord> {
        val matches = entries.map { it.word to score(it) }.filter { (_, score) -> score > 0f }
        val best = matches.maxOfOrNull { (_, score) -> score } ?: return emptyList()
        // What is a word as it stands is not a misspelling of another one.
        val least = if (best >= WHOLE_WORD) INSIDE else 0f
        return matches
            .filter { (_, score) -> score >= least }
            .sortedByDescending { (_, score) -> score }
            .map { (word, _) -> word }
    }
}

private class Entry(val word: TranslatedWord, private val texts: List<SearchText>) {

    /** 0 if it doesn't match. The words of the query can be in any order, but all have to be there. */
    fun score(query: SearchText): Float {
        val whole = score(query.whole)
        if (query.words.size == 1) return whole
        val each = query.words.map { score(it) }
        return if (each.any { it == 0f }) whole else maxOf(whole, each.average().toFloat())
    }

    fun score(query: String): Float = texts.maxOfOrNull { it.score(query) } ?: 0f
}

/** A [simplified] text, taken apart once for all queries. */
private class SearchText(val whole: String) {
    val words = whole.split(' ')
    private val joined = whole.replace(" ", "")

    fun score(query: String): Float = maxOf(
        when {
            whole == query -> EXACT + CLOSENESS
            whole.startsWith(query) -> START + closeness(query, whole)
            query in whole -> INSIDE + closeness(query, whole)
            else -> 0f
        },
        words.maxOf { word ->
            when {
                word == query -> WHOLE_WORD + closeness(query, whole)
                word.startsWith(query) -> START_OF_WORD + closeness(query, word)
                else -> misspelled(query, word)
            }
        },
        // A space too many or too few.
        misspelled(query.replace(" ", ""), joined),
    )

    private fun misspelled(query: String, text: String): Float {
        val limit = when {
            query.length < 3 -> return 0f
            query.length < 7 -> 1
            else -> 2
        }
        val typos = typos(query, text, limit)
        if (typos != null) return MISSPELLED - PER_TYPO * typos + closeness(query, text)
        // Too much starts almost like three characters.
        if (query.length == 3) return 0f
        val typosInStart = typos(query, text, limit, onlyStart = true) ?: return 0f
        return MISSPELLED_START - PER_TYPO * typosInStart + closeness(query, text)
    }

    private fun closeness(query: String, text: String) =
        CLOSENESS * (query.length.toFloat() / text.length).coerceAtMost(1f)
}

/**
 * How many characters are wrong, missing, too many or swapped with the next one in [query] for it to
 * be [text], or with [onlyStart] the start of it. Null if there are more than [limit].
 */
internal fun typos(query: String, text: String, limit: Int, onlyStart: Boolean = false): Int? {
    if (query.length - text.length > limit) return null
    if (!onlyStart && text.length - query.length > limit) return null
    // More than that can't be reached by the query.
    val length = minOf(text.length, query.length + limit)

    // Of each start of the text, for the query up to the character before the last, the last and this.
    var beforeLast = IntArray(length + 1)
    var last = IntArray(length + 1) { it }
    for (i in 1..query.length) {
        val current = IntArray(length + 1)
        current[0] = i
        for (j in 1..length) {
            val isSame = query[i - 1] == text[j - 1]
            current[j] = minOf(
                last[j] + 1,
                current[j - 1] + 1,
                last[j - 1] + if (isSame) 0 else 1,
            )
            if (i > 1 && j > 1 && query[i - 1] == text[j - 2] && query[i - 2] == text[j - 1]) {
                current[j] = minOf(current[j], beforeLast[j - 2] + 1)
            }
        }
        beforeLast = last
        last = current
    }
    return (if (onlyStart) last.min() else last[length]).takeIf { it <= limit }
}

/** Only what matters for a search: lower case, no accents, hiragana, and single spaces between words. */
internal fun String.simplified(): String = buildString {
    for (char in this@simplified.lowercase()) {
        when {
            char in "'’" || char.isAccent() -> Unit
            // Full width, as typed with a Japanese keyboard.
            char in '\uFF10'..'\uFF5A' && (char - 0xFEE0).isLetterOrDigit() -> append(char - 0xFEE0)
            // Katakana.
            char in '\u30A1'..'\u30F6' -> append(char - 0x60)
            char.isLetterOrDigit() || char.isPartOfWord() -> append(PLAIN_LETTERS[char] ?: char)
            isNotEmpty() && last() != ' ' -> append(' ')
        }
    }
}.trimEnd()

/** On top of the letter before it: any accent, Hebrew points and Arabic vowels. */
private fun Char.isAccent() = this in '\u0300'..'\u036F' ||
    this in '\u0591'..'\u05BD' ||
    this in '\u064B'..'\u0652'

/** A sign that some scripts, such as Thai and Devanagari, write their vowels with. */
private fun Char.isPartOfWord() =
    category == CharCategory.NON_SPACING_MARK || category == CharCategory.COMBINING_SPACING_MARK

private val PLAIN_LETTERS: Map<Char, String> = listOf(
    "a" to "àáâãäåāăąǎạảấầẩẫậắằẳẵặ",
    "ae" to "æ",
    "c" to "çćĉċč",
    "d" to "ďđð",
    "e" to "èéêëēĕėęěẹẻẽếềểễệ",
    "g" to "ĝğġģ",
    "h" to "ĥħ",
    "i" to "ìíîïĩīĭįıǐỉị",
    "j" to "ĵ",
    "k" to "ķ",
    "l" to "ĺļľł",
    "n" to "ñńņňǹ",
    "o" to "òóôõöøōŏőǒọỏốồổỗộớờởỡợơ",
    "oe" to "œ",
    "r" to "ŕŗř",
    "s" to "śŝşšș",
    "ss" to "ß",
    "t" to "ţťŧț",
    "th" to "þ",
    "u" to "ùúûüũūŭůűųǔǖǘǚǜụủứừửữựư",
    "w" to "ŵ",
    "y" to "ýÿŷỳỵỷỹ",
    "z" to "źżž",
    "α" to "ά",
    "ε" to "έ",
    "η" to "ή",
    "ι" to "ίϊΐ",
    "ο" to "ό",
    "υ" to "ύϋΰ",
    "ω" to "ώ",
    "σ" to "ς",
    "е" to "ё",
).flatMap { (plain, letters) -> letters.map { it to plain } }.toMap()
