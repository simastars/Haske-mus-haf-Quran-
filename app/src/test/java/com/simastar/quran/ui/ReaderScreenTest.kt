package com.simastar.quran.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.simastar.quran.data.AndroidSqlReader
import com.simastar.quran.data.QuranDatabase
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.QuranRepositoryTest
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReadingMode
import com.simastar.quran.data.ReadingPosition
import com.simastar.quran.ui.reader.ReaderScreen
import com.simastar.quran.ui.theme.HaskeTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files

/** Opens the real reader on the bundled Quran database, in both reading modes. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReaderScreenTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var dir: File
    private lateinit var database: QuranDatabase
    private lateinit var repository: QuranRepository

    @Before fun setUp() {
        dir = Files.createTempDirectory("reader").toFile()
        database = QuranDatabase(File(dir, "quran.db"), { QuranRepositoryTest.bundledDb().inputStream() })
        repository = QuranRepository(AndroidSqlReader { database.get() })
    }

    @After fun tearDown() { database.close(); dir.deleteRecursively() }

    @Test fun `reader shows page 2 with its translation, saves the place, and switches to free flow`() {
        var settings by mutableStateOf(ReaderSettings())
        var shown: ReadingPosition? = null
        compose.setContent {
            HaskeTheme(night = false) {
                ReaderScreen(repository, startPage = 2, settings = settings, onSettingsChange = { settings = it }, onPageShown = { shown = it }, onBack = {})
            }
        }
        compose.waitUntilAtLeastOneExists(hasText("Al-Baqara"), 10_000)
        compose.waitUntilAtLeastOneExists(hasText("Fassarar Gumi · this page".uppercase()), 10_000)
        compose.waitUntil(10_000) { shown != null }
        assertEquals(ReadingPosition(2, 2, 1), shown)

        compose.onNodeWithTag("toggle_translation").performClick()
        assertEquals(false, settings.translationEnabled)

        compose.onNodeWithTag("toggle_mode").performClick()
        assertEquals(ReadingMode.FLOW, settings.mode)
        compose.waitUntilAtLeastOneExists(hasTestTag("flow_list"), 10_000)
        compose.waitUntilAtLeastOneExists(hasTestTag("ayah_2_1"), 10_000)

        compose.onNodeWithTag("open_settings").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Reader settings"), 10_000)
    }
}
