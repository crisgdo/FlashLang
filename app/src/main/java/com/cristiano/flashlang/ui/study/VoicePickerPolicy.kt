package com.cristiano.flashlang.ui.study

internal const val MAX_INITIAL_VOICES = 3

internal data class IndexedVoice<T>(
    val canonicalIndex: Int,
    val voice: T,
)

internal data class VoicePickerDisplay<T>(
    val collapsedVoices: List<IndexedVoice<T>>,
    val expandedOfflineVoices: List<IndexedVoice<T>>,
    val expandedOnlineVoices: List<IndexedVoice<T>>,
    val hiddenVoicesCount: Int,
)

internal fun <T> buildVoicePickerDisplay(
    canonicalVoices: List<T>,
    selectedVoiceName: String?,
    nameSelector: (T) -> String,
    isOnlineSelector: (T) -> Boolean,
    maxInitialVoices: Int = MAX_INITIAL_VOICES,
): VoicePickerDisplay<T> {
    val indexed = canonicalVoices.mapIndexed { index, voice -> IndexedVoice(index, voice) }
    val collapsedVoices = if (indexed.size <= maxInitialVoices) {
        indexed
    } else {
        val selectedIndex = indexed.indexOfFirst { nameSelector(it.voice) == selectedVoiceName }
        if (selectedIndex < 0 || selectedIndex < maxInitialVoices) {
            indexed.take(maxInitialVoices)
        } else {
            listOf(indexed[selectedIndex]) +
                indexed.filterIndexed { i, _ -> i != selectedIndex }.take(maxInitialVoices - 1)
        }
    }
    val expandedOfflineVoices = indexed.filter { !isOnlineSelector(it.voice) }
    val expandedOnlineVoices = indexed.filter { isOnlineSelector(it.voice) }
    val hiddenVoicesCount = (canonicalVoices.size - collapsedVoices.size).coerceAtLeast(0)
    return VoicePickerDisplay(
        collapsedVoices = collapsedVoices,
        expandedOfflineVoices = expandedOfflineVoices,
        expandedOnlineVoices = expandedOnlineVoices,
        hiddenVoicesCount = hiddenVoicesCount,
    )
}

internal fun formatVoiceExpandLabel(
    hiddenVoicesCount: Int,
    isExpanded: Boolean,
): String? {
    if (hiddenVoicesCount <= 0) return null
    if (isExpanded) return "Mostrar menos"
    return if (hiddenVoicesCount == 1) "+ 1 voz" else "+ $hiddenVoicesCount vozes"
}

internal fun formatCollapsedVoiceSubtitle(
    voiceName: String,
    quality: Int,
    isOnline: Boolean,
): String {
    val base = formatVoiceTechnicalSubtitle(voiceName, quality)
    return if (isOnline) "$base · Online" else base
}
