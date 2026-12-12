package com.simastar.quran.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class ReaderSettingsStoreTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("settings_test", Context.MODE_PRIVATE)

    @Test fun `first run uses Mushaf pages, the phone theme and the translation on`() {
        assertEquals(ReaderSettings(), ReaderSettingsStore(prefs).load())
        assertEquals(ReadingMode.MUSHAF, ReaderSettings().mode)
        assertEquals(ThemeChoice.SYSTEM, ReaderSettings().theme)
    }

    @Test fun `saves and loads every setting`() {
        val s = ReaderSettings(ReadingMode.FLOW, ThemeChoice.NIGHT, translationEnabled = false, translationSourceId = "ha.gumi", tafsirEnabled = true, tafsirSourceId = "x")
        ReaderSettingsStore(prefs).save(s)
        assertEquals(s, ReaderSettingsStore(prefs).load())
    }

    @Test fun `unknown stored values fall back to defaults`() {
        prefs.edit().putString("mode", "SIDEWAYS").putString("theme", "PURPLE").apply()
        val loaded = ReaderSettingsStore(prefs).load()
        assertEquals(ReadingMode.MUSHAF, loaded.mode)
        assertEquals(ThemeChoice.SYSTEM, loaded.theme)
        assertNull(loaded.translationSourceId)
    }
}
