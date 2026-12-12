package com.simastar.quran.ui.reader

import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.PAGE_COUNT
import com.simastar.quran.data.PageInfo
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.ReaderSettings
import com.simastar.quran.data.ReadingMode
import com.simastar.quran.data.ReadingPosition
import com.simastar.quran.data.SourceKind
import com.simastar.quran.data.Surah
import com.simastar.quran.data.TextSource
import com.simastar.quran.data.pickSource
import com.simastar.quran.ui.RoundIconButton
import com.simastar.quran.ui.sheets.GoToSheet
import com.simastar.quran.ui.sheets.SettingsSheet
import com.simastar.quran.ui.theme.Haske
import com.simastar.quran.ui.theme.QuranFont
import kotlinx.coroutines.flow.distinctUntilChanged

private data class Sources(val translations: List<TextSource>, val tafsirs: List<TextSource>)
private data class PageHeader(val info: PageInfo, val surah: Surah)

@Composable
fun ReaderScreen(
    repository: QuranRepository,
    startPage: Int,
    settings: ReaderSettings,
    onSettingsChange: (ReaderSettings) -> Unit,
    onPageShown: (ReadingPosition) -> Unit,
    onBack: () -> Unit,
    onSearch: () -> Unit = {},
    highlightAyahId: Int? = null,
) {
    val c = Haske.colors
    val sources by produceState(Sources(emptyList(), emptyList())) {
        value = Sources(repository.textSources(SourceKind.TRANSLATION), repository.textSources(SourceKind.TAFSIR))
    }
    val basmala by produceState("") { value = repository.basmala() }
    val surahs by produceState<List<Surah>>(emptyList()) { value = repository.surahs() }

    val translation = if (settings.translationEnabled) pickSource(sources.translations, settings.translationSourceId) else null
    val tafsir = if (settings.tafsirEnabled) pickSource(sources.tafsirs, settings.tafsirSourceId) else null

    var currentPage by rememberSaveable { mutableIntStateOf(startPage.coerceIn(1, PAGE_COUNT)) }
    // A Go-to request: the page to show and a counter so asking for the same page twice still moves.
    var jump by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showGoTo by rememberSaveable { mutableStateOf(false) }

    val header by produceState<PageHeader?>(null, currentPage) {
        val info = repository.pageInfo(currentPage)
        value = PageHeader(info, repository.surah(info.startSura))
    }
    val pageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(header) {
        header?.let { pageShown(ReadingPosition(it.info.page, it.info.startSura, it.info.startAya)) }
    }

    val cache = remember { LruCache<String, PageContent>(24) }
    val pageContent: @Composable (Int) -> PageContent? = { page ->
        val cacheKey = "$page|${translation?.id}|${tafsir?.id}"
        // produceState keeps its value when the key changes, so load again whenever the layers change;
        // the old page stays on screen until the new one is ready.
        val content by produceState<PageContent?>(cache.get(cacheKey), cacheKey) {
            value = cache.get(cacheKey) ?: loadPageContent(repository, page, translation, tafsir).also { cache.put(cacheKey, it) }
        }
        content
    }

    Column(Modifier.fillMaxSize().background(c.paper)) {
        ReaderTopBar(header, onBack = onBack, onSearch = onSearch, onSettings = { showSettings = true })
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(settings.mode) {
                when (settings.mode) {
                    ReadingMode.MUSHAF -> {
                        val pagerState = rememberPagerState(initialPage = currentPage - 1) { PAGE_COUNT }
                        LaunchedEffect(pagerState) {
                            snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { currentPage = it + 1 }
                        }
                        LaunchedEffect(jump) { jump?.let { pagerState.scrollToPage(it.first - 1) } }
                        // Pages turn right to left, like a printed Mushaf, in any phone language.
                        Rtl {
                            HorizontalPager(state = pagerState, beyondViewportPageCount = 1, key = { it + 1 }, modifier = Modifier.testTag("mushaf_pager")) { index ->
                                Ltr { MushafPageView(pageContent(index + 1), index + 1, basmala, translation, tafsir, highlightAyahId = highlightAyahId) }
                            }
                        }
                    }
                    ReadingMode.FLOW -> {
                        val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentPage - 1)
                        LaunchedEffect(listState) {
                            snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect { currentPage = it + 1 }
                        }
                        LaunchedEffect(jump) { jump?.let { listState.scrollToItem(it.first - 1) } }
                        FlowView(listState, pageContent, basmala, translation, tafsir, highlightAyahId = highlightAyahId)
                    }
                }
            }
        }
        ReaderBottomBar(
            settings = settings,
            translationLabel = sources.translations.let { pickSource(it, settings.translationSourceId)?.languageName } ?: "Translation",
            onSurahs = onBack,
            onGoTo = { showGoTo = true },
            onToggleTranslation = { onSettingsChange(settings.copy(translationEnabled = !settings.translationEnabled)) },
            onToggleMode = {
                onSettingsChange(settings.copy(mode = if (settings.mode == ReadingMode.MUSHAF) ReadingMode.FLOW else ReadingMode.MUSHAF))
            },
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            translations = sources.translations,
            tafsirs = sources.tafsirs,
            onChange = onSettingsChange,
            onDismiss = { showSettings = false },
        )
    }
    if (showGoTo) {
        GoToSheet(
            repository = repository,
            surahs = surahs,
            onGo = { page ->
                showGoTo = false
                currentPage = page
                jump = page to ((jump?.second ?: 0) + 1)
            },
            onDismiss = { showGoTo = false },
        )
    }
}

@Composable
private fun ReaderTopBar(header: PageHeader?, onBack: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    val c = Haske.colors
    Column(Modifier.background(c.paper).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to surahs", tint = c.ink)
            }
            Column(Modifier.weight(1f)) {
                Text(header?.surah?.nameTransliterated ?: "", style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(header?.let { "Page ${it.info.page} · Juz ${it.info.juz}" } ?: "", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            Text(header?.surah?.nameArabic ?: "", fontFamily = QuranFont, fontSize = 22.sp, color = c.primary, modifier = Modifier.padding(horizontal = 10.dp))
            RoundIconButton(Icons.Filled.Search, "Search", onSearch, Modifier.testTag("open_search"))
            Spacer(Modifier.width(8.dp))
            RoundIconButton(Icons.Filled.Settings, "Reader settings", onSettings, Modifier.testTag("open_settings"))
        }
        HorizontalDivider(color = c.line)
    }
}

@Composable
private fun ReaderBottomBar(
    settings: ReaderSettings,
    translationLabel: String,
    onSurahs: () -> Unit,
    onGoTo: () -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleMode: () -> Unit,
) {
    val c = Haske.colors
    Column(Modifier.background(c.surface).navigationBarsPadding()) {
        HorizontalDivider(color = c.line)
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            BarItem("Surahs", onSurahs) { Icon(Icons.AutoMirrored.Filled.List, null, tint = c.muted, modifier = Modifier.size(22.dp)) }
            BarItem("Go to", onGoTo) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.muted, modifier = Modifier.size(22.dp)) }
            val on = settings.translationEnabled
            BarItem("$translationLabel ${if (on) "on" else "off"}", onToggleTranslation, active = on, tag = "toggle_translation") {
                GlyphBox(translationLabel.take(2), on)
            }
            val mushaf = settings.mode == ReadingMode.MUSHAF
            BarItem(if (mushaf) "Mushaf" else "Free flow", onToggleMode, active = true, tag = "toggle_mode") {
                GlyphBox(if (mushaf) "▯▯" else "≡", true)
            }
        }
    }
}

@Composable
private fun GlyphBox(text: String, on: Boolean) {
    val c = Haske.colors
    Box(
        Modifier.size(width = 30.dp, height = 22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (on) c.soft else c.surface)
            .border(1.dp, if (on) c.primary else c.line, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = if (on) c.primary else c.muted, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BarItem(label: String, onClick: () -> Unit, active: Boolean = false, tag: String? = null, icon: @Composable () -> Unit) {
    val c = Haske.colors
    Column(
        Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) c.primary else c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
