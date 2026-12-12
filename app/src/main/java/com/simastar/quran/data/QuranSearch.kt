package com.simastar.quran.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.Normalizer

/** Text folded for matching, with the position in the original text of every folded character. */
class Folded(val text: String, private val origin: IntArray, private val originalLength: Int) {
    /** Maps a match [start, end) in the folded text back to the original text. */
    fun originalRange(start: Int, end: Int): IntRange {
        val from = origin[start]
        val to = if (end < origin.size) origin[end] else originalLength
        return from until to
    }
}

/** Folds text one character at a time, keeping where each output character came from. Runs of spaces become one. */
internal inline fun fold(raw: String, map: (Char) -> String): Folded {
    val out = StringBuilder(raw.length)
    var origin = IntArray(raw.length + 8)
    for (i in raw.indices) {
        val c = raw[i]
        val piece = if (c.isWhitespace()) " " else map(c)
        for (p in piece) {
            if (p == ' ' && (out.isEmpty() || out[out.length - 1] == ' ')) continue
            if (out.length == origin.size) origin = origin.copyOf(origin.size * 2)
            origin[out.length] = i
            out.append(p)
        }
    }
    while (out.isNotEmpty() && out[out.length - 1] == ' ') out.setLength(out.length - 1)
    return Folded(out.toString(), origin.copyOf(out.length), raw.length)
}

object TextFolding {
    /**
     * Arabic folded for matching: no harakat, Quranic marks or tatweel; ya, ta marbuta and hamza
     * carriers unified; the Uthmani small waw and ya count as full letters; and every alef is left out,
     * because the Uthmani text often marks a long a with a small sign where everyday spelling writes alef.
     * So "العالمين" finds "ٱلْعَـٰلَمِينَ" and "الرحمن" finds "ٱلرَّحْمَـٰنِ".
     */
    fun arabic(raw: String): Folded = fold(raw) { c ->
        when (c) {
            '\u06E5' -> "\u0648"
            '\u06E6', '\u06E7' -> "\u064A"
            in '\u0610'..'\u061A', in '\u064B'..'\u065F', '\u0670', in '\u06D6'..'\u06ED', '\u0640',
            in '\u08D3'..'\u08FF', '\u200C', '\u200D', '\u200F' -> ""
            '\u0627', '\u0671', '\u0622', '\u0623', '\u0625', '\u0672', '\u0673' -> ""
            '\u0649', '\u0626', '\u06CC' -> "\u064A"
            '\u0629' -> "\u0647"
            '\u0624' -> "\u0648"
            else -> c.toString()
        }
    }

    /** Latin text (Hausa, transliterations) in lower case without accents; ɓ ɗ ƙ ƴ match b d k y. */
    fun latin(raw: String): Folded = fold(raw) { c ->
        when (c) {
            'ɓ', 'Ɓ' -> "b"
            'ɗ', 'Ɗ' -> "d"
            'ƙ', 'Ƙ' -> "k"
            'ƴ', 'Ƴ' -> "y"
            '\'', '’', '‘', 'ʼ', '`', '-' -> ""
            else -> {
                val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
                base.lowercase()
            }
        }
    }

    fun hasArabic(text: String): Boolean = text.any { it in '؀'..'ۿ' || it in 'ݐ'..'ݿ' || it in 'ࢠ'..'ࣿ' }
}

enum class MatchIn { REFERENCE, ARABIC, TRANSLATION }

/** One ayah that matched, with the matched part of [text] (the Arabic or the translation). */
data class SearchHit(val ayah: Ayah, val matchIn: MatchIn, val text: String, val match: IntRange?)

data class SearchResults(
    val query: String,
    val surahs: List<Surah>,
    val hits: List<SearchHit>,
    /** All matching ayahs; [hits] holds at most the search limit. */
    val totalAyahs: Int,
) {
    val isEmpty: Boolean get() = surahs.isEmpty() && hits.isEmpty()
}

/**
 * Searches the Arabic text (ignoring diacritics), a translation and surah names, all on the device.
 * The index is built from the database the first time it is needed.
 */
class QuranSearch(
    private val repository: QuranRepository,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
) {
    private class Indexed(val ayah: Ayah, val arabic: Folded)
    private class Translated(val raw: String, val folded: Folded)

    private val lock = Mutex()
    private var arabic: List<Indexed>? = null
    private val translations = mutableMapOf<String, Map<Int, Translated>>()

    suspend fun search(query: String, translationSourceId: String?, limit: Int = 200): SearchResults {
        val q = query.trim()
        if (q.isEmpty()) return SearchResults(q, emptyList(), emptyList(), 0)
        val surahs = repository.surahs()
        val index = arabicIndex()

        REFERENCE.matchEntire(q)?.let { m ->
            val sura = m.groupValues[1].toInt()
            val aya = m.groupValues[2].toInt()
            val surah = surahs.getOrNull(sura - 1)
            val ayah = repository.ayah(sura, aya)
            return SearchResults(q, listOfNotNull(surah), listOfNotNull(ayah?.let { SearchHit(it, MatchIn.REFERENCE, it.textArabic, null) }), if (ayah != null) 1 else 0)
        }

        return withContext(compute) {
            val matchedSurahs = matchSurahs(q, surahs)
            val hits = mutableListOf<SearchHit>()
            var total = 0
            if (TextFolding.hasArabic(q)) {
                val fq = TextFolding.arabic(q).text
                if (fq.isNotEmpty()) for (item in index) {
                    val at = item.arabic.text.indexOf(fq)
                    if (at < 0) continue
                    total++
                    if (hits.size < limit) {
                        hits += SearchHit(item.ayah, MatchIn.ARABIC, item.ayah.textArabic, item.arabic.originalRange(at, at + fq.length))
                    }
                }
            } else if (translationSourceId != null) {
                val fq = TextFolding.latin(q).text
                val texts = translationIndex(translationSourceId)
                if (fq.length >= 2) for (item in index) {
                    val t = texts[item.ayah.id] ?: continue
                    val at = t.folded.text.indexOf(fq)
                    if (at < 0) continue
                    total++
                    if (hits.size < limit) hits += SearchHit(item.ayah, MatchIn.TRANSLATION, t.raw, t.folded.originalRange(at, at + fq.length))
                }
            }
            SearchResults(q, matchedSurahs, hits, total)
        }
    }

    private fun matchSurahs(q: String, surahs: List<Surah>): List<Surah> {
        q.toIntOrNull()?.let { n -> return listOfNotNull(surahs.getOrNull(n - 1)) }
        if (TextFolding.hasArabic(q)) {
            val fq = TextFolding.arabic(q).text.removePrefix("ل")
            if (fq.isEmpty()) return emptyList()
            return surahs.filter { TextFolding.arabic(it.nameArabic).text.contains(fq) }
        }
        val fq = compact(q)
        if (fq.length < 2) return emptyList()
        return surahs.filter { compact(it.nameTransliterated).contains(fq) || compact(it.nameEnglish).contains(fq) }
    }

    /** Lower case letters only, so "al baqara", "Al-Baqara" and "albaqara" compare equal. */
    private fun compact(s: String): String = TextFolding.latin(s).text.filter { it.isLetterOrDigit() }

    private suspend fun arabicIndex(): List<Indexed> = lock.withLock {
        arabic ?: withContext(compute) {
            repository.allAyahs().map { Indexed(it, TextFolding.arabic(it.textArabic)) }
        }.also { arabic = it }
    }

    private suspend fun translationIndex(sourceId: String): Map<Int, Translated> = lock.withLock {
        translations[sourceId] ?: withContext(compute) {
            repository.allSourceTexts(sourceId).associate { it.ayahFrom to Translated(it.text, TextFolding.latin(it.text)) }
        }.also { translations[sourceId] = it }
    }

    companion object {
        private val REFERENCE = Regex("""(\d{1,3})\s*[:.\s]\s*(\d{1,3})""")
    }
}
