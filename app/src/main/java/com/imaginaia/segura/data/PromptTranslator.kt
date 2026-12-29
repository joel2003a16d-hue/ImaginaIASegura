package com.imaginaia.segura.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TranslationResult(
    val text: String,
    val wasTranslated: Boolean,
    val detectedSourceLang: String? = null
)

/**
 * Lightweight, keyless Spanish/auto -> English translator to improve prompt fidelity
 * on diffusion models (SDXL, Juggernaut, Flux, etc.).
 * Always falls back gracefully to the original prompt on any network error.
 */
class PromptTranslator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun translateToEnglish(prompt: String): TranslationResult = withContext(Dispatchers.IO) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) {
            return@withContext TranslationResult(trimmed, false)
        }

        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url =
                "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=en&dt=t&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ImaginaIASegura/1.1")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext TranslationResult(trimmed, false)
                }
                val body = response.body?.string().orEmpty()
                parseGtxResponse(body, trimmed)
            }
        }.getOrElse {
            TranslationResult(trimmed, false)
        }
    }

    internal fun parseGtxResponse(rawJson: String, original: String): TranslationResult {
        val root = JSONArray(rawJson)
        val segments = root.optJSONArray(0) ?: return TranslationResult(original, false)
        val detectedLang = root.optString(2).takeIf { it.isNotBlank() }

        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val part = segments.optJSONArray(i)?.optString(0).orEmpty()
            sb.append(part)
        }

        val translated = sb.toString().trim()
        if (translated.isBlank()) {
            return TranslationResult(original, false, detectedLang)
        }

        val changed = !detectedLang.equals("en", ignoreCase = true) &&
            !translated.equals(original, ignoreCase = true)

        return TranslationResult(
            text = if (changed) translated else original,
            wasTranslated = changed,
            detectedSourceLang = detectedLang
        )
    }
}
