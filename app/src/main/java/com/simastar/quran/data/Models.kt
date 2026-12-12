package com.simastar.quran.data

/** Total pages in the 604-page Madani Mushaf layout used by the bundled data. */
const val PAGE_COUNT = 604
const val SURAH_COUNT = 114
const val JUZ_COUNT = 30
const val AYAH_COUNT = 6236

enum class RevelationType { MECCAN, MEDINAN;
    companion object {
        fun parse(value: String): RevelationType =
            if (value.equals("Medinan", ignoreCase = true)) MEDINAN else MECCAN
    }
}

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameTransliterated: String,
    val nameEnglish: String,
    val ayahCount: Int,
    val revelationType: RevelationType,
    val revelationOrder: Int,
    val startPage: Int,
    val endPage: Int,
) {
    /** Surah 9 (At-Tawba) has no basmala; surah 1 counts it as its first ayah. */
    val showsBasmalaHeader: Boolean get() = number != 1 && number != 9
}

data class Ayah(
    val id: Int,
    val sura: Int,
    val aya: Int,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int,
    val sajda: Boolean,
    /** Tanzil Uthmani text exactly as published (basmala included at the start of ayah 1). */
    val textArabic: String,
    /** Text to show under a separate basmala header: the basmala is removed from ayah 1. */
    val textArabicDisplay: String,
)

enum class SourceKind(val dbValue: String) { TRANSLATION("translation"), TAFSIR("tafsir");
    companion object { fun parse(v: String) = entries.first { it.dbValue == v } }
}

/** A switchable text layer (a translation or a tafsir) by one scholar in one language. */
data class TextSource(
    val id: String,
    val kind: SourceKind,
    val languageCode: String,
    val languageName: String,
    val name: String,
    val author: String,
    val rtl: Boolean,
    val licence: String,
    val sourceUrl: String,
    val sourceVersion: String,
    val isDefault: Boolean,
)

/** A passage of a source. Translations cover one ayah; a tafsir passage may cover a run of ayahs (by [Ayah.id]). */
data class SourceText(val sourceId: String, val ayahFrom: Int, val ayahTo: Int, val text: String) {
    fun covers(ayahId: Int) = ayahId in ayahFrom..ayahTo
}

data class PageInfo(
    val page: Int,
    val startSura: Int,
    val startAya: Int,
    val endSura: Int,
    val endAya: Int,
    val juz: Int,
)

data class Juz(val number: Int, val sura: Int, val aya: Int, val page: Int)

/** One block on a Mushaf page, in reading order. */
sealed interface PageSegment {
    data class SurahHeader(val surah: Surah) : PageSegment
    data object Basmala : PageSegment
    data class Ayat(val ayahs: List<Ayah>) : PageSegment
}

data class MushafPage(val info: PageInfo, val segments: List<PageSegment>) {
    val ayahs: List<Ayah> get() = segments.filterIsInstance<PageSegment.Ayat>().flatMap { it.ayahs }
}

/** Where the reader is: used for "continue reading". */
data class ReadingPosition(val page: Int, val sura: Int, val aya: Int)
