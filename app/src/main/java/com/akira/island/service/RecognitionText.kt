package com.akira.island.service

import java.text.Normalizer

/** Normalize full-width digits and punctuation before interpreting external labels. */
internal fun normalizeRecognitionText(text: CharSequence): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
