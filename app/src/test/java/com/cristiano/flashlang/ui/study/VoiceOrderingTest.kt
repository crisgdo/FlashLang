package com.cristiano.flashlang.ui.study

import com.cristiano.flashlang.data.model.Card
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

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

    @Test
    fun formatVoiceMetadata_displaysRealLocaleQualityAndSummary() {
        assertEquals("Inglês (EUA) · Voz 14", formatVoiceDisplayTitle("en-US", 13))
        assertEquals("Espanhol (Espanha) · Voz 2", formatVoiceDisplayTitle("es-ES", 1))
        assertEquals("en-us-x-tpc-local · Qualidade muito alta", formatVoiceTechnicalSubtitle("en-us-x-tpc-local", 500))
        assertEquals("en-us-x-tpc-local · Qualidade alta", formatVoiceTechnicalSubtitle("en-us-x-tpc-local", 400))
        assertEquals("en-us-x-sfg-local · Qualidade padrão", formatVoiceTechnicalSubtitle("en-us-x-sfg-local", 300))
        assertEquals("en-us-x-old-local · Qualidade básica", formatVoiceTechnicalSubtitle("en-us-x-old-local", 200))
        assertEquals("en-us-x-raw-local", formatVoiceTechnicalSubtitle("en-us-x-raw-local", 0))

        val voices = listOf(
            VoiceSortKey("v1", "en-US", isNetworkConnectionRequired = false, quality = 400),
            VoiceSortKey("v2", "es-ES", isNetworkConnectionRequired = true, quality = 500),
        )
        assertEquals(
            "en-US · Voz 1",
            formatVoiceOptionSummary(voices, "v1", { it.name }, { it.localeTag }),
        )
        assertEquals(
            "es-ES · Voz 2",
            formatVoiceOptionSummary(voices, "v2", { it.name }, { it.localeTag }),
        )
        assertEquals(
            "Padrão",
            formatVoiceOptionSummary(voices, null, { it.name }, { it.localeTag }),
        )
    }

    @Test
    fun reorderRemainingCards_shufflesOnlyRemainingQueueAndRestoresCanonicalOrder() {
        val deckCards = (1L..5L).map { id ->
            Card(
                id = id,
                deckId = 10L,
                term = "term-$id",
                type = "word",
                termTranslation = "trad-$id",
                example = "Example $id",
                exampleTranslation = "Exemplo $id",
            )
        }
        val canonicalIds = deckCards.map { it.id }

        val shuffled = reorderRemainingCards(
            cards = deckCards,
            currentIndex = 1,
            canonicalOrderIds = canonicalIds,
            shuffle = true,
            random = Random(42),
        )
        // Mantém card 1 e card ativo 2 intactos
        assertEquals(listOf(1L, 2L), shuffled.take(2).map { it.id })
        // Fila restante foi embaralhada sem perder nem duplicar IDs
        assertNotEquals(listOf(3L, 4L, 5L), shuffled.drop(2).map { it.id })
        assertEquals(setOf(3L, 4L, 5L), shuffled.drop(2).map { it.id }.toSet())

        val restored = reorderRemainingCards(
            cards = shuffled,
            currentIndex = 1,
            canonicalOrderIds = canonicalIds,
            shuffle = false,
        )
        assertEquals(canonicalIds, restored.map { it.id })
    }
}
