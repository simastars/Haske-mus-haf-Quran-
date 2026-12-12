package com.simastar.quran.ui.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.simastar.quran.data.Ayah
import com.simastar.quran.data.PAGE_COUNT
import com.simastar.quran.data.PageSegment
import com.simastar.quran.data.SourceText
import com.simastar.quran.data.TextSource
import com.simastar.quran.ui.ayahMarker
import com.simastar.quran.ui.theme.Haske

/** Continuous reading: every page one after another, with a thin divider where a printed page would turn. */
@Composable
fun FlowView(
    listState: LazyListState,
    pageContent: @Composable (Int) -> PageContent?,
    basmala: String,
    translation: TextSource?,
    tafsir: TextSource?,
    modifier: Modifier = Modifier,
    highlightAyahId: Int? = null,
) {
    val c = Haske.colors
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().background(c.paper).testTag("flow_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        items(PAGE_COUNT, key = { it + 1 }) { index ->
            val page = index + 1
            val content = pageContent(page)
            FlowPage(page, content, basmala, translation, tafsir, highlightAyahId)
        }
    }
}

@Composable
private fun FlowPage(page: Int, content: PageContent?, basmala: String, translation: TextSource?, tafsir: TextSource?, highlightAyahId: Int?) {
    val c = Haske.colors
    Column(Modifier.fillMaxWidth()) {
        PageDivider(page, content?.page?.info?.juz)
        if (content == null) {
            Box(Modifier.fillMaxWidth().heightIn(min = 360.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.primary)
            }
        } else content.page.segments.forEach { seg ->
            when (seg) {
                is PageSegment.SurahHeader -> SurahHeaderBox(seg.surah, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                PageSegment.Basmala -> Rtl { BasmalaLine(basmala) }
                is PageSegment.Ayat -> seg.ayahs.forEach { a ->
                    AyahRow(
                        ayah = a,
                        translation = content.translation[a.id]?.takeIf { translation != null },
                        tafsirSource = tafsir,
                        tafsir = content.tafsir.firstOrNull { it.ayahFrom == a.id }
                            ?: content.tafsir.firstOrNull { it.covers(a.id) && a == content.page.ayahs.first() },
                        highlighted = a.id == highlightAyahId,
                    )
                }
            }
        }
    }
}

@Composable
private fun PageDivider(page: Int, juz: Int?) {
    val c = Haske.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = c.goldSoft)
        Text(
            if (juz != null) "Page $page · Juz $juz" else "Page $page",
            style = MaterialTheme.typography.labelSmall, color = c.goldText,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        HorizontalDivider(Modifier.weight(1f), color = c.goldSoft)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyahRow(ayah: Ayah, translation: String?, tafsirSource: TextSource?, tafsir: SourceText?, highlighted: Boolean = false) {
    val c = Haske.colors
    var open by rememberSaveable(ayah.id) { mutableStateOf(false) }
    val requester = remember { BringIntoViewRequester() }
    if (highlighted) LaunchedEffect(Unit) { requester.bringIntoView() }
    Column(
        Modifier.fillMaxWidth()
            .bringIntoViewRequester(requester)
            .then(if (highlighted) Modifier.background(c.goldSoft.copy(alpha = 0.45f)).testTag("highlighted_ayah_${ayah.id}") else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("ayah_${ayah.sura}_${ayah.aya}"),
    ) {
        Rtl {
            Text(
                ayah.textArabicDisplay + " " + ayahMarker(ayah.aya),
                style = quranStyle().copy(textAlign = TextAlign.Start),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (translation != null) {
            Row(Modifier.padding(top = 6.dp)) {
                Text("${ayah.sura}:${ayah.aya}  ", style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold)
                Text(translation, style = MaterialTheme.typography.bodyMedium, color = c.ink)
            }
        }
        if (tafsirSource != null && tafsir != null) {
            Text(
                if (open) "Hide tafsir" else "Tafsir · ${tafsirSource.name}",
                style = MaterialTheme.typography.labelLarge, color = c.primary, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 4.dp),
            )
            if (open) {
                Text(
                    tafsir.text, style = MaterialTheme.typography.bodyMedium, color = c.ink,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).background(c.soft, RoundedCornerShape(10.dp)).padding(12.dp),
                )
            }
        }
        HorizontalDivider(Modifier.padding(top = 10.dp), color = c.line)
    }
}
