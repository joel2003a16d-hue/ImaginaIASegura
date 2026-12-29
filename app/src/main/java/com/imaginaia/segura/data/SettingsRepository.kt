package com.imaginaia.segura.data

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("imaginaia_settings", Context.MODE_PRIVATE)

    var selectedProvider: ImageProvider
        get() = ImageProvider.fromId(prefs.getString(KEY_PROVIDER, ImageProvider.AI_HORDE.id))
        set(value) {
            prefs.edit().putString(KEY_PROVIDER, value.id).apply()
        }

    var selectedHordeModelId: String
        get() = prefs.getString(KEY_HORDE_MODEL, SafeHordeModels.AUTO_FAST_ID)
            ?: SafeHordeModels.AUTO_FAST_ID
        set(value) {
            prefs.edit().putString(KEY_HORDE_MODEL, value).apply()
        }

    var autoTranslateEsToEn: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRANSLATE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_TRANSLATE, value).apply()
        }

    var qualityPreset: QualityPreset
        get() = QualityPreset.fromId(prefs.getString(KEY_QUALITY_PRESET, QualityPreset.BALANCED.id))
        set(value) {
            prefs.edit().putString(KEY_QUALITY_PRESET, value.id).apply()
        }

    var aiHordeApiKey: String
        get() = prefs.getString(KEY_HORDE_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_HORDE_API_KEY, value.trim()).apply()
        }

    var pollinationsApiKey: String
        get() = prefs.getString(KEY_POLLINATIONS_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_POLLINATIONS_API_KEY, value.trim()).apply()
        }

    companion object {
        private const val KEY_PROVIDER = "provider"
        private const val KEY_HORDE_MODEL = "horde_model"
        private const val KEY_AUTO_TRANSLATE = "auto_translate_en"
        private const val KEY_QUALITY_PRESET = "quality_preset"
        private const val KEY_HORDE_API_KEY = "horde_api_key"
        private const val KEY_POLLINATIONS_API_KEY = "pollinations_api_key"
    }
}
