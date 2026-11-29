package com.example.model

enum class HashDirection { BACKWARD_3, FORWARD, REVERSE, LOCKED }

data class TriggeredLine(
    val id: String,
    val lineIndex: Int,
    val content: String,
    val triggerHash: String
)

data class InversionResult(
    val inputHex: String,
    val solvedPrime: String,
    val direction: HashDirection,
    val oneTickFlippedHex: String,
    val ratioQuotient: String,
    val startHue: Float,
    val peakHue: Float,
    val endHue: Float,
    val latencyMs: Long,
    val parityVerified: Boolean
)

data class GitHubDatasetEntry(
    val name: String,
    val path: String,
    val type: String,
    val sizeBytes: Long,
    val shaPreview: String,
    val summary: String
)

data class GitHubRepoSnapshot(
    val fullName: String,
    val description: String,
    val stars: Int,
    val language: String,
    val defaultBranch: String,
    val sourceLabel: String,
    val entries: List<GitHubDatasetEntry>
)

data class SparsebundleBandNode(
    val index: Int,
    val bandId: String,
    val gx: Int,
    val gy: Int,
    val gz: Int,
    val totalBytes: Long = 8_388_608L,
    val reservedTriggerBytes: Long = 388_608L,
    val payloadBytes: Long = 8_000_000L,
    val status: String,
    val assignedDataset: String,
    val triggerSeedHex: String,
    val hue: Float
)
