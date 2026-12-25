package com.example.core

/**
 * Prevents passwords, API keys, tokens, and other sensitive credentials from
 * ever being persisted in local conversation history or structured memory.
 */
object SecretScrubber {
    private val secretPatterns = listOf(
        Regex("""AIza[0-9A-Za-z_\-]{20,}"""),
        Regex("""sk-[0-9A-Za-z_\-]{16,}"""),
        Regex("""xai-[0-9A-Za-z_\-]{16,}"""),
        Regex("""Bearer\s+[0-9A-Za-z._\-]{16,}""", RegexOption.IGNORE_CASE),
        Regex("""(?i)(gemini_api_key|voice_api_key|api[_\s-]?key|password|passcode|otp|secret[_\s-]?key)\s*[:=]\s*\S+"""),
        Regex("""(?i)(పాస్‌వర్డ్|పాస్వర్డ్|ఓటీపీ|api కీ)\s*[:=]?\s*\S{4,}""")
    )

    private val sensitiveHintKeywords = listOf(
        "password", "passcode", "pin", "otp", "bank", "account number",
        "card number", "cvv", "aadhaar", "pan card", "secret", "api key",
        "పాస్‌వర్డ్", "పాస్వర్డ్", "బ్యాంక్", "ఆధార్", "పిన్", "ఓటీపీ", "అడ్రస్", "ఫోన్ నంబర్"
    )

    fun containsCredential(text: String): Boolean {
        return secretPatterns.any { it.containsMatchIn(text) }
    }

    fun redactCredentials(text: String): String {
        var sanitized = text
        secretPatterns.forEach { regex ->
            sanitized = regex.replace(sanitized, "[REDACTED]")
        }
        return sanitized
    }

    fun looksSensitiveForMemory(text: String): Boolean {
        val lower = text.lowercase()
        return sensitiveHintKeywords.any { lower.contains(it) }
    }
}
