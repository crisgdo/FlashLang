package com.cristiano.flashlang.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePreferencesTest {

    private class InMemoryUpdateStore : UpdatePreferencesStore {
        val booleans = mutableMapOf<String, Boolean>()
        val longs = mutableMapOf<String, Long>()
        val strings = mutableMapOf<String, String>()

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
        override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
        override fun getLong(key: String, defaultValue: Long): Long = longs[key] ?: defaultValue
        override fun putLong(key: String, value: Long) { longs[key] = value }
        override fun getString(key: String): String? = strings[key]
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun remove(key: String) {
            booleans.remove(key)
            longs.remove(key)
            strings.remove(key)
        }
    }

    @Test
    fun defaultsAndForegroundCooldown_behaveCorrectly() {
        val prefs = UpdatePreferences(InMemoryUpdateStore())
        val baseTime = 1_000_000L

        assertTrue(prefs.autoCheckEnabled)
        assertTrue(prefs.shouldRunForegroundAutoCheck(baseTime))

        prefs.lastCheckAtMillis = baseTime
        assertFalse(prefs.shouldRunForegroundAutoCheck(baseTime + UpdatePreferences.CHECK_COOLDOWN_MILLIS - 1L))
        assertTrue(prefs.shouldRunForegroundAutoCheck(baseTime + UpdatePreferences.CHECK_COOLDOWN_MILLIS))

        prefs.autoCheckEnabled = false
        assertFalse(prefs.shouldRunForegroundAutoCheck(baseTime + UpdatePreferences.CHECK_COOLDOWN_MILLIS * 2))
    }

    @Test
    fun ignoredAndNotifiedVersion_preventDuplicateNotifications() {
        val prefs = UpdatePreferences(InMemoryUpdateStore())

        assertTrue(prefs.shouldNotifyForVersion("1.2.0", "1.0"))
        assertFalse(prefs.shouldNotifyForVersion("1.0.0", "1.0"))

        prefs.lastNotifiedVersion = "v1.2.0"
        assertFalse(prefs.shouldNotifyForVersion("1.2.0", "1.0"))
        assertTrue(prefs.shouldNotifyForVersion("1.2.1", "1.0"))

        prefs.ignoredVersion = "v1.2.1"
        assertTrue(prefs.isVersionIgnored("1.2.1"))
        assertFalse(prefs.shouldNotifyForVersion("1.2.1", "1.0"))
        assertTrue(prefs.shouldNotifyForVersion("1.3.0", "1.0"))

        prefs.autoCheckEnabled = false
        assertFalse(prefs.shouldNotifyForVersion("1.3.0", "1.0"))
    }

    @Test
    fun shouldDeleteCachedApk_preservesRecentNewerApkAndCleansStaleOrInstalled() {
        val oneHour = 60L * 60L * 1000L
        val sixHours = APK_CACHE_MAX_AGE_MILLIS

        // APK recente de versão mais nova é mantido (ex.: reinício ao conceder permissão)
        assertFalse(
            shouldDeleteCachedApk(
                fileAgeMillis = oneHour,
                currentVersion = "1.0.0",
                cachedReleaseVersion = "1.2.0",
            ),
        )
        // APK com 6h ou mais é removido
        assertTrue(
            shouldDeleteCachedApk(
                fileAgeMillis = sixHours,
                currentVersion = "1.0.0",
                cachedReleaseVersion = "1.2.0",
            ),
        )
        // APK de versão igual ou menor que a instalada é removido
        assertTrue(
            shouldDeleteCachedApk(
                fileAgeMillis = oneHour,
                currentVersion = "1.2.0",
                cachedReleaseVersion = "1.2.0",
            ),
        )
        assertTrue(
            shouldDeleteCachedApk(
                fileAgeMillis = oneHour,
                currentVersion = "1.3.0",
                cachedReleaseVersion = "1.2.0",
            ),
        )
        // Sem versão em cache, limpa
        assertTrue(
            shouldDeleteCachedApk(
                fileAgeMillis = oneHour,
                currentVersion = "1.0.0",
                cachedReleaseVersion = null,
            ),
        )

        assertEquals("2,0 MB", formatFileSizeMb(2L * 1024L * 1024L))
    }
}
