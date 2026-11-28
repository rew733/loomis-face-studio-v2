package com.example.data

import android.content.Context

const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"

fun sanitizeGeminiModelName(raw: String): String {
    val cleaned = raw
        .trim()
        .removePrefix("models/")
        .trim()
    return cleaned.ifBlank { DEFAULT_GEMINI_MODEL }
}

enum class AnalysisEngineMode(
    val titleAr: String,
    val subtitleAr: String
) {
    AUTO(
        titleAr = "تلقائي ذكي (موصى به)",
        subtitleAr = "يجرّب التحليل السحابي المتاح، وينتقل تلقائياً لمحرك ML Kit المحلي بدون إنترنت عند غياب السحابة."
    ),
    ON_DEVICE_MLKIT(
        titleAr = "محلي فوري بدون إنترنت (ML Kit)",
        subtitleAr = "تحليل كامل لملامح الوجه وزوايا الرأس على جهازك مباشرةً بدون Firebase وبدون إنترنت."
    ),
    FIREBASE_AI(
        titleAr = "سحابي عبر Firebase AI Logic",
        subtitleAr = "يتطلب تفعيل Firebase وملف google-services.json وApp Check في نسخة التطبيق."
    ),
    PERSONAL_GEMINI_API(
        titleAr = "مفتاح Gemini API الشخصي",
        subtitleAr = "اتصال مباشر بـ Gemini باستخدام مفتاحك الشخصي والموديل الذي تحدده يدوياً دون الحاجة لـ Firebase."
    )
}

data class AnalysisEngineConfig(
    val mode: AnalysisEngineMode = AnalysisEngineMode.AUTO,
    val personalApiKey: String = "",
    val geminiModelName: String = DEFAULT_GEMINI_MODEL
) {
    val effectiveGeminiModel: String
        get() = sanitizeGeminiModelName(geminiModelName)
}

class AnalysisEnginePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): AnalysisEngineConfig {
        val rawMode = prefs.getString(KEY_ENGINE_MODE, AnalysisEngineMode.AUTO.name)
        val mode = AnalysisEngineMode.entries.firstOrNull { it.name == rawMode }
            ?: AnalysisEngineMode.AUTO
        val apiKey = prefs.getString(KEY_PERSONAL_API_KEY, "").orEmpty().trim()
        val rawModel = prefs.getString(KEY_GEMINI_MODEL_NAME, DEFAULT_GEMINI_MODEL).orEmpty()
        return AnalysisEngineConfig(
            mode = mode,
            personalApiKey = apiKey,
            geminiModelName = sanitizeGeminiModelName(rawModel)
        )
    }

    fun saveMode(mode: AnalysisEngineMode) {
        prefs.edit().putString(KEY_ENGINE_MODE, mode.name).apply()
    }

    fun savePersonalApiKey(apiKey: String) {
        prefs.edit().putString(KEY_PERSONAL_API_KEY, apiKey.trim()).apply()
    }

    fun clearPersonalApiKey() {
        prefs.edit().remove(KEY_PERSONAL_API_KEY).apply()
    }

    fun saveGeminiModelName(modelName: String) {
        prefs.edit().putString(KEY_GEMINI_MODEL_NAME, sanitizeGeminiModelName(modelName)).apply()
    }

    companion object {
        private const val PREFS_NAME = "loomis_atelier_engine_prefs"
        private const val KEY_ENGINE_MODE = "analysis_engine_mode"
        private const val KEY_PERSONAL_API_KEY = "personal_gemini_api_key"
        private const val KEY_GEMINI_MODEL_NAME = "custom_gemini_model_name"
    }
}
