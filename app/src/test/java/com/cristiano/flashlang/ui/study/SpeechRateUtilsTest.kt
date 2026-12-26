package com.cristiano.flashlang.ui.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechRateUtilsTest {

    @Test
    fun `snapSpeechRate preserves all 16 discrete values from 0_75 to 1_50`() {
        val expectedHundredths = (75..150 step 5).toList()
        assertEquals(16, expectedHundredths.size)

        expectedHundredths.forEach { hundredths ->
            val input = hundredths / 100f
            val snapped = snapSpeechRate(input)
            assertEquals(input, snapped, 0.0001f)
        }
    }

    @Test
    fun `snapSpeechRate rounds intermediate floats to nearest 0_05 step`() {
        assertEquals(0.75f, snapSpeechRate(0.77f), 0.0001f)
        assertEquals(0.80f, snapSpeechRate(0.78f), 0.0001f)
        assertEquals(1.10f, snapSpeechRate(1.124f), 0.0001f)
        assertEquals(1.15f, snapSpeechRate(1.126f), 0.0001f)
        assertEquals(1.45f, snapSpeechRate(1.47f), 0.0001f)
        assertEquals(1.50f, snapSpeechRate(1.48f), 0.0001f)
    }

    @Test
    fun `snapSpeechRate clamps legacy out of range and non finite values`() {
        assertEquals(0.75f, snapSpeechRate(0.5f), 0.0001f)
        assertEquals(0.75f, snapSpeechRate(0.0f), 0.0001f)
        assertEquals(0.75f, snapSpeechRate(-1.0f), 0.0001f)
        assertEquals(1.50f, snapSpeechRate(2.0f), 0.0001f)
        assertEquals(1.0f, snapSpeechRate(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(1.0f, snapSpeechRate(Float.NEGATIVE_INFINITY), 0.0001f)
        assertEquals(1.0f, snapSpeechRate(Float.NaN), 0.0001f)
    }

    @Test
    fun `formatSpeechRate uses one decimal when trailing zero and two otherwise`() {
        val expected = mapOf(
            0.75f to "0.75x",
            0.80f to "0.8x",
            0.85f to "0.85x",
            0.90f to "0.9x",
            0.95f to "0.95x",
            1.00f to "1.0x",
            1.05f to "1.05x",
            1.10f to "1.1x",
            1.15f to "1.15x",
            1.20f to "1.2x",
            1.25f to "1.25x",
            1.30f to "1.3x",
            1.35f to "1.35x",
            1.40f to "1.4x",
            1.45f to "1.45x",
            1.50f to "1.5x",
        )
        expected.forEach { (rate, formatted) ->
            assertEquals("Failed for $rate", formatted, formatSpeechRate(rate))
        }
    }

    @Test
    fun `anchors contain only the 4 visible values and match strictly`() {
        assertEquals(listOf(0.75f, 1.0f, 1.25f, 1.5f), SPEECH_RATE_ANCHORS)
        assertEquals(14, SPEECH_RATE_SLIDER_STEPS)

        assertTrue(isSpeechRateAnchor(0.75f, 0.75f))
        assertTrue(isSpeechRateAnchor(1.00f, 1.0f))
        assertTrue(isSpeechRateAnchor(1.25f, 1.25f))
        assertTrue(isSpeechRateAnchor(1.50f, 1.5f))

        assertFalse(isSpeechRateAnchor(0.80f, 0.75f))
        assertFalse(isSpeechRateAnchor(0.95f, 1.0f))
        assertFalse(isSpeechRateAnchor(1.05f, 1.0f))
        assertFalse(isSpeechRateAnchor(1.30f, 1.25f))
        assertFalse(isSpeechRateAnchor(1.45f, 1.5f))
    }
}
