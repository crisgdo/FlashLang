package com.cristiano.flashlang.ui.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyPreferencesTest {
    @Test
    fun storesModeAndAutoplayIndependentlyForEachDeck() {
        val store = FakeStudyPreferenceStore()
        val preferences = DeckStudyPreferences(store)

        assertEquals(StudyMode.STANDARD, preferences.getMode(10))
        assertTrue(preferences.isAutoplayEnabled(10))
        preferences.setMode(10, StudyMode.PRONUNCIATION)
        preferences.setAutoplayEnabled(10, false)

        assertEquals(StudyMode.PRONUNCIATION, preferences.getMode(10))
        assertFalse(preferences.isAutoplayEnabled(10))
        assertEquals(StudyMode.STANDARD, preferences.getMode(11))
        assertTrue(preferences.isAutoplayEnabled(11))

        preferences.setMode(11, StudyMode.INVERTED)
        assertEquals(StudyMode.INVERTED, preferences.getMode(11))
    }

    @Test
    fun reducedRateIsSixtyPercentOfChosenRateWithoutChangingIt() {
        val chosenRates = listOf(0.75f, 1f, 1.25f)
        val reducedRates = chosenRates.map(::pronunciationSlowRate)

        assertEquals(0.45f, reducedRates[0], 0.0001f)
        assertEquals(0.6f, reducedRates[1], 0.0001f)
        assertEquals(0.75f, reducedRates[2], 0.0001f)
        assertEquals(listOf(0.75f, 1f, 1.25f), chosenRates)
    }

    @Test
    fun persistsInvertedModeAcrossPreferencesInstances() {
        val store = FakeStudyPreferenceStore()
        val initialPrefs = DeckStudyPreferences(store)

        assertFalse(initialPrefs.isInvertedMode(42))
        assertFalse(initialPrefs.isInvertedMode(99))

        initialPrefs.setMode(42, StudyMode.INVERTED)
        assertTrue(initialPrefs.isInvertedMode(42))
        assertFalse(initialPrefs.isInvertedMode(99))

        val reloadedPrefs = DeckStudyPreferences(store)
        assertTrue(reloadedPrefs.isInvertedMode(42))
        assertEquals(StudyMode.INVERTED, reloadedPrefs.getMode(42))
        assertFalse(reloadedPrefs.isInvertedMode(99))

        reloadedPrefs.setMode(42, StudyMode.STANDARD)
        assertFalse(reloadedPrefs.isInvertedMode(42))

        reloadedPrefs.setMode(42, StudyMode.PRONUNCIATION)
        assertFalse(reloadedPrefs.isInvertedMode(42))
    }

    @Test
    fun invertedModeAppliesOnlyToBasicCardsAndLeavesClozeUnchanged() {
        assertTrue(shouldRenderInvertedCard(isInvertedMode = true, cardFormat = "basic"))
        assertFalse(shouldRenderInvertedCard(isInvertedMode = false, cardFormat = "basic"))
        assertFalse(shouldRenderInvertedCard(isInvertedMode = true, cardFormat = "cloze"))
        assertFalse(shouldRenderInvertedCard(isInvertedMode = false, cardFormat = "cloze"))
    }

    @Test
    fun autoplayOnFrontIsDisabledInInvertedMode() {
        assertFalse(
            shouldAutoplayOnFront(
                studyMode = StudyMode.INVERTED,
                autoplayEnabled = true,
                cardFormat = "basic",
                isFlipped = false,
            ),
        )
        assertFalse(
            shouldAutoplayOnFront(
                studyMode = StudyMode.INVERTED,
                autoplayEnabled = true,
                cardFormat = "cloze",
                isFlipped = false,
            ),
        )
        assertTrue(
            shouldAutoplayOnFront(
                studyMode = StudyMode.PRONUNCIATION,
                autoplayEnabled = true,
                cardFormat = "basic",
                isFlipped = false,
            ),
        )
        assertFalse(
            shouldAutoplayOnFront(
                studyMode = StudyMode.PRONUNCIATION,
                autoplayEnabled = true,
                cardFormat = "basic",
                isFlipped = true,
            ),
        )
        assertFalse(
            shouldAutoplayOnBack(
                studyMode = StudyMode.PRONUNCIATION,
                autoplayEnabled = true,
                cardFormat = "cloze",
                isFlipped = true,
            ),
        )
        assertFalse(
            shouldAutoplayOnBack(
                studyMode = StudyMode.INVERTED,
                autoplayEnabled = true,
                cardFormat = "cloze",
                isFlipped = true,
            ),
        )
    }

    @Test
    fun clozeCardDisablesInvertedAndPronunciationWithoutResettingPersistedPreferences() {
        assertTrue(isStudyModeAvailable(StudyMode.STANDARD, "cloze"))
        assertFalse(isStudyModeAvailable(StudyMode.INVERTED, "cloze"))
        assertFalse(isStudyModeAvailable(StudyMode.PRONUNCIATION, "cloze"))

        StudyMode.entries.forEach { mode ->
            assertTrue(isStudyModeAvailable(mode, "basic"))
            assertTrue(isStudyModeAvailable(mode, null))
        }

        val store = FakeStudyPreferenceStore()
        val prefs = DeckStudyPreferences(store)
        prefs.setMode(77, StudyMode.INVERTED)
        prefs.setMode(78, StudyMode.PRONUNCIATION)

        // While viewing a cloze card, STANDARD stays selectable; INVERTED and PRONUNCIATION appear unchecked/disabled
        assertTrue(isStudyModeOptionSelected(StudyMode.STANDARD, StudyMode.STANDARD, "cloze"))
        assertFalse(isStudyModeOptionSelected(prefs.getMode(77), StudyMode.INVERTED, "cloze"))
        assertFalse(isStudyModeOptionSelected(prefs.getMode(78), StudyMode.PRONUNCIATION, "cloze"))
        assertFalse(shouldRenderInvertedCard(prefs.isInvertedMode(77), "cloze"))
        assertFalse(
            shouldAutoplayOnFront(
                studyMode = prefs.getMode(78),
                autoplayEnabled = true,
                cardFormat = "cloze",
                isFlipped = false,
            ),
        )
        assertFalse(
            shouldAutoplayOnBack(
                studyMode = prefs.getMode(78),
                autoplayEnabled = true,
                cardFormat = "cloze",
                isFlipped = true,
            ),
        )

        // Persisted preferences remain completely untouched
        val reloadedPrefs = DeckStudyPreferences(store)
        assertTrue(reloadedPrefs.isInvertedMode(77))
        assertEquals(StudyMode.INVERTED, reloadedPrefs.getMode(77))
        assertEquals(StudyMode.PRONUNCIATION, reloadedPrefs.getMode(78))

        // Returning to a basic card restores both modes automatically
        assertTrue(isStudyModeOptionSelected(reloadedPrefs.getMode(77), StudyMode.INVERTED, "basic"))
        assertTrue(shouldRenderInvertedCard(reloadedPrefs.isInvertedMode(77), "basic"))
        assertTrue(isStudyModeOptionSelected(reloadedPrefs.getMode(78), StudyMode.PRONUNCIATION, "basic"))
        assertTrue(
            shouldAutoplayOnFront(
                studyMode = reloadedPrefs.getMode(78),
                autoplayEnabled = true,
                cardFormat = "basic",
                isFlipped = false,
            ),
        )
    }

    private class FakeStudyPreferenceStore : StudyPreferenceStore {
        private val values = mutableMapOf<String, String>()
        override fun getString(key: String): String? = values[key]
        override fun putString(key: String, value: String) { values[key] = value }
    }
}
