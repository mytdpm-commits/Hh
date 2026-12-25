package com.example.core

sealed interface VoiceCommandAction {
    data object Greet : VoiceCommandAction
    data object Listen : VoiceCommandAction
    data object Stop : VoiceCommandAction
    data object Repeat : VoiceCommandAction
    data object Help : VoiceCommandAction
    data class RememberSuggestion(val content: String, val isReminder: Boolean) : VoiceCommandAction
    data class QueryAi(val text: String) : VoiceCommandAction
}

data class BuiltInVoiceCommand(
    val phraseTe: String,
    val phraseEn: String,
    val descriptionTe: String,
    val actionKey: String
)

data class TermuxSnippet(
    val title: String,
    val descriptionTe: String,
    val command: String
)

object TeluguCommandRouter {
    val builtInCommands = listOf(
        BuiltInVoiceCommand(
            phraseTe = "హాయ్ జార్విస్",
            phraseEn = "Hi Jarvis",
            descriptionTe = "జార్విస్‌కు నమస్కారం చెప్పి సిద్ధంగా ఉంచుతుంది",
            actionKey = "greet"
        ),
        BuiltInVoiceCommand(
            phraseTe = "జార్విస్ విను",
            phraseEn = "Jarvis Listen",
            descriptionTe = "వాయిస్ వినడాన్ని వెంటనే ప్రారంభిస్తుంది",
            actionKey = "listen"
        ),
        BuiltInVoiceCommand(
            phraseTe = "జార్విస్ ఆపు",
            phraseEn = "Jarvis Stop",
            descriptionTe = "మాట్లాడటం మరియు వినడాన్ని తక్షణమే ఆపుతుంది",
            actionKey = "stop"
        ),
        BuiltInVoiceCommand(
            phraseTe = "జార్విస్ మళ్లీ చెప్పు",
            phraseEn = "Jarvis Repeat",
            descriptionTe = "చివరి సమాధానాన్ని మళ్లీ తెలుగులో చదువుతుంది",
            actionKey = "repeat"
        ),
        BuiltInVoiceCommand(
            phraseTe = "జార్విస్ సహాయం చేయి",
            phraseEn = "Jarvis Help",
            descriptionTe = "అందుబాటులో ఉన్న వాయిస్ ఆదేశాలను చూపుతుంది",
            actionKey = "help"
        )
    )

    val termuxSnippets = listOf(
        TermuxSnippet(
            title = "Install Termux:API Package",
            descriptionTe = "Vivo X200 Pro లో Termux:API వాయిస్ టూల్స్ ఇన్‌స్టాల్ చేయండి",
            command = "pkg update && pkg install termux-api"
        ),
        TermuxSnippet(
            title = "Telugu Speech-to-Text",
            descriptionTe = "Termux నుండి తెలుగు వాయిస్ గుర్తింపు ప్రారంభించండి",
            command = "termux-speech-to-text"
        ),
        TermuxSnippet(
            title = "Telugu Text-to-Speech",
            descriptionTe = "తెలుగు వాక్యాన్ని Termux ద్వారా చదివించండి",
            command = "termux-tts-speak -l te -r 1.0 \"నమస్కారం సర్, నేను జార్విస్.\""
        ),
        TermuxSnippet(
            title = "Check Battery Status",
            descriptionTe = "Vivo X200 Pro బ్యాటరీ సమాచారం తెలుసుకోండి",
            command = "termux-battery-status"
        )
    )

    fun route(rawInput: String): VoiceCommandAction {
        val text = rawInput.trim()
        val lower = text.lowercase()

        if (lower in listOf("జార్విస్ ఆపు", "ఆపు", "stop", "jarvis stop", "quiet", "silence") ||
            lower.contains("జార్విస్ ఆపు") ||
            lower.contains("మాట్లాడటం ఆపు")
        ) {
            return VoiceCommandAction.Stop
        }

        if (lower in listOf("జార్విస్ మళ్లీ చెప్పు", "మళ్లీ చెప్పు", "repeat", "jarvis repeat", "say again") ||
            lower.contains("మళ్లీ చెప్పు") ||
            lower.contains("మళ్ళీ చెప్పు")
        ) {
            return VoiceCommandAction.Repeat
        }

        if (lower in listOf("జార్విస్ సహాయం చేయి", "సహాయం", "help", "jarvis help") ||
            lower.contains("జార్విస్ సహాయం")
        ) {
            return VoiceCommandAction.Help
        }

        if (lower in listOf("జార్విస్ విను", "వినడం ప్రారంభించు", "jarvis listen", "listen")) {
            return VoiceCommandAction.Listen
        }

        if (lower in listOf("హాయ్ జార్విస్", "హలో జార్విస్", "నమస్కారం జార్విస్", "hi jarvis", "hello jarvis", "hey jarvis")) {
            return VoiceCommandAction.Greet
        }

        val rememberPrefixes = listOf(
            "గుర్తుంచుకో", "సేవ్ చేయి", "నాకు గుర్తు చేయి", "రిమైండ్ చేయి",
            "remember that", "remember", "remind me to", "remind me"
        )
        for (prefix in rememberPrefixes) {
            if (lower.startsWith(prefix)) {
                val remainder = text.substring(prefix.length).trim(' ', ':', ',', '-', '.')
                if (remainder.isNotBlank()) {
                    val isReminder = prefix.contains("గుర్తు చేయి") ||
                        prefix.contains("రిమైండ్") ||
                        prefix.contains("remind")
                    return VoiceCommandAction.RememberSuggestion(remainder, isReminder)
                }
            }
        }

        return VoiceCommandAction.QueryAi(text)
    }

    /**
     * Removes Markdown syntax, fenced code blocks, and raw URLs so Android TTS
     * reads responses naturally in Telugu without pronouncing punctuation noise.
     */
    fun stripFormattingForSpeech(rawText: String): String {
        return rawText
            .replace(Regex("```[\\s\\S]*?```"), " కోడ్ బ్లాక్ స్క్రీన్‌పై చూపబడింది. ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\[నమూనా ప్రతిస్పందన[^\\]]*\\]\\s*"), "")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .replace(Regex("#+\\s*"), "")
            .replace(Regex("https?://\\S+"), "లింక్")
            .replace(Regex("[•▪◦*_~<>|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
