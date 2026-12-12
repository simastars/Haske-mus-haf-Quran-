package com.simastar.quran.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read access to the Quran text, Mushaf page data and the switchable translation and tafsir sources. */
class QuranRepository(
    private val sql: SqlReader,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    @Volatile private var surahCache: List<Surah>? = null
    @Volatile private var basmalaCache: String? = null

    suspend fun surahs(): List<Surah> = withContext(io) { loadSurahs() }

    suspend fun surah(number: Int): Surah = withContext(io) {
        require(number in 1..SURAH_COUNT) { "Surah must be 1..$SURAH_COUNT" }
        loadSurahs()[number - 1]
    }

    suspend fun juzList(): List<Juz> = withContext(io) {
        sql.query("SELECT juz, sura, aya, page FROM juz ORDER BY juz", emptyList()) { Juz(it.int(0), it.int(1), it.int(2), it.int(3)) }
    }

    suspend fun pageInfo(page: Int): PageInfo = withContext(io) { loadPageInfo(page) }

    /** A full Mushaf page split into surah headers, basmala lines and ayah runs. */
    suspend fun mushafPage(page: Int): MushafPage = withContext(io) {
        val info = loadPageInfo(page)
        val ayahs = sql.query("$AYAH_SELECT WHERE page = ? ORDER BY id", listOf(page), ::readAyah)
        MushafPage(info, buildSegments(ayahs, loadSurahs()))
    }

    suspend fun ayahsOfSurah(sura: Int): List<Ayah> = withContext(io) {
        require(sura in 1..SURAH_COUNT) { "Surah must be 1..$SURAH_COUNT" }
        sql.query("$AYAH_SELECT WHERE sura = ? ORDER BY aya", listOf(sura), ::readAyah)
    }

    suspend fun ayah(sura: Int, aya: Int): Ayah? = withContext(io) {
        sql.query("$AYAH_SELECT WHERE sura = ? AND aya = ?", listOf(sura, aya), ::readAyah).firstOrNull()
    }

    suspend fun pageOf(sura: Int, aya: Int): Int = withContext(io) {
        sql.query("SELECT page FROM ayah WHERE sura = ? AND aya = ?", listOf(sura, aya)) { it.int(0) }
            .firstOrNull() ?: throw IllegalArgumentException("No ayah $sura:$aya")
    }

    /** The basmala line exactly as it opens Al-Fatiha in the Tanzil text, shown above each surah but 1 and 9. */
    suspend fun basmala(): String = withContext(io) {
        basmalaCache ?: sql.query("SELECT text_ar FROM ayah WHERE sura = 1 AND aya = 1", emptyList()) { it.string(0) }
            .single().also { basmalaCache = it }
    }

    /** Every ayah in Mushaf order, for building the search index. */
    suspend fun allAyahs(): List<Ayah> = withContext(io) {
        sql.query("$AYAH_SELECT ORDER BY id", emptyList(), ::readAyah)
    }

    /** Every passage of one source, for building the search index. */
    suspend fun allSourceTexts(sourceId: String): List<SourceText> = withContext(io) {
        sql.query("SELECT source_id, ayah_from, ayah_to, text FROM source_text WHERE source_id = ? ORDER BY ayah_from", listOf(sourceId)) {
            SourceText(it.string(0), it.int(1), it.int(2), it.string(3))
        }
    }

    /** All installed sources of one kind, default first, then by language and name. */
    suspend fun textSources(kind: SourceKind): List<TextSource> = withContext(io) {
        sql.query("$SOURCE_SELECT WHERE kind = ? ORDER BY is_default DESC, sort_order, language_name, name", listOf(kind.dbValue), ::readSource)
    }

    suspend fun textSource(id: String): TextSource? = withContext(io) {
        sql.query("$SOURCE_SELECT WHERE id = ?", listOf(id), ::readSource).firstOrNull()
    }

    /** Passages of [sourceId] that overlap the given ayahs, in order. Empty when the source has nothing there. */
    suspend fun sourceTexts(sourceId: String, ayahs: List<Ayah>): List<SourceText> = withContext(io) {
        if (ayahs.isEmpty()) return@withContext emptyList()
        val from = ayahs.minOf { it.id }
        val to = ayahs.maxOf { it.id }
        sql.query(
            "SELECT source_id, ayah_from, ayah_to, text FROM source_text WHERE source_id = ? AND ayah_from <= ? AND ayah_to >= ? ORDER BY ayah_from",
            listOf(sourceId, to, from),
        ) { SourceText(it.string(0), it.int(1), it.int(2), it.string(3)) }
    }

    /** Attribution lines required by the data licences, shown on the About screen. */
    suspend fun sourceNotes(): Map<String, String> = withContext(io) {
        sql.query("SELECT key, value FROM meta", emptyList()) { it.string(0) to it.string(1) }.toMap()
    }

    private fun loadSurahs(): List<Surah> = surahCache ?: sql.query(
        "SELECT number, name_ar, name_translit, name_en, ayah_count, revelation_type, revelation_order, start_page, end_page FROM surah ORDER BY number",
        emptyList(),
    ) {
        Surah(it.int(0), it.string(1), it.string(2), it.string(3), it.int(4),
            RevelationType.parse(it.string(5)), it.int(6), it.int(7), it.int(8))
    }.also { surahCache = it }

    private fun loadPageInfo(page: Int): PageInfo {
        require(page in 1..PAGE_COUNT) { "Page must be 1..$PAGE_COUNT" }
        return sql.query("SELECT page, start_sura, start_aya, end_sura, end_aya, juz FROM page WHERE page = ?", listOf(page)) {
            PageInfo(it.int(0), it.int(1), it.int(2), it.int(3), it.int(4), it.int(5))
        }.single()
    }

    companion object {
        private const val AYAH_SELECT =
            "SELECT id, sura, aya, page, juz, hizb_quarter, sajda, text_ar, text_ar_display FROM ayah"
        private const val SOURCE_SELECT =
            "SELECT id, kind, language_code, language_name, name, author, rtl, licence, source_url, source_version, is_default FROM text_source"

        private fun readAyah(r: SqlRow) = Ayah(
            id = r.int(0), sura = r.int(1), aya = r.int(2), page = r.int(3), juz = r.int(4),
            hizbQuarter = r.int(5), sajda = r.int(6) == 1, textArabic = r.string(7),
            textArabicDisplay = r.string(8),
        )

        private fun readSource(r: SqlRow) = TextSource(
            id = r.string(0), kind = SourceKind.parse(r.string(1)), languageCode = r.string(2), languageName = r.string(3),
            name = r.string(4), author = r.string(5), rtl = r.int(6) == 1, licence = r.string(7), sourceUrl = r.string(8),
            sourceVersion = r.string(9), isDefault = r.int(10) == 1,
        )

        /** Groups a page's ayahs, inserting a header (and basmala where it applies) wherever a surah starts. */
        internal fun buildSegments(ayahs: List<Ayah>, surahs: List<Surah>): List<PageSegment> {
            val out = mutableListOf<PageSegment>()
            var run = mutableListOf<Ayah>()
            fun flush() { if (run.isNotEmpty()) { out += PageSegment.Ayat(run); run = mutableListOf() } }
            for (a in ayahs) {
                if (a.aya == 1) {
                    flush()
                    val s = surahs[a.sura - 1]
                    out += PageSegment.SurahHeader(s)
                    if (s.showsBasmalaHeader) out += PageSegment.Basmala
                }
                run += a
            }
            flush()
            return out
        }
    }
}
