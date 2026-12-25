package com.cristiano.flashlang.ui.study

enum class StudyMode(val storedValue: String) {
    STANDARD("standard"),
    INVERTED("inverted"),
    PRONUNCIATION("pronunciation");

    companion object {
        fun fromStoredValue(value: String?): StudyMode =
            entries.firstOrNull { it.storedValue == value } ?: STANDARD
    }
}

interface StudyPreferenceStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

/** Per-deck study preferences, kept independent of the Room schema. */
class DeckStudyPreferences(private val store: StudyPreferenceStore) {
    fun getMode(deckId: Long): StudyMode = StudyMode.fromStoredValue(store.getString(modeKey(deckId)))

    fun setMode(deckId: Long, mode: StudyMode) {
        store.putString(modeKey(deckId), mode.storedValue)
    }

    fun isInvertedMode(deckId: Long): Boolean = getMode(deckId) == StudyMode.INVERTED

    fun isAutoplayEnabled(deckId: Long): Boolean = store.getString(autoplayKey(deckId)) != "false"

    fun setAutoplayEnabled(deckId: Long, enabled: Boolean) {
        store.putString(autoplayKey(deckId), enabled.toString())
    }

    private fun modeKey(deckId: Long) = "study_mode_$deckId"
    private fun autoplayKey(deckId: Long) = "study_autoplay_$deckId"
}

fun pronunciationSlowRate(selectedRate: Float): Float = selectedRate * 0.6f

fun isStudyModeAvailable(mode: StudyMode, cardFormat: String?): Boolean =
    mode == StudyMode.STANDARD || cardFormat != "cloze"

fun isStudyModeOptionSelected(
    savedMode: StudyMode,
    optionMode: StudyMode,
    cardFormat: String?,
): Boolean = savedMode == optionMode && isStudyModeAvailable(optionMode, cardFormat)

fun shouldRenderInvertedCard(isInvertedMode: Boolean, cardFormat: String): Boolean =
    isInvertedMode && isStudyModeAvailable(StudyMode.INVERTED, cardFormat)

fun shouldAutoplayOnFront(
    studyMode: StudyMode,
    autoplayEnabled: Boolean,
    cardFormat: String,
    isFlipped: Boolean,
): Boolean = autoplayEnabled &&
    studyMode == StudyMode.PRONUNCIATION &&
    isStudyModeAvailable(studyMode, cardFormat) &&
    cardFormat == "basic" &&
    !isFlipped

fun shouldAutoplayOnBack(
    studyMode: StudyMode,
    autoplayEnabled: Boolean,
    cardFormat: String,
    isFlipped: Boolean,
): Boolean = autoplayEnabled &&
    studyMode == StudyMode.PRONUNCIATION &&
    isStudyModeAvailable(studyMode, cardFormat) &&
    cardFormat == "cloze" &&
    isFlipped
