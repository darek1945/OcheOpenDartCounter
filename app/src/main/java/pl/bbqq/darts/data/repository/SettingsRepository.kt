package pl.bbqq.darts.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeypadMode(val label: String) {
    TURN_SCORE("Turn Score"),
    PER_DART("Per Dart")
}

enum class CallerMode(val id: String, val label: String) {
    VOICE_PACK_GEORGE("voice_pack_tournament_george", "Tournament Voice"),
    ANDROID_TTS("android_tts", "System TTS"),
    OFF("silent", "Off (Silent)")
}

data class AppSettings(
    val callerMode: CallerMode = CallerMode.VOICE_PACK_GEORGE,
    val defaultKeypadMode: KeypadMode = KeypadMode.TURN_SCORE,
    val askDartsAtDoubleOnMiss: Boolean = true,
    val hapticFeedback: Boolean = true,
    val keepScreenOn: Boolean = true
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("bbqq_darts_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val callerId = prefs.getString(KEY_CALLER, CallerMode.VOICE_PACK_GEORGE.id)
        val keypadName = prefs.getString(KEY_KEYPAD, KeypadMode.TURN_SCORE.name)
        return AppSettings(
            callerMode = CallerMode.entries.firstOrNull { it.id == callerId } ?: CallerMode.VOICE_PACK_GEORGE,
            defaultKeypadMode = KeypadMode.entries.firstOrNull { it.name == keypadName } ?: KeypadMode.TURN_SCORE,
            askDartsAtDoubleOnMiss = prefs.getBoolean(KEY_ASK_DOUBLE_MISS, true),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        )
    }

    fun setCallerMode(mode: CallerMode) {
        prefs.edit().putString(KEY_CALLER, mode.id).apply()
        _settings.value = _settings.value.copy(callerMode = mode)
    }

    fun setDefaultKeypadMode(mode: KeypadMode) {
        prefs.edit().putString(KEY_KEYPAD, mode.name).apply()
        _settings.value = _settings.value.copy(defaultKeypadMode = mode)
    }

    fun setAskDartsAtDoubleOnMiss(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ASK_DOUBLE_MISS, enabled).apply()
        _settings.value = _settings.value.copy(askDartsAtDoubleOnMiss = enabled)
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
        _settings.value = _settings.value.copy(hapticFeedback = enabled)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
        _settings.value = _settings.value.copy(keepScreenOn = enabled)
    }

    companion object {
        private const val KEY_CALLER = "caller_mode"
        private const val KEY_KEYPAD = "default_keypad"
        private const val KEY_ASK_DOUBLE_MISS = "ask_double_miss"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    }
}
