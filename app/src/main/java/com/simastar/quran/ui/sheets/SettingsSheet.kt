package com.simastar.quran.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReadingMode
import com.simastar.quran.data.TextSource
import com.simastar.quran.data.ThemeChoice
import com.simastar.quran.data.pickSource
import com.simastar.quran.ui.Segmented
import com.simastar.quran.ui.SectionLabel
import com.simastar.quran.ui.theme.Haske

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: ReaderSettings,
    translations: List<TextSource>,
    tafsirs: List<TextSource>,
    onChange: (ReaderSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Haske.colors.surface,
    ) {
        SettingsContent(settings, translations, tafsirs, onChange, Modifier.navigationBarsPadding())
    }
}

/** The reader settings: page mode, theme, and the translation and tafsir layers. */
@Composable
fun SettingsContent(
    settings: ReaderSettings,
    translations: List<TextSource>,
    tafsirs: List<TextSource>,
    onChange: (ReaderSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Haske.colors
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        Text("Reader settings", style = MaterialTheme.typography.titleLarge, color = c.ink)

        SectionLabel("Reading mode", Modifier.padding(top = 20.dp, bottom = 8.dp))
        Segmented(
            options = listOf(ReadingMode.MUSHAF to "Mushaf pages", ReadingMode.FLOW to "Free flow"),
            selected = settings.mode,
            onSelect = { onChange(settings.copy(mode = it)) },
        )
        Text(
            if (settings.mode == ReadingMode.MUSHAF) "604 pages, the same page breaks as the printed Madani Mushaf. Swipe to turn pages."
            else "One continuous scroll. Page dividers still show where each printed page starts.",
            style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 8.dp),
        )

        SectionLabel("Theme", Modifier.padding(top = 20.dp, bottom = 8.dp))
        Segmented(
            options = listOf(ThemeChoice.DAY to "Day", ThemeChoice.NIGHT to "Night", ThemeChoice.SYSTEM to "Phone"),
            selected = settings.theme,
            onSelect = { onChange(settings.copy(theme = it)) },
        )

        HorizontalDivider(Modifier.padding(top = 20.dp), color = c.line)
        LayerSwitch(
            title = "Translation",
            subtitle = if (settings.translationEnabled) "Shown under the Quran text" else "Off: only the Quran text is shown",
            checked = settings.translationEnabled,
            enabled = translations.isNotEmpty(),
            tag = "switch_translation",
            onCheckedChange = { onChange(settings.copy(translationEnabled = it)) },
        )
        SourcePicker(
            sources = translations,
            selected = pickSource(translations, settings.translationSourceId),
            enabled = settings.translationEnabled,
            onSelect = { onChange(settings.copy(translationSourceId = it.id, translationEnabled = true)) },
        )

        HorizontalDivider(Modifier.padding(top = 12.dp), color = c.line)
        LayerSwitch(
            title = "Tafsir",
            subtitle = if (tafsirs.isEmpty()) "Not installed yet" else if (settings.tafsirEnabled) "Explanation shown with each ayah" else "Off",
            checked = settings.tafsirEnabled && tafsirs.isNotEmpty(),
            enabled = tafsirs.isNotEmpty(),
            tag = "switch_tafsir",
            onCheckedChange = { onChange(settings.copy(tafsirEnabled = it)) },
        )
        if (tafsirs.isEmpty()) {
            Text(
                "No tafsir text is in the app yet. Sheikh Gumi's tafsir will appear here once a written copy that may be shared is added. Tafsir by other scholars and in other languages can be added the same way.",
                style = MaterialTheme.typography.bodySmall, color = c.muted,
                modifier = Modifier.fillMaxWidth().background(c.soft, RoundedCornerShape(10.dp)).padding(12.dp).testTag("tafsir_empty"),
            )
        } else {
            SourcePicker(
                sources = tafsirs,
                selected = pickSource(tafsirs, settings.tafsirSourceId),
                enabled = settings.tafsirEnabled,
                onSelect = { onChange(settings.copy(tafsirSourceId = it.id, tafsirEnabled = true)) },
            )
        }
    }
}

@Composable
private fun LayerSwitch(title: String, subtitle: String, checked: Boolean, enabled: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    val c = Haske.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        Switch(
            checked = checked, onCheckedChange = onCheckedChange, enabled = enabled,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(checkedTrackColor = c.primary, checkedThumbColor = c.onPrimary),
        )
    }
}

/** Sources grouped by language, one radio row each. */
@Composable
private fun SourcePicker(sources: List<TextSource>, selected: TextSource?, enabled: Boolean, onSelect: (TextSource) -> Unit) {
    val c = Haske.colors
    Column(Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.55f)) {
        sources.groupBy { it.languageName }.forEach { (language, list) ->
            Text(language, style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp))
            list.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { onSelect(s) }.padding(vertical = 4.dp).testTag("source_${s.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = s.id == selected?.id, onClick = { onSelect(s) }, colors = RadioButtonDefaults.colors(selectedColor = c.primary))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.bodyLarge, color = c.ink)
                        Text(s.author, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
            }
        }
    }
}
