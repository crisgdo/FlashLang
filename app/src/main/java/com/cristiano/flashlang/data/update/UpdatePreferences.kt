package com.cristiano.flashlang.data.update

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface UpdatePreferencesStore {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class SharedPreferencesUpdatePreferencesStore(
    context: Context,
) : UpdatePreferencesStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        preferences.getBoolean(key, defaultValue)

    override fun putBoolean(key: String, value: Boolean) {
        preferences.edit().putBoolean(key, value).apply()
    }

    override fun getLong(key: String, defaultValue: Long): Long =
        preferences.getLong(key, defaultValue)

    override fun putLong(key: String, value: Long) {
        preferences.edit().putLong(key, value).apply()
    }

    override fun getString(key: String): String? =
        preferences.getString(key, null)

    override fun putString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }

    private companion object {
        const val PREFS_NAME = "flashlang_app_updates"
    }
}

class UpdatePreferences(
    private val store: UpdatePreferencesStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    var autoCheckEnabled: Boolean
        get() = store.getBoolean(KEY_AUTO_CHECK_ENABLED, true)
        set(value) = store.putBoolean(KEY_AUTO_CHECK_ENABLED, value)

    var lastCheckAtMillis: Long
        get() = store.getLong(KEY_LAST_CHECK_AT_MILLIS, 0L)
        set(value) = store.putLong(KEY_LAST_CHECK_AT_MILLIS, value)

    var cachedETag: String?
        get() = store.getString(KEY_CACHED_ETAG)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) store.remove(KEY_CACHED_ETAG)
            else store.putString(KEY_CACHED_ETAG, value)
        }

    var cachedReleaseJson: String?
        get() = store.getString(KEY_CACHED_RELEASE_JSON)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) store.remove(KEY_CACHED_RELEASE_JSON)
            else store.putString(KEY_CACHED_RELEASE_JSON, value)
        }

    var lastNotifiedVersion: String?
        get() = store.getString(KEY_LAST_NOTIFIED_VERSION)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) store.remove(KEY_LAST_NOTIFIED_VERSION)
            else store.putString(KEY_LAST_NOTIFIED_VERSION, value)
        }

    var ignoredVersion: String?
        get() = store.getString(KEY_IGNORED_VERSION)?.takeIf { it.isNotBlank() }
        set(value) {
            if (value.isNullOrBlank()) store.remove(KEY_IGNORED_VERSION)
            else store.putString(KEY_IGNORED_VERSION, value)
        }

    fun readCachedRelease(): UpdateReleaseInfo? {
        val raw = cachedReleaseJson ?: return null
        return runCatching { json.decodeFromString<UpdateReleaseInfo>(raw) }.getOrNull()
    }

    fun saveCachedRelease(release: UpdateReleaseInfo, eTag: String?, checkedAtMillis: Long) {
        cachedReleaseJson = json.encodeToString(release)
        cachedETag = eTag
        lastCheckAtMillis = checkedAtMillis
    }

    fun isVersionIgnored(version: String): Boolean =
        sameVersion(ignoredVersion, version)

    fun shouldRunForegroundAutoCheck(
        nowMillis: Long,
        cooldownMillis: Long = CHECK_COOLDOWN_MILLIS,
    ): Boolean {
        if (!autoCheckEnabled) return false
        val lastCheck = lastCheckAtMillis
        return lastCheck <= 0L || (nowMillis - lastCheck) >= cooldownMillis
    }

    fun shouldNotifyForVersion(candidateVersion: String, currentVersion: String): Boolean {
        if (!autoCheckEnabled) return false
        if (!SemVerComparator.isNewer(candidateVersion, currentVersion)) return false
        if (isVersionIgnored(candidateVersion)) return false
        return !sameVersion(lastNotifiedVersion, candidateVersion)
    }

    private fun sameVersion(stored: String?, candidate: String): Boolean {
        if (stored.isNullOrBlank()) return false
        val a = SemVerComparator.parse(stored)
        val b = SemVerComparator.parse(candidate)
        if (a != null && b != null) return a.compareTo(b) == 0
        val normA = SemVerComparator.normalize(stored) ?: return false
        val normB = SemVerComparator.normalize(candidate) ?: return false
        return normA.equals(normB, ignoreCase = true)
    }

    companion object {
        const val CHECK_COOLDOWN_MILLIS = 24L * 60L * 60L * 1000L

        private const val KEY_AUTO_CHECK_ENABLED = "auto_check_enabled"
        private const val KEY_LAST_CHECK_AT_MILLIS = "last_check_at_millis"
        private const val KEY_CACHED_ETAG = "cached_etag"
        private const val KEY_CACHED_RELEASE_JSON = "cached_release_json"
        private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"
        private const val KEY_IGNORED_VERSION = "ignored_version"
    }
}
