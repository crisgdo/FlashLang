package com.cristiano.flashlang.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppSettingsPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _isGlassmorphismEnabled = MutableStateFlow(loadGlassmorphismEnabled())
    val isGlassmorphismEnabled: StateFlow<Boolean> = _isGlassmorphismEnabled.asStateFlow()

    private fun loadGlassmorphismEnabled(): Boolean {
        return if (prefs.contains(KEY_GLASSMORPHISM_ENABLED)) {
            prefs.getBoolean(KEY_GLASSMORPHISM_ENABLED, isGlassmorphismSupportedByDefault())
        } else {
            isGlassmorphismSupportedByDefault()
        }
    }

    suspend fun setGlassmorphismEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLASSMORPHISM_ENABLED, enabled).apply()
        _isGlassmorphismEnabled.value = enabled
    }

    fun setGlassmorphismEnabledSync(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLASSMORPHISM_ENABLED, enabled).apply()
        _isGlassmorphismEnabled.value = enabled
    }

    companion object {
        const val PREFS_NAME = "flashlang_app_settings"
        const val KEY_GLASSMORPHISM_ENABLED = "pref_glassmorphism_enabled"

        fun isGlassmorphismSupportedByDefault(): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}
