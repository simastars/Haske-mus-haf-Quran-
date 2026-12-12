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
class ReadingPositionStoreTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test", Context.MODE_PRIVATE)

    @Test fun `empty until something is saved`() {
        assertNull(ReadingPositionStore(prefs).load())
    }

    @Test fun `saves and loads the last page`() {
        val store = ReadingPositionStore(prefs)
        store.save(ReadingPosition(page = 3, sura = 2, aya = 16))
        assertEquals(ReadingPosition(3, 2, 16), ReadingPositionStore(prefs).load())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects pages outside the Mushaf`() {
        ReadingPositionStore(prefs).save(ReadingPosition(605, 114, 1))
    }
}
