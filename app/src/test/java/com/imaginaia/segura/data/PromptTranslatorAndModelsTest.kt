package com.imaginaia.segura.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTranslatorAndModelsTest {

    @Test
    fun ordersSafeHordeModelsByLowestEta() {
        val stats = mapOf(
            "Juggernaut XL" to HordeModelStat("Juggernaut XL", workers = 4, etaSeconds = 600, queuedJobs = 120),
            "AlbedoBase XL (SDXL)" to HordeModelStat("AlbedoBase XL (SDXL)", workers = 7, etaSeconds = 350, queuedJobs = 200),
            "ICBINP - I Can't Believe It's Not Photography" to HordeModelStat("ICBINP - I Can't Believe It's Not Photography", workers = 4, etaSeconds = 60, queuedJobs = 20),
            "stable_diffusion" to HordeModelStat("stable_diffusion", workers = 6, etaSeconds = 9, queuedJobs = 5),
            "AlbedoBase XL 3.1" to HordeModelStat("AlbedoBase XL 3.1", workers = 0, etaSeconds = 0, queuedJobs = 0)
        )

        val ordered = SafeHordeModels.bestLiveOrder(stats)
        assertEquals("stable_diffusion", ordered[0])
        assertEquals("ICBINP - I Can't Believe It's Not Photography", ordered[1])
        assertEquals("AlbedoBase XL (SDXL)", ordered[2])
        assertEquals("Juggernaut XL", ordered[3])
        assertEquals("AlbedoBase XL 3.1", ordered.last())
    }

    @Test
    fun qualityPresetsHaveExpectedSteps() {
        assertEquals(16, QualityPreset.FAST.steps)
        assertEquals(24, QualityPreset.BALANCED.steps)
        assertEquals(32, QualityPreset.DETAIL.steps)
    }

    @Test
    fun safetyModelsExcludeKnownNsfwTerms() {
        SafeHordeModels.allSafeModelNames.forEach { name ->
            val lower = name.lowercase()
            assertFalse("Unexpected NSFW model name: $name", lower.contains("nsfw"))
            assertFalse("Unexpected Pony NSFW model name: $name", lower.contains("pony"))
        }
        assertTrue(SafeHordeModels.allSafeModelNames.contains("Juggernaut XL"))
    }
}
