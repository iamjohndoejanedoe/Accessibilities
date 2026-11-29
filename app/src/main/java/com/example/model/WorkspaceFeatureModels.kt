package com.example.model

data class ArbitrageOpportunity(
    val id: String,
    val pair: String,
    val buyExchange: String,
    val sellExchange: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val grossSpreadBps: Double,
    val feesBps: Double,
    val slippageBps: Double,
    val netSpreadBps: Double,
    val estimatedProfitUsd: Double,
    val profitable: Boolean
)

data class OrderBookLevel(
    val price: Double,
    val size: Double
)

data class OrderBookSnapshot(
    val pair: String,
    val bids: List<OrderBookLevel>,
    val asks: List<OrderBookLevel>
)

data class PaperTradeResult(
    val id: String,
    val pair: String,
    val timestamp: String,
    val netSpreadBps: Double,
    val simulatedLatencyMs: Int,
    val realizedProfitUsd: Double,
    val status: String
)

data class MiningReceipt(
    val id: String,
    val timestamp: String,
    val profileId: String,
    val nonceHex: String,
    val blockHashHex: String,
    val difficultyBits: Int,
    val rewardEstimate: Double,
    val integrityHash: String
)

data class MiningStateSnapshot(
    val status: String = "IDLE",
    val activeProfileId: String = "sha256d-80-v1",
    val hashrateMhs: Double = 0.0,
    val workerUtilizationPct: Int = 0,
    val blocksMined: Int = 0,
    val receipts: List<MiningReceipt> = emptyList()
)

data class ComputeModuleDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val category: String,
    val health: String,
    val description: String,
    val capabilities: List<String>,
    val inputContract: String,
    val outputContract: String,
    val cpuWeightPct: Int,
    val memoryMb: Int
)

data class ServiceEndpointDescriptor(
    val id: String,
    val name: String,
    val port: Int?,
    val protocol: String,
    val transport: String,
    val origin: String,
    val publicExposure: String,
    val healthPath: String,
    val notes: String
)

data class BridgeChallengeState(
    val challengeId: String = "",
    val nonceHex: String = "",
    val hmacDigest: String = "",
    val verified: Boolean = false,
    val receiptToken: String = "",
    val deviceId: String = "android-edge-node-01"
)

data class McpSessionEntry(
    val sessionId: String,
    val clientName: String,
    val protocolVersion: String,
    val scopes: List<String>,
    val status: String
)

data class BrowserCapabilityRule(
    val id: String,
    val actionName: String,
    val riskTier: String,
    val requiresApproval: Boolean,
    val description: String
)

data class BrowserApprovalItem(
    val id: String,
    val actionName: String,
    val targetOrigin: String,
    val status: String,
    val timestamp: String
)

data class CrypticAuditEvent(
    val id: String,
    val timestamp: String,
    val subsystem: String,
    val message: String,
    val status: String
)
