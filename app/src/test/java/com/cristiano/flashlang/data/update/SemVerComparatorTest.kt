package com.cristiano.flashlang.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerComparatorTest {

    @Test
    fun parse_handlesPrefixTwoSegmentsAndBuildMetadata() {
        assertEquals(SemVer(1, 0, 0), SemVerComparator.parse("1.0"))
        assertEquals(SemVer(1, 0, 0), SemVerComparator.parse("v1.0.0"))
        assertEquals(SemVer(2, 3, 1), SemVerComparator.parse(" V2.3.1+build.42 "))
        assertEquals(SemVer(1, 2, 0, listOf("beta", "1")), SemVerComparator.parse("v1.2.0-beta.1+exp.sha"))
        assertNull(SemVerComparator.parse(""))
        assertNull(SemVerComparator.parse("invalid"))
        assertNull(SemVerComparator.parse("1"))
        assertNull(SemVerComparator.parse("1.2.3.4"))
    }

    @Test
    fun compare_handlesNumericSegmentsCorrectly() {
        assertEquals(0, SemVerComparator.compare("1.0", "1.0.0"))
        assertEquals(0, SemVerComparator.compare("v1.2.0", "1.2"))
        assertTrue(SemVerComparator.compare("1.1.0", "1.0") > 0)
        assertTrue(SemVerComparator.compare("1.0.10", "1.0.2") > 0)
        assertTrue(SemVerComparator.compare("v2.0.0", "1.9.9") > 0)
        assertTrue(SemVerComparator.compare("1.0.2", "1.0.10") < 0)
    }

    @Test
    fun compare_handlesPreReleaseVersionsSafely() {
        assertTrue(SemVerComparator.isNewer("1.1.0", "1.1.0-rc.1"))
        assertTrue(SemVerComparator.isNewer("1.1.0-rc.1", "1.1.0-beta.2"))
        assertTrue(SemVerComparator.isNewer("1.1.0-beta.2", "1.1.0-beta.1"))
        assertTrue(SemVerComparator.isNewer("1.1.0-beta.1", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("1.0.0-alpha.1", "1.0.0"))
    }

    @Test
    fun isNewer_returnsFalseForInvalidInputsOrEqualVersions() {
        assertFalse(SemVerComparator.isNewer("1.0.0", "1.0"))
        assertFalse(SemVerComparator.isNewer("v1.0", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("abc", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("1.2.0", "invalid"))
    }
}
