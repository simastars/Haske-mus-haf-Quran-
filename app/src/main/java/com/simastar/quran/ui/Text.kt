package com.simastar.quran.ui

private const val ARABIC_ZERO = '٠'

/** Writes a number with Arabic-Indic digits, as printed in the Mushaf (12 becomes ١٢). */
fun arabicDigits(n: Int): String = n.toString().map { if (it in '0'..'9') ARABIC_ZERO + (it - '0') else it }.joinToString("")

/**
 * The end-of-ayah sign. U+06DD followed by Arabic-Indic digits is drawn by Amiri Quran
 * as the round ayah ornament with the number inside, as in the printed Mushaf.
 */
fun ayahMarker(n: Int): String = "\u06DD" + arabicDigits(n)
