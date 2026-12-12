package com.simastar.quran.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.simastar.quran.data.Juz
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReadingMode
import com.simastar.quran.data.ReadingPosition
import com.simastar.quran.data.RevelationType
import com.simastar.quran.data.SourceKind
import com.simastar.quran.data.Surah
import com.simastar.quran.data.TextSource
import com.simastar.quran.data.ThemeChoice
import com.simastar.quran.ui.home.HomeContent
import com.simastar.quran.ui.sheets.GoToContent
import com.simastar.quran.ui.sheets.SettingsContent
import com.simastar.quran.ui.theme.HaskeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the screens with sample data and checks what a reader can see and change. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    private val surahs = listOf(
        Surah(1, "الفاتحة", "Al-Faatiha", "The Opening", 7, RevelationType.MECCAN, 5, 1, 1),
        Surah(2, "البقرة", "Al-Baqara", "The Cow", 286, RevelationType.MEDINAN, 87, 2, 49),
    )
    private val gumi = TextSource("ha.gumi", SourceKind.TRANSLATION, "ha", "Hausa", "Fassarar Gumi", "Sheikh Abubakar Mahmoud Gumi", false, "", "", "", true)

    @Test fun `home lists surahs, continues reading and opens a surah at its first page`() {
        var opened = 0
        compose.setContent {
            HaskeTheme(night = false) {
                HomeContent(surahs, listOf(Juz(1, 1, 1, 1)), ReadingPosition(1, 1, 5), onOpenPage = { opened = it }, onAbout = {})
            }
        }
        compose.onNodeWithText("CONTINUE READING").assertExists()
        compose.onNodeWithText("Ayah 5 · Page 1").assertExists()
        compose.onNodeWithText("Al-Baqara").performClick()
        assertEquals(2, opened)
        compose.onNodeWithText("Juz").performClick()
        compose.onNodeWithText("Juz 1").assertExists()
    }

    @Test fun `settings switch mode, theme and translation, and say plainly that no tafsir is installed`() {
        var settings by mutableStateOf(ReaderSettings())
        compose.setContent {
            HaskeTheme(night = settings.theme == ThemeChoice.NIGHT) {
                SettingsContent(settings, listOf(gumi), emptyList(), onChange = { settings = it })
            }
        }
        compose.onNodeWithText("Free flow").performClick()
        assertEquals(ReadingMode.FLOW, settings.mode)
        compose.onNodeWithText("Night").performClick()
        assertEquals(ThemeChoice.NIGHT, settings.theme)

        compose.onNodeWithTag("switch_translation").assertIsOn().performClick()
        assertFalse(settings.translationEnabled)
        compose.onNodeWithTag("switch_translation").assertIsOff()
        compose.onNodeWithText("Off: only the Quran text is shown").assertExists()

        compose.onNodeWithText("Fassarar Gumi").performClick()
        assertEquals("ha.gumi", settings.translationSourceId)

        compose.onNodeWithTag("tafsir_empty").assertExists()
        compose.onNodeWithTag("switch_tafsir").assertIsOff()
    }

    @Test fun `go to opens a typed page`() {
        var opened = 0
        compose.setContent { HaskeTheme(night = true) { GoToContent(surahs, emptyList(), onGo = { opened = it }) } }
        compose.onNodeWithText("Page").performClick()
        compose.onNodeWithTag("page_field").performTextInput("300")
        compose.onNodeWithTag("page_go").performClick()
        assertEquals(300, opened)
    }
}
