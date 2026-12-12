package com.simastar.quran.data

import android.content.SharedPreferences

/** Remembers the last page read, on the device only. */
class ReadingPositionStore(private val prefs: SharedPreferences) {
    fun load(): ReadingPosition? {
        val page = prefs.getInt(KEY_PAGE, 0)
        if (page !in 1..PAGE_COUNT) return null
        return ReadingPosition(page, prefs.getInt(KEY_SURA, 1), prefs.getInt(KEY_AYA, 1))
    }

    fun save(position: ReadingPosition) {
        require(position.page in 1..PAGE_COUNT)
        prefs.edit().putInt(KEY_PAGE, position.page).putInt(KEY_SURA, position.sura).putInt(KEY_AYA, position.aya).apply()
    }

    companion object {
        const val PREFS_NAME = "reading"
        private const val KEY_PAGE = "page"
        private const val KEY_SURA = "sura"
        private const val KEY_AYA = "aya"
    }
}
