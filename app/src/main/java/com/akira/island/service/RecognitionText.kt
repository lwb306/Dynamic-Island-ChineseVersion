package com.akira.island.service

import java.text.Normalizer

/** Normalize full-width digits and punctuation before interpreting external labels. */
private val directionMarks = Regex("[\u200B\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]")
internal fun normalizeRecognitionText(text: CharSequence): String {
    val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
    // Numeric status chips can include bidi isolation marks. Keep emoji joiners intact.
    return if (directionMarks.containsMatchIn(normalized)) normalized.replace(directionMarks, "") else normalized
}
