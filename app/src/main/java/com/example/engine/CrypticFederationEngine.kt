package com.example.engine

import com.example.model.BridgeChallengeState
import com.example.model.BrowserApprovalItem
import com.example.model.BrowserCapabilityRule
import com.example.model.CrypticAuditEvent
import com.example.model.McpSessionEntry
import com.example.model.ServiceEndpointDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object CrypticFederationEngine {

    val REMOVED_ASSUMPTIONS = listOf(
        "Port 8768 unverified health-probe assumption removed in CRYPTIC v0.9.3; all clients resolve via canonical registry."
    )

    val SERVICES = listOf(
        ServiceEndpointDescriptor(
            id = "cryptic_express",
            name = "CRYPTIC Gateway & UI Host",
            port = 3000,
            protocol = "HTTP/1.1",
            transport = "same-origin-gateway",
            origin = "http://127.0.0.1:3000",
            publicExposure = "hosted_gateway",
            healthPath = "/api/cryptic/status",
            notes = "Canonical gateway port 3000 with MCP HTTP transport."
        ),
        ServiceEndpointDescriptor(
            id = "cryptic_bridge",
            name = "CRYPTIC Local Bridge Federation Agent",
            port = 7331,
            protocol = "HTTPS / HMAC-SHA-256",
            transport = "outbound-https-hmac",
            origin = "http://127.0.0.1:7331",
            publicExposure = "localhost_outbound_only",
            healthPath = "/api/bridge/health",
            notes = "Outbound authenticated HMAC challenge-response agent; never publicly exposed."
        ),
        ServiceEndpointDescriptor(
            id = "axs_rust_engine",
            name = "AXS Rust Accessibility & Solver Engine",
            port = 8767,
            protocol = "HTTP / IPC",
            transport = "local-loopback",
            origin = "http://127.0.0.1:8767",
            publicExposure = "local_loopback_only",
            healthPath = "/health",
            notes = "Registered local AXS Rust engine port (8767). Replaces prior erroneous 8768 probe."
        ),
        ServiceEndpointDescriptor(
            id = "cryptic_api_upstream",
            name = "Cryptic News Upstream Control API",
            port = null,
            protocol = "HTTPS",
            transport = "direct-https-probe",
            origin = "https://api.crypticnews.org",
            publicExposure = "external_upstream",
            healthPath = "/status",
            notes = "Canonical upstream CRYPTIC telemetry control endpoint."
        )
    )

    val BROWSER_RULES = listOf(
        BrowserCapabilityRule("cap_read_dom", "dom.accessibility.snapshot", "READ_ONLY", false, "Inspect semantic landmarks and WCAG contrast tree"),
        BrowserCapabilityRule("cap_nav_vfs", "vfs.path.inspect", "READ_ONLY", false, "Read active Virtual File System node metadata"),
        BrowserCapabilityRule("cap_exec_bus", "joiner.bus.dispatch", "INTERACTIVE", true, "Execute chained multi-pane CLI command across terminals"),
        BrowserCapabilityRule("cap_bridge_verify", "bridge.hmac.commit", "PRIVILEGED", true, "Commit signed device challenge receipt to federation ledger")
    )

    private val usedNonces = mutableSetOf<String>()

    suspend fun probeUpstreamStatus(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://api.crypticnews.org/status")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "TerminalMesh-CRYPTIC/0.9.3")
            }
            val code = conn.responseCode
            val body = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
            }.getOrDefault("")
            conn.disconnect()
            if (code in 200..299) {
                true to "HTTP $code OK: ${body.take(180).ifEmpty { "Upstream online" }}"
            } else {
                false to "HTTP $code from api.crypticnews.org: ${body.take(140)}"
            }
        } catch (e: Exception) {
            false to "Upstream unreachable: ${e.javaClass.simpleName} (${e.message ?: "network error"})"
        }
    }

    fun issueBridgeChallenge(deviceId: String): BridgeChallengeState {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val nonceHex = bytes.joinToString("") { "%02x".format(it) }
        val challengeId = "chl_${System.currentTimeMillis()}"
        val hmac = computeHmacSha256("$challengeId:$nonceHex:$deviceId", "cryptic-v093-android-bridge-key")
        return BridgeChallengeState(
            challengeId = challengeId,
            nonceHex = nonceHex,
            hmacDigest = hmac,
            verified = false,
            receiptToken = "",
            deviceId = deviceId
        )
    }

    fun verifyBridgeChallenge(state: BridgeChallengeState): Result<BridgeChallengeState> {
        if (state.challengeId.isBlank() || state.nonceHex.isBlank()) {
            return Result.failure(IllegalStateException("Issue a bridge challenge before verifying."))
        }
        if (usedNonces.contains(state.nonceHex)) {
            return Result.failure(IllegalStateException("Replay detected: nonce ${state.nonceHex.take(10)} already consumed."))
        }
        val expected = computeHmacSha256(
            "${state.challengeId}:${state.nonceHex}:${state.deviceId}",
            "cryptic-v093-android-bridge-key"
        )
        if (expected != state.hmacDigest) {
            return Result.failure(IllegalStateException("HMAC-SHA256 verification failed."))
        }
        usedNonces.add(state.nonceHex)
        val receipt = "rcpt_hmac_${expected.take(16)}"
        return Result.success(state.copy(verified = true, receiptToken = receipt))
    }

    private fun computeHmacSha256(payload: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(payload.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun createOperatorMcpSession(): McpSessionEntry {
        return McpSessionEntry(
            sessionId = "mcp_sess_${System.currentTimeMillis().toString(36)}",
            clientName = "Workstation-Android-Operator",
            protocolVersion = "2025-03-26",
            scopes = listOf("cryptic:read", "telemetry:read", "bridge:read", "audit:read"),
            status = "ACTIVE"
        )
    }

    fun executeMcpTool(toolName: String): String {
        return when (toolName) {
            "cryptic_status" -> """{"jsonrpc":"2.0","result":{"registryVersion":"0.9.3","ports":[3000,7331,8767],"removed":[8768],"status":"ok"}}"""
            "cryptic_registry" -> """{"jsonrpc":"2.0","result":{"services":4,"upstream":"https://api.crypticnews.org","transport":"outbound-https-hmac"}}"""
            "telemetry_snapshot" -> """{"jsonrpc":"2.0","result":{"overlapRate":98.12,"activeNodes":14,"wcag":"AAA"}}"""
            else -> """{"jsonrpc":"2.0","error":{"code":-32601,"message":"Unknown tool: $toolName"}}"""
        }
    }

    fun initialApprovals(): List<BrowserApprovalItem> = listOf(
        BrowserApprovalItem(
            id = "appr_1",
            actionName = "joiner.bus.dispatch",
            targetOrigin = "http://127.0.0.1:3000",
            status = "PENDING",
            timestamp = nowTs()
        ),
        BrowserApprovalItem(
            id = "appr_2",
            actionName = "bridge.hmac.commit",
            targetOrigin = "http://127.0.0.1:7331",
            status = "PENDING",
            timestamp = nowTs()
        )
    )

    fun auditEvent(subsystem: String, message: String, status: String = "OK"): CrypticAuditEvent {
        return CrypticAuditEvent(
            id = "aud_${System.nanoTime()}",
            timestamp = nowTs(),
            subsystem = subsystem,
            message = message,
            status = status
        )
    }

    private fun nowTs(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
}
