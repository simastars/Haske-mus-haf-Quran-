package com.simastar.quran.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Search against the real bundled database. */
class QuranSearchTest {
    private lateinit var sql: JdbcSqlReader
    private lateinit var search: QuranSearch

    @Before fun setUp() {
        sql = JdbcSqlReader(QuranRepositoryTest.bundledDb())
        search = QuranSearch(QuranRepository(sql, Dispatchers.Unconfined), Dispatchers.Unconfined)
    }

    @After fun tearDown() = sql.close()

    @Test fun `Arabic folding drops harakat, tatweel and small letters`() {
        assertEquals(TextFolding.arabic("الرحمن").text, TextFolding.arabic("ٱلرَّحْمَـٰنِ").text)
        assertEquals(TextFolding.arabic("العالمين").text, TextFolding.arabic("ٱلْعَـٰلَمِينَ").text)
        assertEquals(TextFolding.arabic("بسم الله").text, TextFolding.arabic("بِسْمِ   ٱللَّهِ").text)
        assertEquals(TextFolding.arabic("إبراهيم").text, TextFolding.arabic("إِبْرَٰهِـۧمَ").text)
    }

    @Test fun `Latin folding matches Hausa hooked letters and tilde vowels`() {
        assertEquals("kasa babu madaukaki", TextFolding.latin("ƙasa bãbu Maɗaukaki").text)
    }

    @Test fun `folded matches map back to the original text`() {
        val raw = "ٱلْحَمْدُ لِلَّهِ رَبِّ"
        val f = TextFolding.arabic(raw)
        val q = TextFolding.arabic("رب").text
        val at = f.text.indexOf(q)
        assertEquals("رَبِّ", raw.substring(f.originalRange(at, at + q.length)).trimEnd())
    }

    @Test fun `plain Arabic without harakat finds the Uthmani ayah`() = runBlocking {
        val r = search.search("الحمد لله رب العالمين", "ha.gumi")
        assertTrue(r.hits.any { it.ayah.sura == 1 && it.ayah.aya == 2 })
        val hit = r.hits.first { it.ayah.sura == 1 && it.ayah.aya == 2 }
        assertEquals(MatchIn.ARABIC, hit.matchIn)
        assertTrue(hit.text.substring(hit.match!!).contains("حَمْدُ"))
    }

    @Test fun `common Arabic word reports the full count but returns at most the limit`() = runBlocking {
        val r = search.search("الله", null, limit = 50)
        assertEquals(50, r.hits.size)
        assertTrue(r.totalAyahs > 1000)
    }

    @Test fun `Hausa search ignores case, hooks and tildes`() = runBlocking {
        val r = search.search("babu wani ubangiji face shi", "ha.gumi")
        assertTrue(r.hits.any { it.ayah.sura == 2 && it.ayah.aya == 255 })
        val hit = r.hits.first { it.ayah.sura == 2 && it.ayah.aya == 255 }
        assertEquals(MatchIn.TRANSLATION, hit.matchIn)
        assertEquals("bãbu wani Ubangiji fãce Shi", hit.text.substring(hit.match!!))
        assertTrue(search.search("Maɗaukaki", "ha.gumi").hits.isNotEmpty())
    }

    @Test fun `surah names match in any spelling style`() = runBlocking {
        assertEquals(listOf(2), search.search("baqara", "ha.gumi").surahs.map { it.number })
        assertEquals(listOf(2), search.search("al baqara", "ha.gumi").surahs.map { it.number })
        assertEquals(listOf(112), search.search("112", null).surahs.map { it.number })
        assertTrue(search.search("البقرة", null).surahs.any { it.number == 2 })
    }

    @Test fun `a reference jumps straight to that ayah`() = runBlocking {
        val r = search.search("2:255", "ha.gumi")
        assertEquals(listOf(255), r.hits.map { it.ayah.aya })
        assertEquals(MatchIn.REFERENCE, r.hits.single().matchIn)
        assertEquals(0, search.search("2:999", "ha.gumi").hits.size)
        assertTrue(search.search("   ", "ha.gumi").isEmpty)
    }
}
