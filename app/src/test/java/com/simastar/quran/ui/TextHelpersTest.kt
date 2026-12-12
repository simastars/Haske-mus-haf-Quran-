package com.simastar.quran.ui

import com.simastar.quran.data.SourceKind
import com.simastar.quran.data.TextSource
import com.simastar.quran.data.pickSource
import com.simastar.quran.ui.sheets.parsePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextHelpersTest {
    @Test fun `numbers use Arabic-Indic digits`() {
        assertEquals("١", arabicDigits(1))
        assertEquals("٢٨٦", arabicDigits(286))
        assertEquals("٦٠٤", arabicDigits(604))
    }

    @Test fun `ayah marker is the end-of-ayah sign then the number`() {
        assertEquals("۝٧", ayahMarker(7))
    }

    @Test fun `typed page numbers must be inside the Mushaf`() {
        assertEquals(1, parsePage("1"))
        assertEquals(604, parsePage(" 604 "))
        assertNull(parsePage("0"))
        assertNull(parsePage("605"))
        assertNull(parsePage("abc"))
    }

    private fun src(id: String, default: Boolean = false) = TextSource(id, SourceKind.TRANSLATION, "ha", "Hausa", id, "", false, "", "", "", default)

    @Test fun `saved source wins, then the default, then the first`() {
        val list = listOf(src("a"), src("b", default = true), src("c"))
        assertEquals("c", pickSource(list, "c")?.id)
        assertEquals("b", pickSource(list, "gone")?.id)
        assertEquals("b", pickSource(list, null)?.id)
        assertEquals("a", pickSource(listOf(src("a"), src("c")), null)?.id)
        assertNull(pickSource(emptyList(), "a"))
    }
}
