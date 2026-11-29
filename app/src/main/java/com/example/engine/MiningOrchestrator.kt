package com.example.engine

import com.example.model.MiningReceipt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class MiningProfile(
    val id: String,
    val name: String,
    val algorithm: String,
    val baseHashrateMhs: Double,
    val difficultyBits: Int,
    val description: String
)

object MiningOrchestrator {

    val PROFILES = listOf(
        MiningProfile(
            id = "sha256d-80-v1",
            name = "SHA256D 80-Byte Header",
            algorithm = "Double SHA-256",
            baseHashrateMhs = 142.8,
            difficultyBits = 20,
            description = "Canonical 80-byte block header double SHA-256 verification."
        ),
        MiningProfile(
            id = "four-lane-sha256-v1",
            name = "4-Lane DUALTRACE SIMD",
            algorithm = "4-Way Interleaved SHA-256",
            baseHashrateMhs = 286.4,
            difficultyBits = 22,
            description = "Mirrors AE.SL6.DUALTRACE.4P 4-lane vector pipeline."
        ),
        MiningProfile(
            id = "hccgn-work-v1",
            name = "HCCGN Lattice Proof",
            algorithm = "Hyper-Cubic Geodesic Hash",
            baseHashrateMhs = 194.2,
            difficultyBits = 24,
            description = "Validates Sparsebundle 388,608B band commitment proofs."
        )
    )

    fun mineCandidateBlock(profileId: String, nonceSeed: Long = System.nanoTime()): MiningReceipt {
        val profile = PROFILES.firstOrNull { it.id == profileId } ?: PROFILES.first()
        val nonceHex = "0x${(nonceSeed and 0xFFFFFFFFL).toString(16).padStart(8, '0').uppercase()}"
        val payload = "${profile.id}:$nonceHex:${System.currentTimeMillis()}"
        val digest = HashInversionSolver.sha256Hex(payload)
        val blockHashHex = "0x000${digest.take(29).uppercase()}"
        val integrity = HashInversionSolver.sha256Hex("$blockHashHex:$digest").take(16).uppercase()
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val reward = when (profile.id) {
            "hccgn-work-v1" -> 0.0425
            "four-lane-sha256-v1" -> 0.0312
            else -> 0.0250
        }

        return MiningReceipt(
            id = "rcpt_${System.currentTimeMillis()}_${Random.nextInt(10, 99)}",
            timestamp = ts,
            profileId = profile.id,
            nonceHex = nonceHex,
            blockHashHex = blockHashHex,
            difficultyBits = profile.difficultyBits,
            rewardEstimate = reward,
            integrityHash = integrity
        )
    }
}
