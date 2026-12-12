package com.simastar.quran.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.simastar.quran.data.AndroidSqlReader
import com.simastar.quran.data.QuranDatabase
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.QuranRepositoryTest
import com.simastar.quran.data.QuranSearch
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReadingMode
import com.simastar.quran.ui.reader.ReaderScreen
import com.simastar.quran.ui.search.SearchScreen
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

/** Search on the real database, and the reader marking the ayah a result points to. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchScreenTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var dir: File
    private lateinit var database: QuranDatabase
    private lateinit var repository: QuranRepository

    @Before fun setUp() {
        dir = Files.createTempDirectory("search").toFile()
        database = QuranDatabase(File(dir, "quran.db"), { QuranRepositoryTest.bundledDb().inputStream() })
        repository = QuranRepository(AndroidSqlReader { database.get() })
    }

    @After fun tearDown() { database.close(); dir.deleteRecursively() }

    @Test fun `typing finds ayat by reference, Arabic and Hausa, and a tap opens the ayah`() {
        var opened: Pair<Int, Int>? = null
        compose.setContent {
            HaskeTheme(night = false) {
                SearchScreen(
                    search = QuranSearch(repository),
                    repository = repository,
                    translationSourceId = null,
                    onOpenAyah = { page, id -> opened = page to id },
                    onOpenSurah = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithTag("search_field").performTextInput("2:255")
        compose.waitUntilAtLeastOneExists(hasTestTag("hit_2_255"), 15_000)

        // Arabic typed without harakat matches the Uthmani text.
        compose.onNodeWithTag("search_field").performTextReplacement("الحي القيوم")
        compose.waitUntilAtLeastOneExists(hasTestTag("hit_3_2"), 30_000)
        compose.waitUntilAtLeastOneExists(hasTestTag("hit_2_255"), 5_000)

        // Hausa typed without hooks or tildes matches Gumi's spelling.
        compose.onNodeWithTag("search_field").performTextReplacement("babu wani ubangiji face shi")
        compose.waitUntilAtLeastOneExists(hasTestTag("hit_2_255"), 30_000)

        compose.onNodeWithTag("hit_2_255").performClick()
        assertEquals(42 to 262, opened)
    }

    @Test fun `Mushaf page marks the found ayah`() {
        compose.setContent {
            HaskeTheme(night = false) {
                ReaderScreen(repository, startPage = 42, settings = ReaderSettings(), onSettingsChange = {}, onPageShown = {}, onBack = {}, highlightAyahId = 262)
            }
        }
        compose.waitUntilAtLeastOneExists(hasTestTag("highlighted_ayah_262"), 15_000)
    }

    @Test fun `free flow marks the found ayah too`() {
        compose.setContent {
            HaskeTheme(night = false) {
                ReaderScreen(repository, startPage = 42, settings = ReaderSettings(mode = ReadingMode.FLOW), onSettingsChange = {}, onPageShown = {}, onBack = {}, highlightAyahId = 262)
            }
        }
        compose.waitUntilAtLeastOneExists(hasTestTag("highlighted_ayah_262"), 15_000)
    }
}
