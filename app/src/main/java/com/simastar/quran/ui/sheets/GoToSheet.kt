package com.simastar.quran.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.Juz
import com.simastar.quran.data.PAGE_COUNT
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.Surah
import com.simastar.quran.ui.Segmented
import com.simastar.quran.ui.theme.Haske
import com.simastar.quran.ui.theme.QuranFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoToSheet(repository: QuranRepository, surahs: List<Surah>, onGo: (Int) -> Unit, onDismiss: () -> Unit) {
    val juz by produceState<List<Juz>>(emptyList()) { value = repository.juzList() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Haske.colors.surface,
    ) {
        GoToContent(surahs, juz, onGo, Modifier.navigationBarsPadding())
    }
}

/** Jump by surah, juz or page number. */
@Composable
fun GoToContent(surahs: List<Surah>, juz: List<Juz>, onGo: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Haske.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        Text("Go to", style = MaterialTheme.typography.titleLarge, color = c.ink)
        Segmented(
            options = listOf(0 to "Surah", 1 to "Juz", 2 to "Page"),
            selected = tab, onSelect = { tab = it },
            modifier = Modifier.padding(vertical = 12.dp),
        )
        when (tab) {
            0 -> LazyColumn(Modifier.fillMaxWidth().height(420.dp)) {
                items(surahs, key = { it.number }) { s ->
                    PickRow("${s.number}. ${s.nameTransliterated}", "Page ${s.startPage}", s.nameArabic) { onGo(s.startPage) }
                }
            }
            1 -> LazyColumn(Modifier.fillMaxWidth().height(420.dp)) {
                items(juz, key = { it.number }) { j ->
                    val name = surahs.getOrNull(j.sura - 1)?.nameTransliterated ?: "Surah ${j.sura}"
                    PickRow("Juz ${j.number}", "$name ${j.sura}:${j.aya} · page ${j.page}", null) { onGo(j.page) }
                }
            }
            else -> PageEntry(onGo)
        }
    }
}

@Composable
private fun PickRow(title: String, subtitle: String, arabic: String?, onClick: () -> Unit) {
    val c = Haske.colors
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = c.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            if (arabic != null) Text(arabic, fontFamily = QuranFont, fontSize = 20.sp, color = c.primary)
        }
        HorizontalDivider(color = c.line)
    }
}

/** Parses a typed page number; null when it is not a page of the Mushaf. */
fun parsePage(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..PAGE_COUNT }

@Composable
private fun PageEntry(onGo: (Int) -> Unit) {
    val c = Haske.colors
    var text by rememberSaveable { mutableStateOf("") }
    val page = parsePage(text)
    val showError = text.isNotBlank() && page == null
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { v -> text = v.filter { it.isDigit() }.take(3) },
            label = { Text("Page (1 to $PAGE_COUNT)") },
            isError = showError,
            supportingText = { if (showError) Text("Choose a page from 1 to $PAGE_COUNT") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { page?.let(onGo) }),
            modifier = Modifier.fillMaxWidth().testTag("page_field"),
        )
        Button(
            onClick = { page?.let(onGo) }, enabled = page != null,
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("page_go"),
        ) { Text("Open page") }
    }
}
