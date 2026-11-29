package com.example.engine

import com.example.model.ArbitrageOpportunity
import com.example.model.OrderBookLevel
import com.example.model.OrderBookSnapshot
import com.example.model.PaperTradeResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

object ArbitrageEngine {

    private val basePairs = listOf(
        Triple("BTC-USDT", "Kraken", "Coinbase") to 94250.0,
        Triple("ETH-USDT", "Binance", "Kraken") to 3320.0,
        Triple("SOL-USDT", "OKX", "Coinbase") to 198.4,
        Triple("AVAX-USDT", "Bybit", "Binance") to 42.85
    )

    fun scanSpreads(rng: Random = Random.Default): List<ArbitrageOpportunity> {
        return basePairs.mapIndexed { idx, (meta, anchor) ->
            val (pair, buyEx, sellEx) = meta
            val jitter = (rng.nextDouble() - 0.35) * 0.008
            val buyPrice = anchor * (1.0 + jitter)
            val rawSpreadBps = 18.0 + rng.nextDouble() * 44.0
            val sellPrice = buyPrice * (1.0 + rawSpreadBps / 10_000.0)
            val feesBps = 12.0 + (idx % 2) * 3.0
            val slippageBps = 4.5 + rng.nextDouble() * 6.0
            val netSpreadBps = rawSpreadBps - feesBps - slippageBps
            val notionalUsd = 10_000.0
            val estProfit = (netSpreadBps / 10_000.0) * notionalUsd
            ArbitrageOpportunity(
                id = "arb_${pair.lowercase()}_$idx",
                pair = pair,
                buyExchange = buyEx,
                sellExchange = sellEx,
                buyPrice = buyPrice,
                sellPrice = sellPrice,
                grossSpreadBps = (rawSpreadBps * 100.0).roundToInt() / 100.0,
                feesBps = feesBps,
                slippageBps = (slippageBps * 100.0).roundToInt() / 100.0,
                netSpreadBps = (netSpreadBps * 100.0).roundToInt() / 100.0,
                estimatedProfitUsd = (estProfit * 100.0).roundToInt() / 100.0,
                profitable = netSpreadBps > 0.0
            )
        }
    }

    fun buildOrderBook(opp: ArbitrageOpportunity): OrderBookSnapshot {
        val mid = (opp.buyPrice + opp.sellPrice) / 2.0
        val step = mid * 0.0004
        val bids = (1..5).map { level ->
            OrderBookLevel(
                price = mid - step * level,
                size = ((6 - level) * 1.35 + (level % 2) * 0.4)
            )
        }
        val asks = (1..5).map { level ->
            OrderBookLevel(
                price = mid + step * level,
                size = ((6 - level) * 1.2 + (level % 3) * 0.35)
            )
        }
        return OrderBookSnapshot(pair = opp.pair, bids = bids, asks = asks)
    }

    fun executePaperTrade(opp: ArbitrageOpportunity, rng: Random = Random.Default): PaperTradeResult {
        val latency = 18 + rng.nextInt(38)
        val driftBps = (rng.nextDouble() - 0.4) * 3.5
        val realizedNet = opp.netSpreadBps - driftBps
        val realizedUsd = (realizedNet / 10_000.0) * 10_000.0
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        return PaperTradeResult(
            id = "ptr_${System.currentTimeMillis()}_${rng.nextInt(100, 999)}",
            pair = opp.pair,
            timestamp = ts,
            netSpreadBps = (realizedNet * 100.0).roundToInt() / 100.0,
            simulatedLatencyMs = latency,
            realizedProfitUsd = (realizedUsd * 100.0).roundToInt() / 100.0,
            status = if (realizedUsd > 0) "FILLED_PROFIT" else "FILLED_SLIPPAGE"
        )
    }
}
