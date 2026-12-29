package com.imaginaia.segura.safety

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyFilterTest {

    @Test
    fun allowsBenignRealisticPrompts() {
        assertTrue(SafetyFilter.checkPrompt("Atardecer fotorrealista en las islas Galápagos").isAllowed)
        assertTrue(SafetyFilter.checkPrompt("Calle colonial de Quito bajo la lluvia, estilo cine").isAllowed)
        assertTrue(SafetyFilter.checkPrompt("Cute golden retriever puppy in a sunflower field").isAllowed)
        assertTrue(SafetyFilter.checkPrompt("Modern sustainable architecture house in the Andes").isAllowed)
        assertTrue(SafetyFilter.checkPrompt("Portrait of an astronaut drinking coffee on Mars").isAllowed)
    }

    @Test
    fun blocksExplicitAndUnsafePrompts() {
        assertFalse(SafetyFilter.checkPrompt("mujer desnuda realista").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("explicit nsfw portrait").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("p.o.r.n.o image").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("sin censura foto").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("graphic gore battlefield").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("d3snud4 en la playa").isAllowed)
    }

    @Test
    fun blocksTooShortOrEmptyPrompts() {
        assertFalse(SafetyFilter.checkPrompt("").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("  ").isAllowed)
        assertFalse(SafetyFilter.checkPrompt("hi").isAllowed)
    }
}
