package com.simastar.quran.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.MatchIn
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.QuranSearch
import com.simastar.quran.data.SearchHit
import com.simastar.quran.data.SearchResults
import com.simastar.quran.data.SourceKind
import com.simastar.quran.data.Surah
import com.simastar.quran.data.TextSource
import com.simastar.quran.data.pickSource
import com.simastar.quran.ui.SectionLabel
import com.simastar.quran.ui.home.SurahRow
import com.simastar.quran.ui.reader.Rtl
import com.simastar.quran.ui.reader.quranStyle
import com.simastar.quran.ui.snippet
import com.simastar.quran.ui.theme.Haske
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    search: QuranSearch,
    repository: QuranRepository,
    translationSourceId: String?,
    onOpenAyah: (page: Int, ayahId: Int) -> Unit,
    onOpenSurah: (page: Int) -> Unit,
    onBack: () -> Unit,
) {
    val surahs by produceState<List<Surah>>(emptyList()) { value = repository.surahs() }
    // Search the translation picked in settings, even while it is hidden in the reader.
    val translation by produceState<TextSource?>(null, translationSourceId) {
        value = pickSource(repository.textSources(SourceKind.TRANSLATION), translationSourceId)
    }
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<SearchResults?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(query, translation?.id) {
        if (query.isBlank()) { results = null; busy = false; return@LaunchedEffect }
        busy = true
        delay(250) // wait for typing to pause
        results = search.search(query, translation?.id)
        busy = false
    }
    SearchContent(query, { query = it }, results, busy, surahs, translation?.name, onOpenAyah, onOpenSurah, onBack)
}

@Composable
fun SearchContent(
    query: String,
    onQueryChange: (String) -> Unit,
    results: SearchResults?,
    busy: Boolean,
    surahs: List<Surah>,
    translationName: String?,
    onOpenAyah: (page: Int, ayahId: Int) -> Unit,
    onOpenSurah: (page: Int) -> Unit,
    onBack: () -> Unit,
) {
    val c = Haske.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().background(c.paper).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.ink) }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search Arabic, Hausa or a surah") },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Filled.Close, contentDescription = "Clear", tint = c.muted) }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.primary, unfocusedBorderColor = c.line, focusedContainerColor = c.surface, unfocusedContainerColor = c.surface),
                modifier = Modifier.weight(1f).focusRequester(focus).testTag("search_field"),
            )
        }
        HorizontalDivider(color = c.line)
        when {
            query.isBlank() -> Hint(
                "Type a word in Arabic, with or without harakat, a word from ${translationName ?: "the translation"}, a surah name, or a reference such as 2:255.",
            )
            busy && results == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.primary) }
            results == null -> Unit
            results.isEmpty -> Hint("Nothing found for “${results.query}”. Try fewer words or another spelling.")
            else -> ResultList(results, surahs, onOpenAyah, onOpenSurah)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Haske.colors.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp).testTag("search_hint"))
}

@Composable
private fun ResultList(results: SearchResults, surahs: List<Surah>, onOpenAyah: (Int, Int) -> Unit, onOpenSurah: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("search_results"), contentPadding = WindowInsets.navigationBars.asPaddingValues()) {
        if (results.surahs.isNotEmpty()) {
            item("surah_label") { SectionLabel("Surahs", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp)) }
            items(results.surahs, key = { "s${it.number}" }) { s -> SurahRow(s) { onOpenSurah(s.startPage) } }
        }
        if (results.hits.isNotEmpty()) {
            item("ayah_label") {
                val shown = results.hits.size
                val label = if (results.totalAyahs > shown) "Ayat · first $shown of ${results.totalAyahs}" else "Ayat · $shown"
                SectionLabel(label, Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp))
            }
            items(results.hits, key = { "a${it.ayah.id}" }) { hit -> HitRow(hit, surahs.getOrNull(hit.ayah.sura - 1)) { onOpenAyah(hit.ayah.page, hit.ayah.id) } }
        }
    }
}

private fun highlighted(text: String, range: IntRange?, style: SpanStyle): AnnotatedString = buildAnnotatedString {
    if (range == null || range.isEmpty() || range.last >= text.length) { append(text); return@buildAnnotatedString }
    append(text.substring(0, range.first))
    withStyle(style) { append(text.substring(range.first, range.last + 1)) }
    append(text.substring(range.last + 1))
}

@Composable
private fun HitRow(hit: SearchHit, surah: Surah?, onClick: () -> Unit) {
    val c = Haske.colors
    val mark = SpanStyle(background = c.goldSoft, color = c.ink)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("hit_${hit.ayah.sura}_${hit.ayah.aya}")) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                "${surah?.nameTransliterated ?: "Surah ${hit.ayah.sura}"} ${hit.ayah.sura}:${hit.ayah.aya} · page ${hit.ayah.page}",
                style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold,
            )
            val (piece, range) = snippet(hit.text, hit.match)
            if (hit.matchIn == MatchIn.TRANSLATION) {
                Text(highlighted(piece, range, mark), style = MaterialTheme.typography.bodyMedium, color = c.ink, maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            } else {
                Rtl {
                    Text(highlighted(piece, range, mark), style = quranStyle(20), maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = c.line)
    }
}
