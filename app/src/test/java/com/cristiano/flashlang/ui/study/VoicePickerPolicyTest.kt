package com.cristiano.flashlang.ui.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePickerPolicyTest {

    private fun sampleVoices(offlineCount: Int, onlineCount: Int): List<VoiceSortKey> {
        val offline = (1..offlineCount).map { i ->
            VoiceSortKey(
                name = "offline-$i",
                localeTag = "en-US",
                isNetworkConnectionRequired = false,
                quality = 400,
            )
        }
        val online = (1..onlineCount).map { i ->
            VoiceSortKey(
                name = "online-$i",
                localeTag = "en-US",
                isNetworkConnectionRequired = true,
                quality = 500,
            )
        }
        return offline + online
    }

    @Test
    fun totalVoicesAtMostThree_showsAllWithZeroHidden() {
        for (total in 0..3) {
            val voices = sampleVoices(offlineCount = total, onlineCount = 0)
            val display = buildVoicePickerDisplay(
                canonicalVoices = voices,
                selectedVoiceName = voices.lastOrNull()?.name,
                nameSelector = { it.name },
                isOnlineSelector = { it.isNetworkConnectionRequired },
            )
            assertEquals(total, display.collapsedVoices.size)
            assertEquals(voices.indices.toList(), display.collapsedVoices.map { it.canonicalIndex })
            assertEquals(0, display.hiddenVoicesCount)
            assertNull(formatVoiceExpandLabel(display.hiddenVoicesCount, isExpanded = false))
            assertNull(formatVoiceExpandLabel(display.hiddenVoicesCount, isExpanded = true))
        }
    }

    @Test
    fun collapsed_whenSelectedWithinFirstThree_preservesOriginalOrder() {
        val voices = sampleVoices(offlineCount = 7, onlineCount = 3)
        val candidates = listOf(null, "offline-1", "offline-2", "offline-3")

        candidates.forEach { selected ->
            val display = buildVoicePickerDisplay(
                canonicalVoices = voices,
                selectedVoiceName = selected,
                nameSelector = { it.name },
                isOnlineSelector = { it.isNetworkConnectionRequired },
            )
            assertEquals(listOf(0, 1, 2), display.collapsedVoices.map { it.canonicalIndex })
            assertEquals(listOf("offline-1", "offline-2", "offline-3"), display.collapsedVoices.map { it.voice.name })
            assertEquals(7, display.hiddenVoicesCount)
        }
    }

    @Test
    fun collapsed_whenSelectedOutsideFirstThree_includesSelectedWithoutDuplicates() {
        val voices = sampleVoices(offlineCount = 7, onlineCount = 3)

        // 6th offline voice (index 5)
        val offlineDisplay = buildVoicePickerDisplay(
            canonicalVoices = voices,
            selectedVoiceName = "offline-6",
            nameSelector = { it.name },
            isOnlineSelector = { it.isNetworkConnectionRequired },
        )
        assertEquals(3, offlineDisplay.collapsedVoices.size)
        assertEquals(listOf(5, 0, 1), offlineDisplay.collapsedVoices.map { it.canonicalIndex })
        assertEquals(3, offlineDisplay.collapsedVoices.map { it.voice.name }.toSet().size)
        assertEquals(7, offlineDisplay.hiddenVoicesCount)

        // 2nd online voice (index 8)
        val onlineDisplay = buildVoicePickerDisplay(
            canonicalVoices = voices,
            selectedVoiceName = "online-2",
            nameSelector = { it.name },
            isOnlineSelector = { it.isNetworkConnectionRequired },
        )
        assertEquals(3, onlineDisplay.collapsedVoices.size)
        assertEquals(listOf(8, 0, 1), onlineDisplay.collapsedVoices.map { it.canonicalIndex })
        assertEquals(3, onlineDisplay.collapsedVoices.map { it.voice.name }.toSet().size)
        assertEquals(7, onlineDisplay.hiddenVoicesCount)

        // Subtitle marks Online only for network voices
        assertEquals(
            "offline-6 · Qualidade alta",
            formatCollapsedVoiceSubtitle("offline-6", 400, isOnline = false),
        )
        assertEquals(
            "online-2 · Qualidade muito alta · Online",
            formatCollapsedVoiceSubtitle("online-2", 500, isOnline = true),
        )
    }

    @Test
    fun expanded_whenSelectedOutsideFirstThree_restoresExactCanonicalPositions() {
        val voices = sampleVoices(offlineCount = 7, onlineCount = 3)
        val selectedNames = listOf("offline-6", "online-2")

        selectedNames.forEach { selectedName ->
            val display = buildVoicePickerDisplay(
                canonicalVoices = voices,
                selectedVoiceName = selectedName,
                nameSelector = { it.name },
                isOnlineSelector = { it.isNetworkConnectionRequired },
            )

            assertEquals((0..6).toList(), display.expandedOfflineVoices.map { it.canonicalIndex })
            assertEquals((7..9).toList(), display.expandedOnlineVoices.map { it.canonicalIndex })

            val allExpanded = display.expandedOfflineVoices + display.expandedOnlineVoices
            assertEquals(voices.size, allExpanded.size)
            assertEquals(voices.map { it.name }, allExpanded.map { it.voice.name })
            assertEquals(voices.size, allExpanded.map { it.voice.name }.toSet().size)

            val originalIndex = voices.indexOfFirst { it.name == selectedName }
            assertTrue(originalIndex >= 3)
            assertEquals(selectedName, allExpanded[originalIndex].voice.name)
            assertEquals(originalIndex, allExpanded[originalIndex].canonicalIndex)
        }
    }

    @Test
    fun expandLabel_handlesSingularPluralAndCollapse() {
        assertNull(formatVoiceExpandLabel(0, isExpanded = false))
        assertNull(formatVoiceExpandLabel(-2, isExpanded = false))
        assertEquals("+ 1 voz", formatVoiceExpandLabel(1, isExpanded = false))
        assertEquals("+ 14 vozes", formatVoiceExpandLabel(14, isExpanded = false))
        assertEquals("Mostrar menos", formatVoiceExpandLabel(1, isExpanded = true))
        assertEquals("Mostrar menos", formatVoiceExpandLabel(14, isExpanded = true))
    }
}
