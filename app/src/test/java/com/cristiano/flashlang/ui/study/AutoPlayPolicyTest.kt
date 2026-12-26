package com.cristiano.flashlang.ui.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoPlayPolicyTest {

    @Test
    fun `returns null when autoPlayAudio is disabled for all modes and formats`() {
        for (mode in StudyMode.entries) {
            for (format in listOf("basic", "cloze")) {
                for (isFlipped in listOf(false, true)) {
                    assertNull(
                        resolveAutoPlayText(
                            autoPlayAudio = false,
                            studyMode = mode,
                            cardFormat = format,
                            isFlipped = isFlipped,
                            term = "make a decision",
                            example = "She ___ a decision.",
                        ),
                    )
                }
            }
        }
    }

    @Test
    fun `basic card in standard mode plays term on front only`() {
        assertEquals(
            "resilient",
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.STANDARD,
                cardFormat = "basic",
                isFlipped = false,
                term = "resilient",
                example = "She is resilient.",
            ),
        )
        assertNull(
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.STANDARD,
                cardFormat = "basic",
                isFlipped = true,
                term = "resilient",
                example = "She is resilient.",
            ),
        )
    }

    @Test
    fun `basic card in pronunciation mode plays term on front only`() {
        assertEquals(
            "through",
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.PRONUNCIATION,
                cardFormat = "basic",
                isFlipped = false,
                term = "through",
                example = "Walk through the park.",
            ),
        )
        assertNull(
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.PRONUNCIATION,
                cardFormat = "basic",
                isFlipped = true,
                term = "through",
                example = "Walk through the park.",
            ),
        )
    }

    @Test
    fun `basic card in inverted mode plays term on back only`() {
        assertNull(
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.INVERTED,
                cardFormat = "basic",
                isFlipped = false,
                term = "resilient",
                example = "She is resilient.",
            ),
        )
        assertEquals(
            "resilient",
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.INVERTED,
                cardFormat = "basic",
                isFlipped = true,
                term = "resilient",
                example = "She is resilient.",
            ),
        )
    }

    @Test
    fun `cloze card never plays on front and plays filled sentence on back in all modes`() {
        for (mode in StudyMode.entries) {
            assertNull(
                resolveAutoPlayText(
                    autoPlayAudio = true,
                    studyMode = mode,
                    cardFormat = "cloze",
                    isFlipped = false,
                    term = "made",
                    example = "She ___ a decision.",
                ),
            )
            assertEquals(
                "She made a decision.",
                resolveAutoPlayText(
                    autoPlayAudio = true,
                    studyMode = mode,
                    cardFormat = "cloze",
                    isFlipped = true,
                    term = "made",
                    example = "She ___ a decision.",
                ),
            )
        }
    }

    @Test
    fun `returns null when target text is blank`() {
        assertNull(
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.STANDARD,
                cardFormat = "basic",
                isFlipped = false,
                term = "   ",
                example = "Example.",
            ),
        )
        assertNull(
            resolveAutoPlayText(
                autoPlayAudio = true,
                studyMode = StudyMode.STANDARD,
                cardFormat = "cloze",
                isFlipped = true,
                term = "",
                example = "   ",
            ),
        )
    }
}
