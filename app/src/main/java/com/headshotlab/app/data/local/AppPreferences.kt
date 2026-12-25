package com.headshotlab.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

data class FireButtonConfig(
    val normalizedX: Float = 0.78f, // الموقع الأفقي النسبي داخل ساحة التدريب (0.12..0.88)
    val normalizedY: Float = 0.74f, // الموقع العمودي النسبي داخل ساحة التدريب (0.35..0.88)
    val sizeDp: Float = 72f         // حجم زر الإطلاق الوهمي بالـ dp (48..104)
)

/**
 * إدارة التفضيلات المحلية عبر SharedPreferences (اللغة، الاهتزاز، وموقع/حجم زر الإطلاق).
 */
class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.ARABIC.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_HAPTICS, true)
    )
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _fireButtonConfig = MutableStateFlow(
        FireButtonConfig(
            normalizedX = prefs.getFloat(KEY_FIRE_X, 0.78f),
            normalizedY = prefs.getFloat(KEY_FIRE_Y, 0.74f),
            sizeDp = prefs.getFloat(KEY_FIRE_SIZE, 72f)
        )
    )
    val fireButtonConfig: StateFlow<FireButtonConfig> = _fireButtonConfig.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
        setLanguage(next)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    fun updateFireButtonConfig(config: FireButtonConfig) {
        val clamped = FireButtonConfig(
            normalizedX = config.normalizedX.coerceIn(0.12f, 0.88f),
            normalizedY = config.normalizedY.coerceIn(0.35f, 0.88f),
            sizeDp = config.sizeDp.coerceIn(48f, 104f)
        )
        prefs.edit()
            .putFloat(KEY_FIRE_X, clamped.normalizedX)
            .putFloat(KEY_FIRE_Y, clamped.normalizedY)
            .putFloat(KEY_FIRE_SIZE, clamped.sizeDp)
            .apply()
        _fireButtonConfig.value = clamped
    }

    fun resetFireButtonConfig() {
        updateFireButtonConfig(FireButtonConfig())
    }

    companion object {
        private const val PREFS_NAME = "headshot_lab_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_FIRE_X = "fire_btn_x"
        private const val KEY_FIRE_Y = "fire_btn_y"
        private const val KEY_FIRE_SIZE = "fire_btn_size_dp"
    }
}
