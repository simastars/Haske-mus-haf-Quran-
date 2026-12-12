package com.simastar.quran.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** Plain-JVM tests of the repository against the real bundled database in src/main/assets. */
class QuranRepositoryTest {
    private lateinit var sql: JdbcSqlReader
    private lateinit var repo: QuranRepository

    @Before fun setUp() {
        sql = JdbcSqlReader(bundledDb())
        repo = QuranRepository(sql, Dispatchers.Unconfined)
    }

    @After fun tearDown() = sql.close()

    @Test fun `has all 114 surahs with correct totals`() = runBlocking {
        val s = repo.surahs()
        assertEquals(SURAH_COUNT, s.size)
        assertEquals(AYAH_COUNT, s.sumOf { it.ayahCount })
        assertEquals("Al-Faatiha", s[0].nameTransliterated)
        assertEquals("البقرة", s[1].nameArabic)
        assertEquals(RevelationType.MEDINAN, s[1].revelationType)
        assertEquals(286, s[1].ayahCount)
        assertEquals(2, s[1].startPage)
        assertEquals(604, s[113].startPage)
        assertEquals(86, s.count { it.revelationType == RevelationType.MECCAN })
    }

    @Test fun `every page from 1 to 604 has ayahs and continues the previous page`() = runBlocking {
        var expectedId = 1
        for (p in 1..PAGE_COUNT) {
            val page = repo.mushafPage(p)
            val ayahs = page.ayahs
            assertTrue("page $p empty", ayahs.isNotEmpty())
            assertEquals("page $p first ayah", expectedId, ayahs.first().id)
            assertEquals(page.info.startSura to page.info.startAya, ayahs.first().sura to ayahs.first().aya)
            assertEquals(page.info.endSura to page.info.endAya, ayahs.last().sura to ayahs.last().aya)
            expectedId = ayahs.last().id + 1
        }
        assertEquals(AYAH_COUNT + 1, expectedId)
    }

    @Test fun `basmala line is the opening of Al-Fatiha and is removed from 2-1 for display`() = runBlocking {
        val basmala = repo.basmala()
        assertEquals(repo.ayah(1, 1)!!.textArabic, basmala)
        val baqara = repo.ayah(2, 1)!!
        assertTrue(baqara.textArabic.startsWith(basmala))
        assertFalse(baqara.textArabicDisplay.contains(basmala))
    }

    @Test fun `page 2 opens Al-Baqarah with header and basmala`() = runBlocking {
        val page = repo.mushafPage(2)
        assertTrue(page.segments[0] is PageSegment.SurahHeader)
        assertEquals(2, (page.segments[0] as PageSegment.SurahHeader).surah.number)
        assertEquals(PageSegment.Basmala, page.segments[1])
        val first = (page.segments[2] as PageSegment.Ayat).ayahs.first()
        assertEquals("الٓمٓ", first.textArabicDisplay)
        assertTrue(first.textArabic.startsWith("بِسْمِ"))
        assertEquals("A. L̃. M̃.", repo.sourceTexts("ha.gumi", listOf(first)).single().text)
        assertEquals(1, page.info.juz)
    }

    @Test fun `Al-Fatiha keeps the basmala as ayah 1 and At-Tawba has no basmala`() = runBlocking {
        val p1 = repo.mushafPage(1)
        assertFalse(p1.segments.contains(PageSegment.Basmala))
        assertTrue(p1.ayahs.first().textArabicDisplay.startsWith("بِسْمِ"))
        val tawbaPage = repo.mushafPage(repo.surah(9).startPage)
        val idx = tawbaPage.segments.indexOfFirst { it is PageSegment.SurahHeader && it.surah.number == 9 }
        assertTrue(idx >= 0)
        assertTrue(tawbaPage.segments[idx + 1] is PageSegment.Ayat)
    }

    @Test fun `a page with several surahs gets a header for each`() = runBlocking {
        val last = repo.mushafPage(604)
        val headers = last.segments.filterIsInstance<PageSegment.SurahHeader>().map { it.surah.number }
        assertEquals(listOf(112, 113, 114), headers)
        assertEquals(3, last.segments.count { it == PageSegment.Basmala })
    }

    @Test fun `basmala is removed only from the display text`() = runBlocking {
        for (s in repo.surahs().filter { it.showsBasmalaHeader }) {
            val a = repo.ayah(s.number, 1)!!
            assertFalse("${s.number}:1", a.textArabicDisplay.contains("ٱلرَّحِيمِ") && a.textArabicDisplay.startsWith("بِّسْمِ"))
            assertTrue("${s.number}:1 not shorter", a.textArabicDisplay.length < a.textArabic.length)
            assertTrue(a.textArabicDisplay.isNotBlank())
        }
    }

    @Test fun `juz list and lookups`() = runBlocking {
        val j = repo.juzList()
        assertEquals(JUZ_COUNT, j.size)
        assertEquals(Juz(30, 78, 1, 582), j.last())
        assertEquals(42, repo.pageOf(2, 255))
        assertTrue(repo.sourceTexts("ha.gumi", listOf(repo.ayah(2, 255)!!)).single().text.startsWith("Allah, bãbu wani Ubangiji"))
        assertNull(repo.ayah(1, 8))
        assertEquals(286, repo.ayahsOfSurah(2).size)
    }

    @Test fun `every ayah has Arabic text and a Gumi translation`() = runBlocking {
        val empty = sql.query("SELECT count(*) FROM ayah WHERE length(trim(text_ar)) = 0 OR length(trim(text_ar_display)) = 0", emptyList()) { it.int(0) }
        assertEquals(listOf(0), empty)
        val gumi = sql.query("SELECT count(*) FROM source_text WHERE source_id = 'ha.gumi' AND length(trim(text)) > 0 AND ayah_from = ayah_to", emptyList()) { it.int(0) }
        assertEquals(listOf(AYAH_COUNT), gumi)
        assertEquals(listOf(15), sql.query("SELECT count(*) FROM ayah WHERE sajda = 1", emptyList()) { it.int(0) })
    }

    @Test fun `translations are switchable sources with Gumi as the default`() = runBlocking {
        val translations = repo.textSources(SourceKind.TRANSLATION)
        assertEquals(listOf("ha.gumi"), translations.map { it.id })
        val gumi = translations.single()
        assertTrue(gumi.isDefault)
        assertEquals("ha", gumi.languageCode)
        assertTrue(gumi.author.contains("Gumi"))
        assertTrue(gumi.licence.isNotBlank())
        assertEquals(gumi, repo.textSource("ha.gumi"))
        assertNull(repo.textSource("missing"))
        assertTrue(repo.textSources(SourceKind.TAFSIR).isEmpty())
    }

    @Test fun `source texts follow the page and skip unknown sources`() = runBlocking {
        val page = repo.mushafPage(604)
        val texts = repo.sourceTexts("ha.gumi", page.ayahs)
        assertEquals(page.ayahs.map { it.id }, texts.map { it.ayahFrom })
        assertTrue(page.ayahs.all { a -> texts.any { it.covers(a.id) } })
        assertTrue(repo.sourceTexts("missing", page.ayahs).isEmpty())
        assertTrue(repo.sourceTexts("ha.gumi", emptyList()).isEmpty())
    }

    @Test fun `source notes carry the licence attribution`() = runBlocking {
        val notes = repo.sourceNotes()
        assertTrue(notes.getValue("arabic_source").contains("Tanzil"))
        assertTrue(notes.getValue("hausa_source").contains("Gumi"))
    }

    companion object {
        fun bundledDb(): File = listOf("src/main/assets/databases/quran.db", "app/src/main/assets/databases/quran.db")
            .map(::File).first { it.exists() }
    }
}
