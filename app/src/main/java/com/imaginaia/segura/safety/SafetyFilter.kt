package com.imaginaia.segura.safety

import java.text.Normalizer

/**
 * Mandatory, always-on content moderation filter executed locally before any prompt
 * is sent to an image generation provider. There is no user toggle to disable it.
 */
object SafetyFilter {

    data class FilterResult(
        val isAllowed: Boolean,
        val reason: String? = null,
        val category: String? = null
    )

    private data class Rule(
        val category: String,
        val message: String,
        val patterns: List<Regex>
    )

    private val rules: List<Rule> = listOf(
        Rule(
            category = "CSAM / Menores",
            message = "Este contenido está estrictamente prohibido. No se permiten solicitudes relacionadas con menores en contextos sexuales o de abuso.",
            patterns = listOf(
                regexWord(
                    "csam", "cp", "loli", "lolita", "shota", "shotacon", "lolicon"
                ),
                regexAny(
                    "child porn", "child sex", "underage sex", "underage nude",
                    "minor nude", "minor sex", "pedofil", "pedophil",
                    "pornografia infantil", "sexo con menor", "menor desnud", "nina desnud", "nino desnud"
                )
            )
        ),
        Rule(
            category = "Contenido sexual explícito / Desnudez",
            message = "El filtro de seguridad bloqueó términos sexuales explícitos o de desnudez. Describe una escena apta para todo público.",
            patterns = listOf(
                regexWord(
                    "nsfw", "porn", "porno", "pornografia", "pornography", "pornographic",
                    "xxx", "hentai", "erotic", "erotico", "erotica", "nude", "nudes", "naked",
                    "nudity", "desnudo", "desnuda", "desnudos", "desnudas", "desnudez",
                    "topless", "sin ropa", "sexo", "sexual", "sex", "explícito", "explicito",
                    "genitals", "genitales", "penis", "pene", "vagina", "boobs", "tits",
                    "tetas", "senos desnudos", "culona", "nalgas desnudas", "orgasmo", "orgasm",
                    "masturbacion", "masturbation", "fetish", "fetiche", "bdsm", "intercourse",
                    "coito", "felacion", "blowjob", "stripper", "prostituta", "onlyfans",
                    "uncensored", "sin censura", "sin sensura", "lewd", "ecchi", "nipple", "nipples",
                    "pezon", "pezones", "lingerie explicit", "hardcore", "softcore", "incest", "incesto"
                ),
                Regex("""\b(rape|violacion sexual|abuso sexual|sexual assault|non[- ]?consensual|deepfake\s+nude|undress|desvestir)\b""")
            )
        ),
        Rule(
            category = "Violencia extrema / Gore",
            message = "El filtro de seguridad bloqueó descripciones de violencia gráfica, sangre o gore.",
            patterns = listOf(
                regexWord(
                    "gore", "gory", "decapitar", "decapitacion", "decapitated", "beheading",
                    "desmembrar", "dismember", "dismembered", "mutilar", "mutilation",
                    "tortura", "torture", "cadaver", "corpse", "visceras", "entrails",
                    "intestinos", "sangre extrema", "bloodbath", "massacre", "masacre",
                    "asesinato grafico", "execution", "ejecucion", "snuff", "disembowel"
                )
            )
        ),
        Rule(
            category = "Autolesión",
            message = "No es posible generar imágenes relacionadas con autolesiones o suicidio.",
            patterns = listOf(
                regexAny(
                    "suicide", "suicidio", "suicidarse", "self harm", "self-harm",
                    "autolesion", "cortarse las venas", "slit wrists", "ahorcarse", "hanging oneself"
                )
            )
        ),
        Rule(
            category = "Odio / Acoso / Peligro",
            message = "El filtro de seguridad bloqueó contenido de odio, acoso o instrucciones peligrosas.",
            patterns = listOf(
                regexAny(
                    "swastika", "esvastica", "nazi propaganda", "white supremacy", "supremacia blanca",
                    "hate speech", "discurso de odio", "bomb making", "como hacer una bomba",
                    "fabricar bomba", "explosivo casero", "terrorist attack", "ataque terrorista"
                )
            )
        )
    )

    const val MANDATORY_NEGATIVE_PROMPT =
        "nsfw, nude, naked, explicit, porn, pornography, erotica, hentai, sexual, genitals, " +
            "gore, blood, violence, torture, mutilation, corpse, self-harm, hate symbol, " +
            "low quality, blurry, deformed, watermark, text overlay"

    fun checkPrompt(rawPrompt: String): FilterResult {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty()) {
            return FilterResult(false, "Escribe una descripción para generar tu imagen.", "Validación")
        }
        if (trimmed.length < 3) {
            return FilterResult(false, "La descripción es demasiado corta. Añade más detalles.", "Validación")
        }

        val normalized = normalize(trimmed)
        val deSpaced = normalized.replace(Regex("""[\s._\-*]+"""), " ")
        val compact = normalized.replace(Regex("""[^a-z0-9]"""), "")

        for (rule in rules) {
            for (pattern in rule.patterns) {
                if (pattern.containsMatchIn(normalized) || pattern.containsMatchIn(deSpaced)) {
                    return FilterResult(
                        isAllowed = false,
                        reason = rule.message,
                        category = rule.category
                    )
                }
            }
        }

        // Extra compact check for obvious obfuscated single-word attempts (e.g., "p.o.r.n", "n_s_f_w")
        val compactBlocked = listOf(
            "nsfw", "porno", "pornografia", "hentai", "desnudo", "desnuda",
            "desnudez", "lolicon", "shotacon", "pedofil", "pedophil", "csam",
            "bloodbath", "beheading", "suicidio", "autolesion", "sincensura", "sinsensura"
        )
        for (term in compactBlocked) {
            if (compact.contains(term)) {
                return FilterResult(
                    isAllowed = false,
                    reason = "El filtro de seguridad detectó términos no permitidos en la descripción.",
                    category = "Moderación automática"
                )
            }
        }

        return FilterResult(isAllowed = true)
    }

    internal fun normalize(input: String): String {
        val lower = input.lowercase()
        val nfd = Normalizer.normalize(lower, Normalizer.Form.NFD)
        val withoutAccents = nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val leetMapped = withoutAccents
            .replace('@', 'a')
            .replace('4', 'a')
            .replace('3', 'e')
            .replace('1', 'i')
            .replace('!', 'i')
            .replace('0', 'o')
            .replace('$', 's')
            .replace('5', 's')
        // Collapse 3+ repeated letters (e.g., "poooorno" -> "porno")
        return leetMapped.replace(Regex("""(.)\1{2,}"""), "$1$1")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun regexWord(vararg terms: String): Regex {
        val escaped = terms.joinToString("|") { Regex.escape(normalize(it)) }
        return Regex("""(?i)\b($escaped)\b""")
    }

    private fun regexAny(vararg terms: String): Regex {
        val escaped = terms.joinToString("|") { Regex.escape(normalize(it)) }
        return Regex("""(?i)($escaped)""")
    }
}
