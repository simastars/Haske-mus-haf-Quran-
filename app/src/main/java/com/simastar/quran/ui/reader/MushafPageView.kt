package com.simastar.quran.ui.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.Ayah
import com.simastar.quran.data.PageSegment
import com.simastar.quran.data.SourceText
import com.simastar.quran.data.Surah
import com.simastar.quran.data.TextSource
import com.simastar.quran.ui.SectionLabel
import com.simastar.quran.ui.arabicDigits
import com.simastar.quran.ui.ayahMarker
import com.simastar.quran.ui.theme.Haske
import com.simastar.quran.ui.theme.QuranFont

@Composable
fun quranStyle(size: Int = 23): TextStyle = TextStyle(
    fontFamily = QuranFont,
    fontSize = size.sp,
    lineHeight = (size * 2).sp,
    color = Haske.colors.ink,
    textDirection = TextDirection.Rtl,
)

/** Ayahs joined as in the Mushaf, each followed by its numbered ornament. */
fun ayahRun(ayahs: List<Ayah>): String =
    ayahs.joinToString(" ") { it.textArabicDisplay + " " + ayahMarker(it.aya) }

/** [ayahRun] with one ayah (text and marker) marked by [highlight]; also returns where that ayah sits. */
fun ayahRunHighlighted(ayahs: List<Ayah>, highlightAyahId: Int?, highlight: SpanStyle): Pair<AnnotatedString, IntRange?> {
    var range: IntRange? = null
    val text = buildAnnotatedString {
        ayahs.forEachIndexed { i, a ->
            if (i > 0) append(" ")
            val piece = a.textArabicDisplay + "\u00A0" + ayahMarker(a.aya)
            if (a.id == highlightAyahId) {
                range = length until length + piece.length
                withStyle(highlight) { append(piece) }
            } else append(piece)
        }
    }
    return text to range
}

/** The ayat of one page section, with the found ayah marked and scrolled into view. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyatText(ayahs: List<Ayah>, highlightAyahId: Int?) {
    val c = Haske.colors
    val (text, range) = remember(ayahs, highlightAyahId, c.goldSoft) {
        ayahRunHighlighted(ayahs, highlightAyahId, SpanStyle(background = c.goldSoft))
    }
    val requester = remember { BringIntoViewRequester() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    LaunchedEffect(layout, range) {
        val l = layout ?: return@LaunchedEffect
        val r = range ?: return@LaunchedEffect
        val end = (r.last + 1).coerceAtMost(l.layoutInput.text.length)
        if (r.first < end) requester.bringIntoView(l.getPathForRange(r.first, end).getBounds())
    }
    Text(
        text,
        style = quranStyle().copy(textAlign = TextAlign.Justify),
        onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester)
            .then(if (range != null) Modifier.testTag("highlighted_ayah_$highlightAyahId") else Modifier),
    )
}

/** Right-to-left block for Arabic, whatever the phone's language. */
@Composable
fun Rtl(content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)

@Composable
fun Ltr(content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)

@Composable
fun SurahHeaderBox(surah: Surah, modifier: Modifier = Modifier) {
    val c = Haske.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.soft, RoundedCornerShape(10.dp))
            .border(1.dp, c.gold, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Surah ${surah.number}", style = MaterialTheme.typography.labelSmall, color = c.goldText, modifier = Modifier.width(72.dp))
        Text(
            "سُورَةُ ${surah.nameArabic}",
            fontFamily = QuranFont, fontSize = 22.sp, color = c.primary,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
        )
        Text("${surah.ayahCount} ayat", style = MaterialTheme.typography.labelSmall, color = c.goldText, textAlign = TextAlign.End, modifier = Modifier.width(72.dp))
    }
}

@Composable
fun BasmalaLine(basmala: String) {
    Text(basmala, style = quranStyle(21).copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
}

@Composable
fun MushafPageView(
    content: PageContent?,
    pageNumber: Int,
    basmala: String,
    translation: TextSource?,
    tafsir: TextSource?,
    modifier: Modifier = Modifier,
    highlightAyahId: Int? = null,
) {
    val c = Haske.colors
    Column(
        modifier
            .fillMaxSize()
            .background(c.paper)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("mushaf_page_$pageNumber"),
    ) {
        // Gold double frame, as in a printed Mushaf.
        Box(
            Modifier
                .fillMaxWidth()
                .border(1.5.dp, c.gold, RoundedCornerShape(6.dp))
                .padding(3.dp)
                .border(0.75.dp, c.goldSoft, RoundedCornerShape(4.dp))
                .background(c.surface, RoundedCornerShape(4.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (content == null) {
                Box(Modifier.fillMaxWidth().heightIn(min = 480.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary)
                }
            } else {
                Rtl {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        content.page.segments.forEach { seg ->
                            when (seg) {
                                is PageSegment.SurahHeader -> Ltr { SurahHeaderBox(seg.surah) }
                                PageSegment.Basmala -> BasmalaLine(basmala)
                                is PageSegment.Ayat -> AyatText(seg.ayahs, highlightAyahId)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(arabicDigits(pageNumber), fontFamily = QuranFont, fontSize = 18.sp, color = c.goldText)
            content?.let { Text("Juz ${it.page.info.juz}", style = MaterialTheme.typography.labelSmall, color = c.muted) }
        }
        if (content != null && translation != null && content.translation.isNotEmpty()) {
            PageTranslationList(content.page.ayahs, content.translation, translation)
        }
        if (content != null && tafsir != null && content.tafsir.isNotEmpty()) {
            PageTafsirList(content.tafsir, content.page.ayahs, tafsir)
        }
    }
}

@Composable
private fun PageTranslationList(ayahs: List<Ayah>, texts: Map<Int, String>, source: TextSource) {
    val c = Haske.colors
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        SectionLabel("${source.name} · this page", Modifier.padding(bottom = 8.dp))
        ayahs.forEach { a ->
            val t = texts[a.id] ?: return@forEach
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text("${a.sura}:${a.aya}", style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp))
                Text(t, style = MaterialTheme.typography.bodyMedium, color = c.ink, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PageTafsirList(passages: List<SourceText>, ayahs: List<Ayah>, source: TextSource) {
    val c = Haske.colors
    val byId = ayahs.associateBy { it.id }
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        SectionLabel("${source.name} · tafsir", Modifier.padding(bottom = 8.dp))
        passages.forEach { p ->
            val from = byId[p.ayahFrom]
            val to = byId[p.ayahTo]
            val label = when {
                from != null && to != null && p.ayahFrom == p.ayahTo -> "${from.sura}:${from.aya}"
                from != null && to != null -> "${from.sura}:${from.aya}–${to.aya}"
                else -> ""
            }
            if (label.isNotEmpty()) Text(label, style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold)
            Text(p.text, style = MaterialTheme.typography.bodyMedium, color = c.ink, modifier = Modifier.padding(bottom = 10.dp))
        }
    }
}
