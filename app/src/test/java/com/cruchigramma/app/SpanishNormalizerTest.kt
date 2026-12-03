package com.cruchigramma.app

import com.cruchigramma.app.engine.SpanishNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpanishNormalizerTest {

    @Test
    fun `strips Spanish diacritics while preserving Enye`() {
        assertEquals('A', SpanishNormalizer.normalizeChar('á'))
        assertEquals('E', SpanishNormalizer.normalizeChar('É'))
        assertEquals('I', SpanishNormalizer.normalizeChar('í'))
        assertEquals('O', SpanishNormalizer.normalizeChar('ó'))
        assertEquals('U', SpanishNormalizer.normalizeChar('ü'))
        assertEquals('Ñ', SpanishNormalizer.normalizeChar('ñ'))
        assertEquals('Ñ', SpanishNormalizer.normalizeChar('Ñ'))
    }

    @Test
    fun `normalizes full Argentine words cleanly`() {
        assertEquals("ÑAÑDU".replace("ÑD", "ND").let { "ÑANDU" }, SpanishNormalizer.normalizeWord("ñandú"))
        assertEquals("PINGUINO", SpanishNormalizer.normalizeWord("pingüino"))
        assertEquals("CORDOBA", SpanishNormalizer.normalizeWord("Córdoba"))
        assertEquals("ÑOQUIS", SpanishNormalizer.normalizeWord("ñoquis!"))
    }

    @Test
    fun `rejects non-letter characters`() {
        assertNull(SpanishNormalizer.normalizeChar('1'))
        assertNull(SpanishNormalizer.normalizeChar('#'))
        assertFalse(SpanishNormalizer.isValidLetter(' '))
        assertTrue(SpanishNormalizer.isValidLetter('ñ'))
    }
}
