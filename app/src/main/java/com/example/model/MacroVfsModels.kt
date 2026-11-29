package com.example.model

data class TerminalMacro(
    val id: String,
    val name: String,
    val command: String,
    val description: String,
    val targetPane: TerminalPaneId = TerminalPaneId.CODEX,
    val createdAt: String
)

enum class VfsNodeType { DIR, FILE }

data class VfsNode(
    val id: String,
    val name: String,
    val path: String,
    val type: VfsNodeType,
    val content: String? = null,
    val linkedCommand: String? = null,
    val sizeBytes: Long = 0L
)

data class VfsNavigationHistory(
    val stack: List<String> = listOf("/workspace/vault"),
    val index: Int = 0
)

data class VoiceParsedResult(
    val rawTranscript: String,
    val normalizedText: String,
    val command: String,
    val targetPane: TerminalPaneId,
    val confidenceNote: String
)

data class InverseFunctionResult(
    val inputEquation: String,
    val evaluationY: Double,
    val inverseFormula: String,
    val evaluatedValue: String,
    val domainNotes: String,
    val geometricDescription: String,
    val ariaSummary: String,
    val htmlEquivalent: String,
    val samplePointsOriginal: List<Pair<Float, Float>>,
    val samplePointsInverse: List<Pair<Float, Float>>
)
