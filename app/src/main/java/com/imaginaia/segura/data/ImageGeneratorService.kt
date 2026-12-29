package com.imaginaia.segura.data

import android.util.Base64
import com.imaginaia.segura.safety.SafetyFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

class ImageGeneratorService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val translator = PromptTranslator()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchHordeModelStats(): Map<String, HordeModelStat> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$AI_HORDE_BASE/status/models?type=image")
                .header("Client-Agent", CLIENT_AGENT)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyMap()
                val raw = response.body?.string().orEmpty()
                val array = JSONArray(raw)
                buildMap {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val name = obj.optString("name")
                        if (name in SafeHordeModels.allSafeModelNames) {
                            put(
                                name,
                                HordeModelStat(
                                    name = name,
                                    workers = obj.optInt("count", 0),
                                    etaSeconds = obj.optInt("eta", 0),
                                    queuedJobs = obj.optDouble("jobs", 0.0).toInt()
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    suspend fun generate(
        provider: ImageProvider,
        userPrompt: String,
        style: ArtStyle,
        aspectRatio: AspectRatioOption,
        quality: QualityPreset,
        extraNegativePrompt: String,
        fixedSeed: Long?,
        autoTranslate: Boolean,
        hordeModelOption: SafeHordeModels.ModelOption,
        hordeStats: Map<String, HordeModelStat>,
        aiHordeApiKey: String,
        pollinationsApiKey: String,
        onProgress: (GenerationProgress) -> Unit
    ): GeneratedImageData = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        fun elapsed(): Int = ((System.currentTimeMillis() - startedMs) / 1000L).toInt().coerceAtLeast(0)

        // Layer 1: Safety check on original prompt
        val initialSafety = SafetyFilter.checkPrompt(userPrompt)
        if (!initialSafety.isAllowed) {
            throw SafetyBlockedException(
                initialSafety.reason ?: "El prompt no cumple las políticas de seguridad."
            )
        }

        // Optional ES/auto -> EN translation for higher visual fidelity
        var effectivePrompt = userPrompt.trim()
        var translatedText: String? = null
        if (autoTranslate) {
            onProgress(
                GenerationProgress(
                    statusText = "Optimizando descripción (ES → EN)...",
                    elapsedSeconds = elapsed()
                )
            )
            val result = translator.translateToEnglish(effectivePrompt)
            if (result.wasTranslated) {
                // Layer 2: Safety check on translated prompt as well (defense in depth)
                val translatedSafety = SafetyFilter.checkPrompt(result.text)
                if (!translatedSafety.isAllowed) {
                    throw SafetyBlockedException(
                        translatedSafety.reason ?: "El prompt traducido no cumple las políticas de seguridad."
                    )
                }
                effectivePrompt = result.text
                translatedText = result.text
            }
        }

        val styledPrompt = "$effectivePrompt, ${style.promptSuffix}"
        val seedToUse = fixedSeed ?: Random.nextLong(1L, 999_999_999L)

        // Mandatory safety negative prompt is ALWAYS included and cannot be replaced
        val combinedNegative = if (extraNegativePrompt.isNotBlank()) {
            "${extraNegativePrompt.trim()}, ${SafetyFilter.MANDATORY_NEGATIVE_PROMPT}"
        } else {
            SafetyFilter.MANDATORY_NEGATIVE_PROMPT
        }

        when (provider) {
            ImageProvider.AI_HORDE -> {
                val orderedModels = if (hordeModelOption.id == SafeHordeModels.AUTO_FAST_ID) {
                    SafeHordeModels.bestLiveOrder(hordeStats)
                } else {
                    hordeModelOption.models
                }
                generateWithAiHorde(
                    prompt = styledPrompt,
                    negativePrompt = combinedNegative,
                    aspectRatio = aspectRatio,
                    quality = quality,
                    seed = seedToUse,
                    modelNames = orderedModels,
                    fallbackModelLabel = hordeModelOption.displayName,
                    apiKey = aiHordeApiKey.ifBlank { ANONYMOUS_HORDE_KEY },
                    translatedPrompt = translatedText,
                    elapsedFn = ::elapsed,
                    onProgress = onProgress
                )
            }

            ImageProvider.POLLINATIONS -> generateWithPollinations(
                prompt = styledPrompt,
                aspectRatio = aspectRatio,
                seed = seedToUse,
                apiKey = pollinationsApiKey,
                translatedPrompt = translatedText,
                elapsedFn = ::elapsed,
                onProgress = onProgress
            )
        }
    }

    suspend fun cancelAiHordeJob(jobId: String, apiKey: String) = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$AI_HORDE_BASE/generate/status/$jobId")
                .delete()
                .header("apikey", apiKey.ifBlank { ANONYMOUS_HORDE_KEY })
                .header("Client-Agent", CLIENT_AGENT)
                .build()
            client.newCall(request).execute().close()
        }
    }

    private suspend fun generateWithAiHorde(
        prompt: String,
        negativePrompt: String,
        aspectRatio: AspectRatioOption,
        quality: QualityPreset,
        seed: Long,
        modelNames: List<String>,
        fallbackModelLabel: String,
        apiKey: String,
        translatedPrompt: String?,
        elapsedFn: () -> Int,
        onProgress: (GenerationProgress) -> Unit
    ): GeneratedImageData {
        onProgress(
            GenerationProgress(
                statusText = "Enviando solicitud segura a AI Horde...",
                elapsedSeconds = elapsedFn()
            )
        )

        val fullPrompt = "$prompt ### $negativePrompt"
        val params = JSONObject().apply {
            put("width", aspectRatio.hordeWidth)
            put("height", aspectRatio.hordeHeight)
            put("steps", quality.steps)
            put("n", 1)
            put("sampler_name", "k_euler_a")
            put("cfg_scale", quality.cfgScale)
            put("seed", seed.toString())
        }

        val payload = JSONObject().apply {
            put("prompt", fullPrompt)
            put("params", params)
            put("nsfw", false)
            put("censor_nsfw", true)
            put("trusted_workers", false)
            put("slow_workers", true)
            put("r2", true)
            put("models", JSONArray(modelNames))
        }

        val submitRequest = Request.Builder()
            .url("$AI_HORDE_BASE/generate/async")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("apikey", apiKey)
            .header("Client-Agent", CLIENT_AGENT)
            .header("Content-Type", "application/json")
            .build()

        val jobId = client.newCall(submitRequest).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = parseErrorMessage(bodyStr)
                    ?: "AI Horde respondió con HTTP ${response.code}"
                throw IOException("No se pudo iniciar la generación en AI Horde: $message")
            }
            val json = JSONObject(bodyStr)
            json.optString("id").takeIf { it.isNotBlank() }
                ?: throw IOException("AI Horde no devolvió un identificador de trabajo válido.")
        }

        onProgress(
            GenerationProgress(
                statusText = "En cola comunitaria gratuita...",
                elapsedSeconds = elapsedFn(),
                activeJobId = jobId
            )
        )

        try {
            val maxPolls = 180 // ~12 minutes max wait for busy community queue
            var pollCount = 0
            while (pollCount < maxPolls) {
                coroutineContext.ensureActive()
                delay(4000L)
                pollCount++

                val checkRequest = Request.Builder()
                    .url("$AI_HORDE_BASE/generate/check/$jobId")
                    .header("Client-Agent", CLIENT_AGENT)
                    .build()

                val checkJson = client.newCall(checkRequest).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException("Error consultando el estado en AI Horde (HTTP ${response.code}).")
                    }
                    JSONObject(bodyStr)
                }

                if (checkJson.optBoolean("faulted", false)) {
                    throw IOException("El servidor voluntario tuvo un fallo generando esta imagen. Intenta de nuevo.")
                }

                val isPossible = checkJson.optBoolean("is_possible", true)
                if (!isPossible) {
                    throw IOException("Ningún servidor gratuito tiene este modelo disponible ahora. Prueba «Auto (más rápido seguro)».")
                }

                val done = checkJson.optBoolean("done", false)
                val processing = checkJson.optInt("processing", 0)
                val queuePosition = checkJson.optInt("queue_position", 0)
                val waitTime = checkJson.optInt("wait_time", 0)

                if (done) {
                    onProgress(
                        GenerationProgress(
                            statusText = "Descargando imagen terminada...",
                            elapsedSeconds = elapsedFn(),
                            activeJobId = jobId
                        )
                    )
                    break
                }

                val statusLabel = when {
                    processing > 0 -> "Generando tu imagen en un servidor voluntario..."
                    queuePosition > 0 -> "En cola gratuita · Posición #$queuePosition"
                    else -> "Esperando servidor disponible..."
                }
                onProgress(
                    GenerationProgress(
                        statusText = statusLabel,
                        queuePosition = queuePosition.takeIf { it > 0 && processing == 0 },
                        waitSeconds = waitTime.takeIf { it > 0 },
                        elapsedSeconds = elapsedFn(),
                        activeJobId = jobId
                    )
                )
            }

            val statusRequest = Request.Builder()
                .url("$AI_HORDE_BASE/generate/status/$jobId")
                .header("Client-Agent", CLIENT_AGENT)
                .build()

            val statusJson = client.newCall(statusRequest).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("No se pudo recuperar la imagen final (HTTP ${response.code}).")
                }
                JSONObject(bodyStr)
            }

            val generations = statusJson.optJSONArray("generations")
            if (generations == null || generations.length() == 0) {
                throw IOException("La generación terminó sin devolver imagen (posible tiempo de espera agotado).")
            }

            val first = generations.getJSONObject(0)
            if (first.optBoolean("censored", false)) {
                throw SafetyBlockedException(
                    "El filtro de seguridad del servidor censuró la imagen generada porque no cumplía las normas aptas para todo público."
                )
            }

            val modelUsed = first.optString("model", fallbackModelLabel)
            val returnedSeed = first.optString("seed").toLongOrNull() ?: seed
            val imgField = first.optString("img", "")
            if (imgField.isBlank()) {
                throw IOException("El resultado de AI Horde no contenía datos de imagen.")
            }

            val imageBytes = if (imgField.startsWith("https://") || imgField.startsWith("http://")) {
                downloadBytes(imgField)
            } else {
                Base64.decode(imgField, Base64.DEFAULT)
            }

            return GeneratedImageData(
                bytes = imageBytes,
                modelUsed = modelUsed,
                width = aspectRatio.hordeWidth,
                height = aspectRatio.hordeHeight,
                seedUsed = returnedSeed,
                translatedPrompt = translatedPrompt
            )
        } catch (e: CancellationException) {
            runCatching {
                val cancelReq = Request.Builder()
                    .url("$AI_HORDE_BASE/generate/status/$jobId")
                    .delete()
                    .header("apikey", apiKey)
                    .header("Client-Agent", CLIENT_AGENT)
                    .build()
                client.newCall(cancelReq).execute().close()
            }
            throw e
        }
    }

    private suspend fun generateWithPollinations(
        prompt: String,
        aspectRatio: AspectRatioOption,
        seed: Long,
        apiKey: String,
        translatedPrompt: String?,
        elapsedFn: () -> Int,
        onProgress: (GenerationProgress) -> Unit
    ): GeneratedImageData {
        val encoded = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20")
        val trimmedKey = apiKey.trim()
        val maxAttempts = if (trimmedKey.isNotEmpty()) 2 else 3

        val url = if (trimmedKey.isNotEmpty()) {
            "https://gen.pollinations.ai/image/$encoded" +
                "?model=flux&width=${aspectRatio.pollinationsWidth}" +
                "&height=${aspectRatio.pollinationsHeight}&seed=$seed&safe=true&nologo=true" +
                "&key=${URLEncoder.encode(trimmedKey, "UTF-8")}"
        } else {
            "https://image.pollinations.ai/prompt/$encoded" +
                "?width=${aspectRatio.pollinationsWidth}" +
                "&height=${aspectRatio.pollinationsHeight}&seed=$seed&safe=true&nologo=true"
        }

        var lastError: IOException? = null

        for (attempt in 1..maxAttempts) {
            coroutineContext.ensureActive()
            onProgress(
                GenerationProgress(
                    statusText = if (attempt == 1) {
                        "Generando imagen con Pollinations (safe=true)..."
                    } else {
                        "Reintentando Pollinations (intento $attempt/$maxAttempts)..."
                    },
                    elapsedSeconds = elapsedFn(),
                    retryAttempt = attempt.takeIf { it > 1 }
                )
            )

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", CLIENT_AGENT)
                .build()

            val retryWaitSeconds: Int? = client.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty()
                val bytes = response.body?.bytes() ?: ByteArray(0)

                if (response.isSuccessful) {
                    if (!contentType.startsWith("image/") || bytes.size < 256) {
                        lastError = IOException("Pollinations no devolvió una imagen válida. Prueba AI Horde.")
                        return@use null
                    }
                    return GeneratedImageData(
                        bytes = bytes,
                        modelUsed = if (trimmedKey.isNotEmpty()) "flux (Pollinations)" else "Pollinations Free",
                        width = aspectRatio.pollinationsWidth,
                        height = aspectRatio.pollinationsHeight,
                        seedUsed = seed,
                        translatedPrompt = translatedPrompt
                    )
                }

                val bodyText = bytes.toString(Charsets.UTF_8)
                when (response.code) {
                    503 -> {
                        lastError = IOException("Pollinations gratuito está saturado ahora mismo. Cambia a AI Horde o intenta de nuevo en unos segundos.")
                        if (attempt < maxAttempts) 8 else null
                    }
                    402 -> {
                        lastError = IOException("Pollinations gratis permite aprox. 1 imagen cada 45 s por red. Espera un momento o usa AI Horde.")
                        if (attempt < maxAttempts && trimmedKey.isEmpty()) 12 else null
                    }
                    401 -> {
                        throw IOException("La clave de Pollinations no es válida. Déjala vacía para el modo gratuito o revísala en Ajustes.")
                    }
                    else -> {
                        throw IOException(parseErrorMessage(bodyText) ?: "Error HTTP ${response.code}")
                    }
                }
            }

            if (retryWaitSeconds != null) {
                for (rem in retryWaitSeconds downTo 1) {
                    coroutineContext.ensureActive()
                    onProgress(
                        GenerationProgress(
                            statusText = "Servidor ocupado · Reintentando en $rem s ($attempt/$maxAttempts)...",
                            waitSeconds = rem,
                            elapsedSeconds = elapsedFn(),
                            retryAttempt = attempt
                        )
                    )
                    delay(1000L)
                }
            } else {
                break
            }
        }

        throw lastError ?: IOException("Pollinations no pudo completar la solicitud. Prueba AI Horde.")
    }

    private fun downloadBytes(url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", CLIENT_AGENT)
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Error descargando la imagen (HTTP ${response.code}).")
            }
            response.body?.bytes() ?: throw IOException("La descarga devolvió 0 bytes.")
        }
    }

    private fun parseErrorMessage(raw: String): String? {
        return runCatching {
            val json = JSONObject(raw)
            when {
                json.has("error") && json.optJSONObject("error") != null ->
                    json.getJSONObject("error").optString("message").takeIf { it.isNotBlank() }
                json.has("message") ->
                    json.optString("message").takeIf { it.isNotBlank() }
                else -> null
            }
        }.getOrNull()
    }

    companion object {
        private const val AI_HORDE_BASE = "https://aihorde.net/api/v2"
        private const val ANONYMOUS_HORDE_KEY = "0000000000"
        private const val CLIENT_AGENT = "ImaginaIASegura:1.1:android"
    }
}

class SafetyBlockedException(message: String) : Exception(message)
