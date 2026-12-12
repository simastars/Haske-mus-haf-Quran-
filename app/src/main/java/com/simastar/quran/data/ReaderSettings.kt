package com.simastar.quran.data

import android.content.SharedPreferences

enum class ReadingMode { MUSHAF, FLOW }

enum class ThemeChoice { DAY, NIGHT, SYSTEM }

/** How the reader looks: page mode, theme, and which text layers are shown under the Quran. */
data class ReaderSettings(
    val mode: ReadingMode = ReadingMode.MUSHAF,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val translationEnabled: Boolean = true,
    /** Chosen translation; null means "use the default source". */
    val translationSourceId: String? = null,
    val tafsirEnabled: Boolean = false,
    val tafsirSourceId: String? = null,
)

/** Keeps [ReaderSettings] on the device only. */
class ReaderSettingsStore(private val prefs: SharedPreferences) {
    fun load(): ReaderSettings {
        val d = ReaderSettings()
        return ReaderSettings(
            mode = enumOr(prefs.getString(KEY_MODE, null), d.mode),
            theme = enumOr(prefs.getString(KEY_THEME, null), d.theme),
            translationEnabled = prefs.getBoolean(KEY_TRANSLATION_ON, d.translationEnabled),
            translationSourceId = prefs.getString(KEY_TRANSLATION_ID, null),
            tafsirEnabled = prefs.getBoolean(KEY_TAFSIR_ON, d.tafsirEnabled),
            tafsirSourceId = prefs.getString(KEY_TAFSIR_ID, null),
        )
    }

    fun save(settings: ReaderSettings) {
        prefs.edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_THEME, settings.theme.name)
            .putBoolean(KEY_TRANSLATION_ON, settings.translationEnabled)
            .putString(KEY_TRANSLATION_ID, settings.translationSourceId)
            .putBoolean(KEY_TAFSIR_ON, settings.tafsirEnabled)
            .putString(KEY_TAFSIR_ID, settings.tafsirSourceId)
            .apply()
    }

    private inline fun <reified E : Enum<E>> enumOr(value: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == value } ?: fallback

    companion object {
        const val PREFS_NAME = "reader_settings"
        private const val KEY_MODE = "mode"
        private const val KEY_THEME = "theme"
        private const val KEY_TRANSLATION_ON = "translation_on"
        private const val KEY_TRANSLATION_ID = "translation_id"
        private const val KEY_TAFSIR_ON = "tafsir_on"
        private const val KEY_TAFSIR_ID = "tafsir_id"
    }
}

/** Picks the source to show: the saved one if it is still installed, otherwise the default, otherwise the first. */
fun pickSource(sources: List<TextSource>, savedId: String?): TextSource? =
    sources.firstOrNull { it.id == savedId } ?: sources.firstOrNull { it.isDefault } ?: sources.firstOrNull()
