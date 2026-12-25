package com.cristiano.flashlang.ui.study

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceOrderingTest {

    @Test
    fun sortVoicesDeterministically_isStableAcrossDifferentInputOrders() {
        val voiceA = VoiceSortKey("en-us-x-sfg-local", "en-US", isNetworkConnectionRequired = false, quality = 400)
        val voiceB = VoiceSortKey("en-us-x-tpd-local", "en-US", isNetworkConnectionRequired = false, quality = 400)
        val voiceC = VoiceSortKey("en-us-x-iom-local", "en-US", isNetworkConnectionRequired = false, quality = 300)
        val voiceD = VoiceSortKey("en-us-x-sfg-network", "en-US", isNetworkConnectionRequired = true, quality = 500)

        val ordered1 = sortVoicesDeterministically(listOf(voiceD, voiceB, voiceC, voiceA)) { it }
        val ordered2 = sortVoicesDeterministically(linkedSetOf(voiceC, voiceA, voiceD, voiceB)) { it }
        val ordered3 = sortVoicesDeterministically(listOf(voiceA, voiceD, voiceB, voiceC)) { it }

        val expected = listOf(voiceA, voiceB, voiceC, voiceD)
        assertEquals(expected, ordered1)
        assertEquals(expected, ordered2)
        assertEquals(expected, ordered3)
    }

    @Test
    fun sortVoicesDeterministically_ordersByOfflineQualityLocaleAndName() {
        val onlineHigh = VoiceSortKey("alpha-online", "en-US", isNetworkConnectionRequired = true, quality = 500)
        val offlineLow = VoiceSortKey("alpha-offline-low", "en-US", isNetworkConnectionRequired = false, quality = 200)
        val offlineHighEs = VoiceSortKey("zulu-es", "es-ES", isNetworkConnectionRequired = false, quality = 400)
        val offlineHighEnUpper = VoiceSortKey("Bravo-en", "en-US", isNetworkConnectionRequired = false, quality = 400)
        val offlineHighEnLower = VoiceSortKey("bravo-en", "en-US", isNetworkConnectionRequired = false, quality = 400)
        val offlineHighEnAlpha = VoiceSortKey("alpha-en", "en-US", isNetworkConnectionRequired = false, quality = 400)

        val sorted = sortVoicesDeterministically(
            listOf(onlineHigh, offlineLow, offlineHighEs, offlineHighEnLower, offlineHighEnAlpha, offlineHighEnUpper),
        ) { it }

        assertEquals(
            listOf(
                offlineHighEnAlpha,
                offlineHighEnUpper,
                offlineHighEnLower,
                offlineHighEs,
                offlineLow,
                onlineHigh,
            ),
            sorted,
        )
    }

    @Test
    fun selectingVoiceTwenty_doesNotChangeOrderOrNumbering() {
        val voices = (1..25).map { number ->
            val padded = number.toString().padStart(2, '0')
            VoiceSortKey(
                name = "en-us-voice-$padded",
                localeTag = "en-US",
                isNetworkConnectionRequired = number > 15,
                quality = if (number <= 15) 400 else 500,
            )
        }

        val sortedBeforeSelection = sortVoicesDeterministically(voices.reversed()) { it }
        val sortedNames = sortedBeforeSelection.map { it.name }
        val voiceTwenty = sortedBeforeSelection[19]

        val selections = listOf(null, sortedBeforeSelection.first().name, voiceTwenty.name)
        selections.forEach { _ ->
            val currentList = sortVoicesDeterministically(voices) { it }
            assertEquals(sortedNames, currentList.map { it.name })
            assertEquals(voiceTwenty.name, currentList[19].name)
            assertEquals("Voz 1", formatVoiceOptionTitle(0))
            assertEquals("Voz 20", formatVoiceOptionTitle(19))
        }

        assertEquals(
            "Padrão",
            formatSelectedVoiceLabel(sortedBeforeSelection, null, { it.name }, { it.isNetworkConnectionRequired }),
        )
        assertEquals(
            "Padrão",
            formatSelectedVoiceLabel(
                sortedBeforeSelection,
                "voice-inexistente",
                { it.name },
                { it.isNetworkConnectionRequired },
            ),
        )
        assertEquals(
            "Voz 1",
            formatSelectedVoiceLabel(
                sortedBeforeSelection,
                sortedBeforeSelection.first().name,
                { it.name },
                { it.isNetworkConnectionRequired },
            ),
        )
        assertEquals(
            "Voz 20 (online)",
            formatSelectedVoiceLabel(
                sortedBeforeSelection,
                voiceTwenty.name,
                { it.name },
                { it.isNetworkConnectionRequired },
            ),
        )
    }
}
