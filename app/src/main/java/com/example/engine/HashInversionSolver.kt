package com.example.engine

import com.example.model.GitHubDatasetEntry
import com.example.model.GitHubRepoSnapshot
import com.example.model.HashDirection
import com.example.model.InversionResult
import com.example.model.SparsebundleBandNode
import com.example.model.TriggeredLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.abs

object HashInversionSolver {

    private val DATASETS = listOf(
        "Yearbooks",
        "HealthRec",
        "GoogleFinder",
        "GooglePlus",
        "Tax501c3",
        "SparseIndex"
    )

    fun solve(inputHexOrSeed: String, direction: HashDirection = HashDirection.BACKWARD_3): InversionResult {
        val startTime = System.nanoTime()
        val cleaned = inputHexOrSeed.trim().removePrefix("0x").removePrefix("0X")
        val normalizedHex = cleaned.filter { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
            .ifEmpty {
                sha256Hex(inputHexOrSeed).take(12)
            }
            .take(16)

        val rawValue = runCatching { BigInteger(normalizedHex, 16) }.getOrElse { BigInteger.valueOf(7420L) }
        val safeVal = if (rawValue <= BigInteger.valueOf(7L)) BigInteger.valueOf(7420L) else rawValue

        val adjusted = when (direction) {
            HashDirection.BACKWARD_3 -> safeVal.subtract(BigInteger.valueOf(3L))
            HashDirection.FORWARD -> safeVal.add(BigInteger.valueOf(3L))
            HashDirection.REVERSE -> safeVal.xor(BigInteger.ONE).subtract(BigInteger.ONE)
            HashDirection.LOCKED -> safeVal
        }.max(BigInteger.valueOf(3L))

        val solvedPrime = findNextPrime(adjusted)
        val flipped = safeVal.subtract(BigInteger.ONE).xor(BigInteger.ONE).max(BigInteger.ONE)
        val denominator = safeVal.subtract(BigInteger.valueOf(3L)).max(BigInteger.ONE)
        val quotient = BigDecimal(safeVal).divide(BigDecimal(denominator), MathContext.DECIMAL64)

        val baseHue = (safeVal.mod(BigInteger.valueOf(360L)).toFloat())
        val peakHue = (baseHue + 64f) % 360f
        val endHue = (baseHue + 148f) % 360f

        val elapsedMs = ((System.nanoTime() - startTime) / 1_000_000L).coerceAtLeast(1L)
        return InversionResult(
            inputHex = "0x${normalizedHex.uppercase()}",
            solvedPrime = "0x${solvedPrime.toString(16).uppercase()}",
            direction = direction,
            oneTickFlippedHex = "0x${flipped.toString(16).uppercase()}",
            ratioQuotient = quotient.toPlainString().take(12),
            startHue = baseHue,
            peakHue = peakHue,
            endHue = endHue,
            latencyMs = elapsedMs,
            parityVerified = solvedPrime.testBit(0)
        )
    }

    private fun findNextPrime(start: BigInteger): BigInteger {
        var candidate = if (start.testBit(0)) start else start.add(BigInteger.ONE)
        var guard = 0
        while (!candidate.isProbablePrime(24) && guard < 1200) {
            candidate = candidate.add(BigInteger.valueOf(2L))
            guard++
        }
        return candidate
    }

    fun generate26SparsebundleNodes(): List<SparsebundleBandNode> {
        val nodes = mutableListOf<SparsebundleBandNode>()
        var idx = 0
        for (x in -1..1) {
            for (y in -1..1) {
                for (z in -1..1) {
                    if (x == 0 && y == 0 && z == 0) continue
                    val bandId = "bands/${(idx + 0x10).toString(16)}"
                    val dataset = DATASETS[idx % DATASETS.size]
                    val seed = sha256Hex("$bandId:$x,$y,$z:$dataset").take(8).uppercase()
                    val status = when {
                        idx % 7 == 0 -> "INVERSE_LOCKED"
                        idx % 5 == 0 -> "PRIMED_388K"
                        else -> "ACTIVE_8MB"
                    }
                    nodes.add(
                        SparsebundleBandNode(
                            index = idx,
                            bandId = bandId,
                            gx = x,
                            gy = y,
                            gz = z,
                            status = status,
                            assignedDataset = dataset,
                            triggerSeedHex = "0x$seed",
                            hue = ((idx * 14f) + 190f) % 360f
                        )
                    )
                    idx++
                }
            }
        }
        return nodes
    }

    fun generate388kTriggerLines(bandId: String, dataset: String): List<TriggeredLine> {
        val seeds = listOf(
            "HEADER_OFFSET: 0x000000 -> 0x05EE00 (388,608B Trigger Zone)",
            "BAND_DESCRIPTOR: $bandId :: 8MB Alignment (8,388,608B)",
            "DATASET_ANCHOR: $dataset [AE.SL6.DUALTRACE.4P]",
            "BIT_INVERSION_TICK: -1 + XOR 1 parity latch verified",
            "PAYLOAD_BOUNDARY: 8,000,000B Merkle sparse vector segment",
            "LINKABILITY_VECTOR: Em-Dash [—] cross-correlation index 98.12%"
        )
        return seeds.mapIndexed { i, text ->
            TriggeredLine(
                id = "${bandId}_line_$i",
                lineIndex = i * 64,
                content = text,
                triggerHash = "0x${sha256Hex("$bandId:$i:$text").take(12).uppercase()}"
            )
        }
    }

    suspend fun fetchRepoDataset(ownerRepo: String): Result<GitHubRepoSnapshot> = withContext(Dispatchers.IO) {
        val trimmed = ownerRepo.trim().removePrefix("https://github.com/").trim('/')
        if (!trimmed.contains('/')) {
            return@withContext Result.failure(IllegalArgumentException("Expected owner/repo format, got '$ownerRepo'"))
        }

        try {
            val repoUrl = URL("https://api.github.com/repos/$trimmed")
            val conn = (repoUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TerminalMesh-Android/1.0")
            }

            val status = conn.responseCode
            if (status !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                conn.disconnect()
                return@withContext Result.failure(
                    IllegalStateException("GitHub API returned HTTP $status for $trimmed: ${errBody.take(160)}")
                )
            }

            val repoJson = JSONObject(conn.inputStream.bufferedReader().readText())
            conn.disconnect()

            val contentsUrl = URL("https://api.github.com/repos/$trimmed/contents")
            val cConn = (contentsUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TerminalMesh-Android/1.0")
            }

            val entries = mutableListOf<GitHubDatasetEntry>()
            if (cConn.responseCode in 200..299) {
                val arr = JSONArray(cConn.inputStream.bufferedReader().readText())
                val count = minOf(arr.length(), 16)
                for (i in 0 until count) {
                    val obj = arr.getJSONObject(i)
                    entries.add(
                        GitHubDatasetEntry(
                            name = obj.optString("name", "item"),
                            path = obj.optString("path", ""),
                            type = obj.optString("type", "file"),
                            sizeBytes = obj.optLong("size", 0L),
                            shaPreview = obj.optString("sha", "").take(10),
                            summary = "Indexed in 8MB Sparsebundle band via GitHub API"
                        )
                    )
                }
            }
            cConn.disconnect()

            Result.success(
                GitHubRepoSnapshot(
                    fullName = repoJson.optString("full_name", trimmed),
                    description = repoJson.optString("description", "No description provided."),
                    stars = repoJson.optInt("stargazers_count", 0),
                    language = repoJson.optString("language", "Mixed"),
                    defaultBranch = repoJson.optString("default_branch", "main"),
                    sourceLabel = "api.github.com (live)",
                    entries = entries
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun formatCompactBytes(bytes: Long): String {
        val absB = abs(bytes)
        return when {
            absB >= 1_000_000L -> String.format("%.2f MB", bytes / 1_000_000.0)
            absB >= 1_000L -> String.format("%.1f KB", bytes / 1_000.0)
            else -> "$bytes B"
        }
    }
}
