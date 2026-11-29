package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.ArbitrageEngine
import com.example.model.ArbitrageOpportunity
import com.example.model.PaperTradeResult
import com.example.theme.TerminalColors

@Composable
fun ArbitrageScreen(
    opportunities: List<ArbitrageOpportunity>,
    selectedPair: ArbitrageOpportunity?,
    paperTrades: List<PaperTradeResult>,
    onScanSpreads: () -> Unit,
    onSelectPair: (ArbitrageOpportunity) -> Unit,
    onExecutePaperTrade: (ArbitrageOpportunity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ARBITRAGE TELEMETRY MATRIX", style = MaterialTheme.typography.titleMedium, color = TerminalColors.SkyNeon)
                Text("Live spread differentials & simulated execution", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextMuted)
            }
            Button(
                onClick = onScanSpreads,
                modifier = Modifier.heightIn(min = 48.dp).testTag("arb_scan_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = TerminalColors.SkyDeep)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Scan Spreads", style = MaterialTheme.typography.labelSmall)
            }
        }

        opportunities.forEach { opp ->
            val isSelected = selectedPair?.id == opp.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                    .border(1.5.dp, if (isSelected) TerminalColors.SkyNeon else TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                    .clickable { onSelectPair(opp) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${opp.pair} (${opp.buyExchange} -> ${opp.sellExchange})", style = MaterialTheme.typography.titleSmall, color = TerminalColors.TextPrimary)
                    Text(
                        text = "${opp.netSpreadBps} bps",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (opp.profitable) TerminalColors.EmeraldNeon else TerminalColors.RoseNeon
                    )
                }
                Text(
                    text = "Buy $${String.format("%.2f", opp.buyPrice)} | Sell $${String.format("%.2f", opp.sellPrice)} | Est +$${opp.estimatedProfitUsd}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalColors.TextSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gross ${opp.grossSpreadBps} - Fee ${opp.feesBps} - Slip ${opp.slippageBps}", style = MaterialTheme.typography.labelSmall, color = TerminalColors.TextMuted)
                    FilledTonalButton(
                        onClick = { onExecutePaperTrade(opp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Paper Trade", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        selectedPair?.let { pair ->
            val book = ArbitrageEngine.buildOrderBook(pair)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                    .border(1.dp, TerminalColors.SlateBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("ORDER BOOK DEPTH // ${book.pair}", style = MaterialTheme.typography.titleSmall, color = TerminalColors.AmberNeon)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BIDS", style = MaterialTheme.typography.labelSmall, color = TerminalColors.EmeraldNeon)
                        book.bids.forEach { lvl ->
                            Text("$${String.format("%.2f", lvl.price)} (${String.format("%.2f", lvl.size)})", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ASKS", style = MaterialTheme.typography.labelSmall, color = TerminalColors.RoseNeon)
                        book.asks.forEach { lvl ->
                            Text("$${String.format("%.2f", lvl.price)} (${String.format("%.2f", lvl.size)})", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextSecondary)
                        }
                    }
                }
            }
        }

        if (paperTrades.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TerminalColors.ObsidianDeep, RoundedCornerShape(10.dp))
                    .border(1.dp, TerminalColors.EmeraldNeon.copy(0.4f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("PAPER TRADE LEDGER", style = MaterialTheme.typography.titleSmall, color = TerminalColors.EmeraldNeon)
                paperTrades.take(6).forEach { t ->
                    Text("[${t.timestamp}] ${t.pair} ${t.status} · ${t.simulatedLatencyMs}ms · $${t.realizedProfitUsd}", style = MaterialTheme.typography.bodySmall, color = TerminalColors.TextPrimary)
                }
            }
        }
    }
}
