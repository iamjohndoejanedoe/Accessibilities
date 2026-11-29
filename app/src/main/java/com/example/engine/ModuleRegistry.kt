package com.example.engine

import com.example.model.ComputeModuleDescriptor

object ModuleRegistry {
    val MODULES = listOf(
        ComputeModuleDescriptor(
            id = "mod.arbitrage.core",
            name = "Cross-Venue Arbitrage Core",
            version = "1.4.2",
            category = "Financial Telemetry",
            health = "HEALTHY",
            description = "Monitors multi-exchange bid/ask spread differentials with fee & slippage modeling.",
            capabilities = listOf("spread.scan", "orderbook.depth", "paper.execute"),
            inputContract = "PairTickStream<BTC|ETH|SOL|AVAX>",
            outputContract = "EventEnvelope<ArbitrageOpportunity>",
            cpuWeightPct = 18,
            memoryMb = 64
        ),
        ComputeModuleDescriptor(
            id = "mod.mining.cryptic",
            name = "Cryptic Block & Hash Miner",
            version = "0.9.3",
            category = "Cryptographic Compute",
            health = "HEALTHY",
            description = "Executes sha256d-80-v1, 4-lane DUALTRACE, and HCCGN lattice block proofs.",
            capabilities = listOf("mine.candidate", "receipt.sign", "telemetry.pulse"),
            inputContract = "MiningProfileConfig",
            outputContract = "MiningReceipt<SHA-256>",
            cpuWeightPct = 42,
            memoryMb = 128
        ),
        ComputeModuleDescriptor(
            id = "mod.verification.hccgn",
            name = "HCCGN Hash Inversion Solver",
            version = "2.1.0",
            category = "Algebraic Inversion",
            health = "HEALTHY",
            description = "BigInteger prime inversion, 1-tick bit-flip parity lock, and 388,608B Sparsebundle binding.",
            capabilities = listOf("hash.invert", "bit.flip", "band.inspect"),
            inputContract = "HexSeed | SparsebundleBand",
            outputContract = "InversionResult<PrimeHex>",
            cpuWeightPct = 24,
            memoryMb = 96
        ),
        ComputeModuleDescriptor(
            id = "mod.accessibility.kernel",
            name = "WCAG AAA Accessibility Kernel",
            version = "3.0.1",
            category = "Assistive Telemetry",
            health = "HEALTHY",
            description = "Drives TextToSpeech vocalization, SpeechRecognizer CLI routing, and Zero-Motion states.",
            capabilities = listOf("tts.vocalize", "speech.cli", "aria.stream"),
            inputContract = "Transcript | Announcement",
            outputContract = "SpokenStream + CliCommand",
            cpuWeightPct = 9,
            memoryMb = 42
        ),
        ComputeModuleDescriptor(
            id = "mod.federation.mesh",
            name = "CRYPTIC v0.9.3 Federation Mesh",
            version = "0.9.3",
            category = "Network & MCP",
            health = "HEALTHY",
            description = "Canonical registry (3000/7331/8767), HMAC-SHA256 bridge challenges, and ChatGPT MCP RPC.",
            capabilities = listOf("registry.resolve", "bridge.hmac", "mcp.jsonrpc"),
            inputContract = "JsonRpcRequest | CrypticCommand",
            outputContract = "CrypticEnvelope<Signed>",
            cpuWeightPct = 12,
            memoryMb = 56
        )
    )
}
