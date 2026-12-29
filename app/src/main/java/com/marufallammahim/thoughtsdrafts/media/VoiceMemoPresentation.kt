package com.marufallammahim.thoughtsdrafts.media

import kotlin.math.sqrt

/** Pure, device-independent voice meter normalization and attachment labels. */
fun normalizeVoiceLevel(rawAmplitude: Int): Float {
    if (rawAmplitude <= 350) return 0.06f
    return sqrt(((rawAmplitude - 350).coerceAtLeast(0)) / 12000f).coerceIn(0.06f, 1f)
}

fun friendlyVoiceMemoLabel(index: Int, total: Int): String =
    if (total <= 1) "Voice memo" else "Voice memo ${index + 1}"
