package com.cruchigramma.app.engine

object SpanishNormalizer {
    private const val VALID_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZÑ"

    fun normalizeChar(ch: Char): Char? {
        val mapped = when (ch.uppercaseChar()) {
            'Á', 'À', 'Â', 'Ä', 'Ã' -> 'A'
            'É', 'È', 'Ê', 'Ë' -> 'E'
            'Í', 'Ì', 'Î', 'Ï' -> 'I'
            'Ó', 'Ò', 'Ô', 'Ö', 'Õ' -> 'O'
            'Ú', 'Ù', 'Û', 'Ü' -> 'U'
            'Ñ' -> 'Ñ'
            else -> ch.uppercaseChar()
        }
        return if (mapped in VALID_CHARS) mapped else null
    }

    fun normalizeWord(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            normalizeChar(ch)?.let { sb.append(it) }
        }
        return sb.toString()
    }

    fun isValidLetter(ch: Char): Boolean = normalizeChar(ch) != null
}
