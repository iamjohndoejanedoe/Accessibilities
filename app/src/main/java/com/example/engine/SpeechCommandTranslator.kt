package com.example.engine

import com.example.model.TerminalPaneId
import com.example.model.VoiceParsedResult

object SpeechCommandTranslator {

    private val DIGIT_WORDS = mapOf(
        "zero" to "0", "oh" to "0", "one" to "1", "two" to "2", "three" to "3",
        "four" to "4", "five" to "5", "six" to "6", "seven" to "7", "eight" to "8", "nine" to "9",
        "alpha" to "a", "bravo" to "b", "charlie" to "c", "delta" to "d", "echo" to "e", "foxtrot" to "f"
    )

    fun translate(transcript: String, defaultPane: TerminalPaneId = TerminalPaneId.CODEX): VoiceParsedResult {
        val raw = transcript.trim()
        if (raw.isEmpty()) {
            return VoiceParsedResult("", "", "", defaultPane, "Empty speech input")
        }

        var working = raw.lowercase()
            .replace("zero x ", "0x")
            .replace("hex ", "0x")
            .replace(" forward slash ", "/")
            .replace(" slash ", "/")
            .replace(" dash ", "-")
            .replace(" hyphen ", "-")
            .replace(" dot ", ".")
            .replace(" period ", ".")
            .replace(" at ", "@")

        var targetPane = defaultPane
        when {
            working.startsWith("codex ") -> {
                targetPane = TerminalPaneId.CODEX
                working = working.removePrefix("codex ").trim()
            }
            working.startsWith("gemini ") -> {
                targetPane = TerminalPaneId.GEMINI
                working = working.removePrefix("gemini ").trim()
            }
            working.startsWith("amazon q ") -> {
                targetPane = TerminalPaneId.AMAZONQ
                working = working.removePrefix("amazon q ").trim()
            }
            working.startsWith("amazonq ") -> {
                targetPane = TerminalPaneId.AMAZONQ
                working = working.removePrefix("amazonq ").trim()
            }
            working.startsWith("terminal one ") -> {
                targetPane = TerminalPaneId.DRIVE_T1
                working = working.removePrefix("terminal one ").trim()
            }
            working.startsWith("terminal two ") -> {
                targetPane = TerminalPaneId.MERKLE_T2
                working = working.removePrefix("terminal two ").trim()
            }
        }

        val tokens = working.split(Regex("\\s+")).map { tok ->
            DIGIT_WORDS[tok] ?: tok
        }
        val normalized = tokens.joinToString(" ")

        val cli = when {
            normalized.startsWith("solve ") -> {
                val arg = normalized.removePrefix("solve ").replace(" ", "")
                "solve $arg"
            }
            normalized.startsWith("github ") -> {
                val arg = normalized.removePrefix("github ").replace(" ", "")
                "github $arg"
            }
            normalized.startsWith("ask ") -> {
                targetPane = TerminalPaneId.GEMINI
                normalized
            }
            normalized.contains("vision") || normalized.contains("camera") || normalized.contains("screenshot") -> "vision"
            normalized.contains("rubik") || normalized.contains("sparsebundle") -> "rubik"
            normalized.contains("inverse") -> "inverse"
            normalized.contains("setting") -> "/settings"
            normalized.contains("clear") -> "clear"
            normalized.contains("status") -> "status"
            normalized.contains("help") -> "help"
            else -> normalized
        }

        return VoiceParsedResult(
            rawTranscript = raw,
            normalizedText = normalized,
            command = cli,
            targetPane = targetPane,
            confidenceNote = "Routed to ${targetPane.label}"
        )
    }
}
