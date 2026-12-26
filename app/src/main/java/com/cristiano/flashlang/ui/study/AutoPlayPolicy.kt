package com.cristiano.flashlang.ui.study

import com.cristiano.flashlang.data.importer.ClozeText

internal fun resolveAutoPlayText(
    autoPlayAudio: Boolean,
    studyMode: StudyMode,
    cardFormat: String,
    isFlipped: Boolean,
    term: String,
    example: String,
): String? {
    if (!autoPlayAudio) return null
    if (cardFormat == "cloze") {
        return if (isFlipped) {
            ClozeText.fillFirstGap(example, term).takeIf { it.isNotBlank() }
        } else {
            null
        }
    }
    return when (studyMode) {
        StudyMode.STANDARD, StudyMode.PRONUNCIATION ->
            if (!isFlipped) term.takeIf { it.isNotBlank() } else null
        StudyMode.INVERTED ->
            if (isFlipped) term.takeIf { it.isNotBlank() } else null
    }
}
