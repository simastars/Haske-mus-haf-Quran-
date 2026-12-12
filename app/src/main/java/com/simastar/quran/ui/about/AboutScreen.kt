package com.simastar.quran.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.SourceKind
import com.simastar.quran.data.TextSource
import com.simastar.quran.ui.SectionLabel
import com.simastar.quran.ui.theme.Haske
import org.json.JSONObject

private data class AboutData(val quranNotice: List<String>, val metadataNotice: List<String>, val sources: List<TextSource>)

/** Credits the data and fonts as their licences require. */
@Composable
fun AboutScreen(repository: QuranRepository, onBack: () -> Unit) {
    val c = Haske.colors
    val context = LocalContext.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    val data by produceState<AboutData?>(null) {
        val notes = repository.sourceNotes()
        val json = runCatching { JSONObject(notes["attribution_json"] ?: "{}") }.getOrElse { JSONObject() }
        fun lines(key: String): List<String> {
            val arr = json.optJSONObject(key)?.optJSONArray("noticeVerbatim") ?: return emptyList()
            return List(arr.length()) { arr.getString(it) }
        }
        value = AboutData(lines("quranText"), lines("metadata"),
            repository.textSources(SourceKind.TRANSLATION) + repository.textSources(SourceKind.TAFSIR))
    }
    fun open(url: String) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (e: ActivityNotFoundException) { /* no browser installed */ }
    }

    Column(Modifier.fillMaxSize().background(c.paper).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.ink) }
            Text("About and sources", style = MaterialTheme.typography.titleMedium, color = c.ink)
        }
        HorizontalDivider(color = c.line)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp)) {
            Text("Haske Mus'haf: Quran", style = MaterialTheme.typography.titleLarge, color = c.ink)
            Text("Version $version · free and open source", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Text(
                "Works fully offline. The app has no internet permission, no ads and no tracking. Your reading place and settings stay on this phone.",
                style = MaterialTheme.typography.bodyMedium, color = c.ink, modifier = Modifier.padding(top = 12.dp),
            )

            SectionLabel("Quran text", Modifier.padding(top = 24.dp, bottom = 6.dp))
            Text(
                "The Quran text is the Tanzil Uthmani text, shown without changes. Source: Tanzil Project. Please check tanzil.net for updates to the text.",
                style = MaterialTheme.typography.bodyMedium, color = c.ink,
            )
            OutlinedButton(onClick = { open("https://tanzil.net") }, modifier = Modifier.padding(top = 8.dp)) { Text("Open tanzil.net", color = c.primary) }
            data?.quranNotice?.takeIf { it.isNotEmpty() }?.let { Notice(it) }

            SectionLabel("Translations and tafsir", Modifier.padding(top = 24.dp, bottom = 6.dp))
            data?.sources?.forEach { s ->
                Text("${s.name} (${s.languageName})", style = MaterialTheme.typography.titleSmall, color = c.ink)
                Text(s.author, style = MaterialTheme.typography.bodySmall, color = c.muted)
                Text(s.licence, style = MaterialTheme.typography.bodySmall, color = c.ink, modifier = Modifier.padding(top = 2.dp))
                if (s.sourceUrl.startsWith("https://")) {
                    OutlinedButton(onClick = { open(s.sourceUrl) }, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)) { Text("Open source page", color = c.primary) }
                }
            }

            SectionLabel("Page and surah data", Modifier.padding(top = 24.dp, bottom = 6.dp))
            Text("Surah, juz and 604-page Mushaf data: Tanzil Quran Metadata.", style = MaterialTheme.typography.bodyMedium, color = c.ink)
            data?.metadataNotice?.takeIf { it.isNotEmpty() }?.let { Notice(it) }

            SectionLabel("Fonts", Modifier.padding(top = 24.dp, bottom = 6.dp))
            Text("Amiri Quran by Khaled Hosny and Noto Sans by Google, both under the SIL Open Font License 1.1. The licence texts are included in the app.", style = MaterialTheme.typography.bodyMedium, color = c.ink)
        }
    }
}

@Composable
private fun Notice(lines: List<String>) {
    val c = Haske.colors
    Text(
        lines.joinToString("\n"),
        fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp, color = c.muted,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).background(c.surface, RoundedCornerShape(8.dp)).padding(10.dp),
    )
}
