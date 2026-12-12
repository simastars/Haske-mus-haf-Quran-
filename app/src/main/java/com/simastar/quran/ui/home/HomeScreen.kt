package com.simastar.quran.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.Juz
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.ReadingPosition
import com.simastar.quran.data.RevelationType
import com.simastar.quran.data.Surah
import com.simastar.quran.ui.RoundIconButton
import com.simastar.quran.ui.Segmented
import com.simastar.quran.ui.theme.Haske
import com.simastar.quran.ui.theme.QuranFont

private data class HomeData(val surahs: List<Surah>, val juz: List<Juz>)

@Composable
fun HomeScreen(
    repository: QuranRepository,
    lastPosition: ReadingPosition?,
    onOpenPage: (Int) -> Unit,
    onAbout: () -> Unit,
    onSearch: () -> Unit = {},
) {
    val data by produceState<HomeData?>(null) { value = HomeData(repository.surahs(), repository.juzList()) }
    HomeContent(data?.surahs.orEmpty(), data?.juz.orEmpty(), lastPosition, onOpenPage, onAbout, onSearch)
}

@Composable
fun HomeContent(
    surahs: List<Surah>,
    juz: List<Juz>,
    lastPosition: ReadingPosition?,
    onOpenPage: (Int) -> Unit,
    onAbout: () -> Unit,
    onSearch: () -> Unit = {},
) {
    val c = Haske.colors
    var showJuz by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.paper).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Haske Mus'haf", style = MaterialTheme.typography.titleLarge, color = c.ink)
                Text("Al-Qur'ani mai girma", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            RoundIconButton(Icons.Filled.Search, "Search", onSearch, Modifier.testTag("home_search"))
            Spacer(Modifier.width(8.dp))
            RoundIconButton(Icons.Outlined.Info, "About and sources", onAbout)
        }
        LazyColumn(
            Modifier.fillMaxSize().testTag("home_list"),
            contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        ) {
            if (lastPosition != null && surahs.isNotEmpty()) {
                item("continue") {
                    ContinueCard(surahs[lastPosition.sura - 1], lastPosition) { onOpenPage(lastPosition.page) }
                }
            }
            item("tabs") {
                Segmented(
                    options = listOf(false to "Surahs", true to "Juz"),
                    selected = showJuz,
                    onSelect = { showJuz = it },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
            if (showJuz) {
                items(juz, key = { "j${it.number}" }) { j ->
                    JuzRow(j, surahs.getOrNull(j.sura - 1)) { onOpenPage(j.page) }
                }
            } else {
                items(surahs, key = { "s${it.number}" }) { s -> SurahRow(s) { onOpenPage(s.startPage) } }
            }
        }
    }
}

@Composable
private fun ContinueCard(surah: Surah, position: ReadingPosition, onClick: () -> Unit) {
    val c = Haske.colors
    Row(
        Modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.primary)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("CONTINUE READING", style = MaterialTheme.typography.labelSmall, color = c.goldSoft, fontWeight = FontWeight.Bold)
            Text(surah.nameTransliterated, style = MaterialTheme.typography.titleMedium, color = c.onPrimary, modifier = Modifier.padding(top = 4.dp))
            Text("Ayah ${position.aya} · Page ${position.page}", style = MaterialTheme.typography.bodySmall, color = c.onPrimary.copy(alpha = 0.8f))
        }
        Text(surah.nameArabic, fontFamily = QuranFont, fontSize = 26.sp, color = c.onPrimary)
    }
}

@Composable
private fun NumberBadge(n: Int) {
    val c = Haske.colors
    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(28.dp).rotate(45f).border(1.5.dp, c.gold, RoundedCornerShape(6.dp)))
        Text("$n", style = MaterialTheme.typography.labelMedium, color = c.goldText, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun SurahRow(surah: Surah, onClick: () -> Unit) {
    val c = Haske.colors
    Column(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(surah.number)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(surah.nameTransliterated, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.ink)
                val type = if (surah.revelationType == RevelationType.MEDINAN) "Medinan" else "Meccan"
                Text("$type · ${surah.ayahCount} ayat · page ${surah.startPage}", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            Text(surah.nameArabic, fontFamily = QuranFont, fontSize = 22.sp, color = c.primary)
        }
        HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp), color = c.line)
    }
}

@Composable
private fun JuzRow(juz: Juz, surah: Surah?, onClick: () -> Unit) {
    val c = Haske.colors
    Column(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NumberBadge(juz.number)
            Column(Modifier.weight(1f)) {
                Text("Juz ${juz.number}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = c.ink)
                Text("Starts at ${surah?.nameTransliterated ?: "Surah ${juz.sura}"} ${juz.sura}:${juz.aya} · page ${juz.page}", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp), color = c.line)
    }
}
