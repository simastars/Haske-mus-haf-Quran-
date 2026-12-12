package com.simastar.quran.ui

private const val ARABIC_ZERO = '٠'

/** Writes a number with Arabic-Indic digits, as printed in the Mushaf (12 becomes ١٢). */
fun arabicDigits(n: Int): String = n.toString().map { if (it in '0'..'9') ARABIC_ZERO + (it - '0') else it }.joinToString("")

/**
 * The end-of-ayah sign. U+06DD followed by Arabic-Indic digits is drawn by Amiri Quran
 * as the round ayah ornament with the number inside, as in the printed Mushaf.
 */
fun ayahMarker(n: Int): String = "\u06DD" + arabicDigits(n)

/** A short piece of [text] around [match], cut at spaces, with "…" where text was left out. Returns the piece and where the match sits in it. */
fun snippet(text: String, match: IntRange?, maxLength: Int = 170): Pair<String, IntRange?> {
    if (text.length <= maxLength || match == null) return text to match
    val room = (maxLength - (match.last - match.first + 1)).coerceAtLeast(20) / 2
    var start = (match.first - room).coerceAtLeast(0)
    var end = (match.last + 1 + room).coerceAtMost(text.length)
    if (start > 0) text.indexOf(' ', start).takeIf { it in start until match.first }?.let { start = it + 1 }
    if (end < text.length) text.lastIndexOf(' ', end).takeIf { it > match.last }?.let { end = it }
    val prefix = if (start > 0) "… " else ""
    val suffix = if (end < text.length) " …" else ""
    val piece = prefix + text.substring(start, end) + suffix
    val shift = prefix.length - start
    return piece to (match.first + shift)..(match.last + shift)
}
