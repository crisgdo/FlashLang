package com.cristiano.flashlang.ui.study

import kotlin.math.roundToInt

internal const val SPEECH_RATE_MIN = 0.75f
internal const val SPEECH_RATE_MAX = 1.50f
internal const val SPEECH_RATE_STEP = 0.05f
internal const val DEFAULT_SPEECH_RATE = 1.0f
internal const val SPEECH_RATE_SLIDER_STEPS = 14

internal val SPEECH_RATE_ANCHORS: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f)

internal fun snapSpeechRate(value: Float): Float {
    if (!value.isFinite()) return DEFAULT_SPEECH_RATE
    val clamped = value.coerceIn(SPEECH_RATE_MIN, SPEECH_RATE_MAX)
    return (clamped * 20f).roundToInt() / 20f
}

internal fun formatSpeechRate(rate: Float): String {
    val hundredths = (snapSpeechRate(rate) * 100f).roundToInt()
    val whole = hundredths / 100
    val frac = hundredths % 100
    return if (frac % 10 == 0) {
        "$whole.${frac / 10}x"
    } else {
        "$whole.${frac.toString().padStart(2, '0')}x"
    }
}

internal fun isSpeechRateAnchor(rate: Float, anchor: Float): Boolean {
    val rateHundredths = (snapSpeechRate(rate) * 100f).roundToInt()
    val anchorHundredths = (snapSpeechRate(anchor) * 100f).roundToInt()
    return rateHundredths == anchorHundredths
}
