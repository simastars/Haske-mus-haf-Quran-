package com.simastar.quran.ui.reader

import com.simastar.quran.data.MushafPage
import com.simastar.quran.data.QuranRepository
import com.simastar.quran.data.SourceText
import com.simastar.quran.data.TextSource

/** One Mushaf page with the text layers the reader asked for. */
data class PageContent(
    val page: MushafPage,
    /** Translation by [com.simastar.quran.data.Ayah.id]; empty when translation is off. */
    val translation: Map<Int, String>,
    /** Tafsir passages overlapping the page; empty when tafsir is off or has nothing here. */
    val tafsir: List<SourceText>,
)

suspend fun loadPageContent(repository: QuranRepository, page: Int, translation: TextSource?, tafsir: TextSource?): PageContent {
    val mushaf = repository.mushafPage(page)
    val ayahs = mushaf.ayahs
    val tr = translation?.let { src -> repository.sourceTexts(src.id, ayahs).associate { it.ayahFrom to it.text } }.orEmpty()
    val tf = tafsir?.let { repository.sourceTexts(it.id, ayahs) }.orEmpty()
    return PageContent(mushaf, tr, tf)
}
