package com.imaginaia.segura.data

enum class ImageProvider(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    AI_HORDE(
        id = "ai_horde",
        displayName = "AI Horde",
        subtitle = "100% gratis · Comunitario · Filtro NSFW activo"
    ),
    POLLINATIONS(
        id = "pollinations",
        displayName = "Pollinations",
        subtitle = "Gratis (auto-reintento) · Rápido · safe=true"
    );

    companion object {
        fun fromId(id: String?): ImageProvider =
            entries.firstOrNull { it.id == id } ?: AI_HORDE
    }
}

enum class ArtStyle(
    val id: String,
    val displayName: String,
    val promptSuffix: String
) {
    REALISTIC(
        id = "realistic",
        displayName = "Fotorrealista",
        promptSuffix = "photorealistic, ultra detailed, natural lighting, 35mm DSLR photography, sharp focus, high resolution"
    ),
    CINEMATIC(
        id = "cinematic",
        displayName = "Cine",
        promptSuffix = "cinematic film still, dramatic lighting, shallow depth of field, rich color grading, 8k"
    ),
    ILLUSTRATION(
        id = "illustration",
        displayName = "Ilustración",
        promptSuffix = "digital illustration, crisp brushwork, vibrant colors, balanced composition, artstation quality"
    ),
    ANIME(
        id = "anime",
        displayName = "Anime",
        promptSuffix = "anime art style, clean lineart, studio quality lighting, detailed background, family friendly"
    ),
    WATERCOLOR(
        id = "watercolor",
        displayName = "Acuarela",
        promptSuffix = "delicate watercolor painting, textured paper, soft natural pigments, artistic composition"
    ),
    RENDER_3D(
        id = "render_3d",
        displayName = "3D Render",
        promptSuffix = "3D render, octane render, soft global illumination, smooth realistic textures, studio shot"
    );
}

enum class AspectRatioOption(
    val id: String,
    val label: String,
    val hordeWidth: Int,
    val hordeHeight: Int,
    val pollinationsWidth: Int,
    val pollinationsHeight: Int
) {
    SQUARE("1:1", "1:1", 512, 512, 768, 768),
    PORTRAIT("3:4", "3:4", 512, 640, 768, 1024),
    LANDSCAPE("4:3", "4:3", 640, 512, 1024, 768),
    STORY("9:16", "9:16", 448, 768, 576, 1024);
}

enum class QualityPreset(
    val id: String,
    val displayName: String,
    val steps: Int,
    val cfgScale: Double
) {
    FAST("fast", "Rápido (16)", 16, 6.5),
    BALANCED("balanced", "Equilibrado (24)", 24, 7.0),
    DETAIL("detail", "Detalle (32)", 32, 7.5);

    companion object {
        fun fromId(id: String?): QualityPreset =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class HordeModelStat(
    val name: String,
    val workers: Int,
    val etaSeconds: Int,
    val queuedJobs: Int
)

/**
 * Curated list of safe-for-work (SFW) models available on AI Horde.
 * NSFW-oriented community models are intentionally excluded.
 */
object SafeHordeModels {
    const val AUTO_FAST_ID = "auto_safe"

    data class ModelOption(
        val id: String,
        val displayName: String,
        val models: List<String>
    )

    val options = listOf(
        ModelOption(
            id = AUTO_FAST_ID,
            displayName = "Auto (más rápido seguro)",
            models = listOf(
                "stable_diffusion",
                "ICBINP - I Can't Believe It's Not Photography",
                "AlbedoBase XL 3.1",
                "AlbedoBase XL (SDXL)",
                "Juggernaut XL"
            )
        ),
        ModelOption(
            id = "icbinp",
            displayName = "ICBINP (Fotorrealista ligero)",
            models = listOf("ICBINP - I Can't Believe It's Not Photography")
        ),
        ModelOption(
            id = "albedobase_xl_31",
            displayName = "AlbedoBase XL 3.1 (SDXL)",
            models = listOf("AlbedoBase XL 3.1")
        ),
        ModelOption(
            id = "juggernaut_xl",
            displayName = "Juggernaut XL (Alta calidad)",
            models = listOf("Juggernaut XL")
        ),
        ModelOption(
            id = "albedobase_xl",
            displayName = "AlbedoBase XL (SDXL)",
            models = listOf("AlbedoBase XL (SDXL)")
        ),
        ModelOption(
            id = "sd15",
            displayName = "Stable Diffusion 1.5",
            models = listOf("stable_diffusion")
        )
    )

    val allSafeModelNames: Set<String> = options.flatMap { it.models }.toSet()

    fun byId(id: String?): ModelOption =
        options.firstOrNull { it.id == id } ?: options.first()

    fun bestLiveOrder(stats: Map<String, HordeModelStat>): List<String> {
        val base = options.first().models
        if (stats.isEmpty()) return base
        return base.sortedBy { name ->
            val st = stats[name]
            when {
                st == null || st.workers <= 0 -> Int.MAX_VALUE
                st.etaSeconds > 0 -> st.etaSeconds
                else -> Int.MAX_VALUE - 1
            }
        }
    }
}

data class SavedImageRecord(
    val id: String,
    val filePath: String,
    val prompt: String,
    val styleName: String,
    val providerName: String,
    val modelName: String,
    val width: Int,
    val height: Int,
    val createdAt: Long,
    val translatedPrompt: String? = null,
    val seedUsed: Long? = null,
    val qualityName: String? = null
)

data class GenerationProgress(
    val statusText: String,
    val queuePosition: Int? = null,
    val waitSeconds: Int? = null,
    val elapsedSeconds: Int = 0,
    val retryAttempt: Int? = null,
    val isIndeterminate: Boolean = true,
    val activeJobId: String? = null
)

data class GeneratedImageData(
    val bytes: ByteArray,
    val modelUsed: String,
    val width: Int,
    val height: Int,
    val seedUsed: Long? = null,
    val translatedPrompt: String? = null
)
