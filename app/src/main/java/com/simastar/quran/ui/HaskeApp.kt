package com.simastar.quran.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.simastar.quran.data.AndroidSqlReader
import com.simastar.quran.data.QuranDatabase
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReaderSettingsStore
import com.simastar.quran.data.ReadingPosition
import com.simastar.quran.data.ReadingPositionStore
import com.simastar.quran.ui.about.AboutScreen
import com.simastar.quran.ui.home.HomeScreen
import com.simastar.quran.ui.reader.ReaderScreen
import com.simastar.quran.ui.theme.HaskeTheme
import com.simastar.quran.ui.theme.isNight

/** Everything the screens share, made once per process. */
class AppGraph private constructor(context: Context) {
    private val database = QuranDatabase(context.applicationContext)
    val repository = QuranRepository(AndroidSqlReader { database.get() })
    val positions = ReadingPositionStore(context.getSharedPreferences(ReadingPositionStore.PREFS_NAME, Context.MODE_PRIVATE))
    val settingsStore = ReaderSettingsStore(context.getSharedPreferences(ReaderSettingsStore.PREFS_NAME, Context.MODE_PRIVATE))

    companion object {
        @Volatile private var instance: AppGraph? = null
        fun get(context: Context): AppGraph = instance ?: synchronized(this) {
            instance ?: AppGraph(context.applicationContext).also { instance = it }
        }
    }
}

private const val SCREEN_HOME = 0
private const val SCREEN_READER = 1
private const val SCREEN_ABOUT = 2

@Composable
fun HaskeApp(graph: AppGraph, onNightChanged: (Boolean) -> Unit = {}) {
    var settings by androidx.compose.runtime.remember { mutableStateOf(graph.settingsStore.load()) }
    var lastPosition by androidx.compose.runtime.remember { mutableStateOf(graph.positions.load()) }
    var screen by rememberSaveable { mutableStateOf(SCREEN_HOME) }
    var readerPage by rememberSaveable { mutableStateOf(1) }

    fun updateSettings(new: ReaderSettings) {
        settings = new
        graph.settingsStore.save(new)
    }

    val night = isNight(settings.theme)
    androidx.compose.runtime.LaunchedEffect(night) { onNightChanged(night) }

    HaskeTheme(night = night) {
        when (screen) {
            SCREEN_READER -> {
                BackHandler { screen = SCREEN_HOME }
                ReaderScreen(
                    repository = graph.repository,
                    startPage = readerPage,
                    settings = settings,
                    onSettingsChange = ::updateSettings,
                    onPageShown = { position: ReadingPosition ->
                        readerPage = position.page
                        graph.positions.save(position)
                        lastPosition = position
                    },
                    onBack = { screen = SCREEN_HOME },
                )
            }
            SCREEN_ABOUT -> {
                BackHandler { screen = SCREEN_HOME }
                AboutScreen(repository = graph.repository, onBack = { screen = SCREEN_HOME })
            }
            else -> HomeScreen(
                repository = graph.repository,
                lastPosition = lastPosition,
                onOpenPage = { page -> readerPage = page; screen = SCREEN_READER },
                onAbout = { screen = SCREEN_ABOUT },
            )
        }
    }
}
