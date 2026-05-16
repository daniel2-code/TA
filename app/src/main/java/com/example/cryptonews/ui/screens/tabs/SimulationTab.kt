package com.example.cryptonews.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.data.model.MarketAsset
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.model.SimulationEntry
import com.example.cryptonews.data.model.SimulationPosition
import com.example.cryptonews.data.model.SimulationTotal
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SimulationTab(
    repository: CryptoNewsRepository,
    user: User? = null,
    onBack: () -> Unit = {}
) {
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Please login to use simulation", color = TextSecondary)
        }
        return
    }

    val scope = rememberCoroutineScope()
    val virtualBalance = user.virtualBalance
    val portfolioTotals by repository.getSimulationPortfolio(user.id).collectAsState(initial = emptyList())
    val openPositions by repository.getOpenPositions(user.id).collectAsState(initial = emptyList())
    val marketAssets by repository.getMarketOverview().collectAsState(initial = emptyList())
    val spotTradeHistory by repository.getSimulationEntries(user.id).collectAsState(initial = emptyList())
    val futuresHistory by repository.getFuturesHistory(user.id).collectAsState(initial = emptyList())
    
    // Level is now driven by goal completion, no gate needed
    // Plankton can trade BTC/ETH freely in Spot

    var selectedMarketTab by remember { mutableStateOf("Spot") } // "Spot" or "Futures"
    var selectedAsset by remember { mutableStateOf<MarketAsset?>(null) }
    var showTradeDialog by remember { mutableStateOf(false) }
    var showFuturesDialog by remember { mutableStateOf(false) }
    var tradeType by remember { mutableStateOf("BUY") }
    
    var showLockedDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    // Calculate Totals
    var spotAssetsValue = 0.0
    portfolioTotals.forEach { total ->
        val price = marketAssets.find { it.symbol == total.assetSymbol }?.priceUsd ?: 0.0
        spotAssetsValue += total.totalAmount * price
    }

    var futuresPnl = 0.0
    var futuresMargin = 0.0
    openPositions.forEach { pos ->
        val currentPrice = marketAssets.find { it.symbol == pos.assetSymbol }?.priceUsd ?: pos.entryPrice
        val priceDiff = if (pos.type == "LONG") currentPrice - pos.entryPrice else pos.entryPrice - currentPrice
        futuresPnl += priceDiff * pos.quantity
        futuresMargin += pos.margin
    }
    
    val totalAssetsValue = virtualBalance + spotAssetsValue + futuresMargin + futuresPnl

    Column(modifier = Modifier.fillMaxSize()) {
        // Clear Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Trading Simulation", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { showResetDialog = true }) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Reset Simulation", tint = Red400)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Balance Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Total Virtual Assets", color = TextPrimary, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "\$${String.format("%,.2f", totalAssetsValue)}",
                        color = TextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Breakdown
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Available Cash", color = TextMuted, fontSize = 12.sp)
                            Text("\$${String.format("%,.2f", virtualBalance)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Spot Assets", color = TextMuted, fontSize = 12.sp)
                            Text("\$${String.format("%,.2f", spotAssetsValue)}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Futures PnL", color = TextMuted, fontSize = 12.sp)
                            Text(
                                "${if (futuresPnl >= 0) "+" else ""}\$${String.format("%,.2f", futuresPnl)}", 
                                color = if (futuresPnl >= 0) Green400 else Red400, 
                                fontSize = 14.sp, 
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Market Tabs
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    FilterChip(
                        selected = selectedMarketTab == "Spot",
                        onClick = { selectedMarketTab = "Spot" },
                        label = { Text("Spot Market", modifier = Modifier.padding(horizontal = 8.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Purple700.copy(alpha = 0.2f),
                            selectedLabelColor = Purple700
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    
                    val userRole = user.role.lowercase()
                    val isFuturesUnlocked = userRole == "whale"
                    
                    FilterChip(
                        selected = selectedMarketTab == "Futures",
                        onClick = { 
                            if (isFuturesUnlocked) {
                                selectedMarketTab = "Futures" 
                            } else {
                                showLockedDialog = true
                            }
                        },
                        label = { 
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Futures Market", modifier = Modifier.padding(horizontal = 8.dp))
                                if (!isFuturesUnlocked) {
                                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(12.dp), tint = TextMuted)
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Purple700.copy(alpha = 0.2f),
                            selectedLabelColor = if (isFuturesUnlocked) Purple700 else TextMuted
                        )
                    )
                }
            }

            // Portfolio/Positions Section (Dynamic based on Tab)
            if (selectedMarketTab == "Spot") {
                item {
                    Text("Spot Holdings", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                if (portfolioTotals.isEmpty()) {
                    item(key = "empty_portfolio") {
                        Text("No spot assets. Buy some coins below!", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(portfolioTotals, key = { "portfolio_${it.assetSymbol}" }) { total ->
                        val currentPrice = marketAssets.find { it.symbol == total.assetSymbol }?.priceUsd ?: 0.0
                        Box {
                            GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(total.assetSymbol, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Text("${String.format("%.4f", total.totalAmount)} units", color = TextSecondary, fontSize = 12.sp)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("\$${String.format("%,.2f", total.totalAmount * currentPrice)}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                        Text("Price: \$${String.format("%,.2f", currentPrice)}", color = TextMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Spot Trade History
                item(key = "spot_history_header") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Trade History", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                if (spotTradeHistory.isEmpty()) {
                    item(key = "empty_spot_history") {
                        Text("No trade history yet.", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(spotTradeHistory.take(20), key = { "spot_hist_${it.id}" }) { entry ->
                        Box {
                            GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            entry.type,
                                            color = if (entry.type == "BUY") Green400 else Red400,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .background(
                                                    if (entry.type == "BUY") Green400.copy(alpha = 0.15f) else Red400.copy(alpha = 0.15f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(entry.assetSymbol, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${String.format("%.4f", entry.amount)} ${entry.assetSymbol}", color = TextPrimary, fontSize = 12.sp)
                                        Text("@ \$${String.format("%,.2f", entry.priceUsd)}", color = TextMuted, fontSize = 11.sp)
                                    }
                                }
                                val dateFormat = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault())
                                Text(dateFormat.format(java.util.Date(entry.timestamp)), color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            } else {
                item {
                    Text("Open Positions (Futures)", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                if (openPositions.isEmpty()) {
                    item(key = "empty_positions") {
                        Text("No open positions. Start trading futures below!", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(openPositions, key = { "pos_${it.id}" }) { pos ->
                        val currentPrice = marketAssets.find { it.symbol == pos.assetSymbol }?.priceUsd ?: pos.entryPrice
                        val priceDiff = if (pos.type == "LONG") currentPrice - pos.entryPrice else pos.entryPrice - currentPrice
                        val pnl = priceDiff * pos.quantity
                        val pnlPercent = (pnl / pos.margin) * 100

                        Box {
                            GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                pos.type, 
                                                color = if (pos.type == "LONG") Green400 else Red400, 
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("${pos.assetSymbol} ${pos.leverage}x", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "${if (pnl >= 0) "+" else ""}\$${String.format("%,.2f", pnl)}", 
                                                color = if (pnl >= 0) Green400 else Red400, 
                                                fontSize = 16.sp, 
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text("${String.format("%.2f", pnlPercent)}%", color = if (pnl >= 0) Green400 else Red400, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Margin", color = TextMuted, fontSize = 12.sp)
                                            Text("\$${String.format("%,.2f", pos.margin)}", color = TextPrimary, fontSize = 12.sp)
                                        }
                                        Column {
                                            Text("Entry Price", color = TextMuted, fontSize = 12.sp)
                                            Text("\$${String.format("%,.2f", pos.entryPrice)}", color = TextPrimary, fontSize = 12.sp)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Liq. Price", color = TextMuted, fontSize = 12.sp)
                                            Text("\$${String.format("%,.2f", pos.liquidationPrice)}", color = Red400, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    SmallButton(
                                        text = "Close Position",
                                        onClick = {
                                            scope.launch {
                                                repository.closeFuturesPosition(user.id, pos.id, currentPrice)
                                            }
                                        },
                                        type = BadgeType.PURPLE,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }

                // Futures Closed Positions History
                item(key = "futures_history_header") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Closed Positions History", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                if (futuresHistory.isEmpty()) {
                    item(key = "empty_futures_history") {
                        Text("No closed positions yet.", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(futuresHistory.take(20), key = { "fut_hist_${it.id}" }) { hist ->
                        Box {
                            GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                hist.type,
                                                color = if (hist.type == "LONG") Green400 else Red400,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .background(
                                                        if (hist.type == "LONG") Green400.copy(alpha = 0.15f) else Red400.copy(alpha = 0.15f),
                                                        RoundedCornerShape(4.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("${hist.assetSymbol} ${hist.leverage.toInt()}x", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "${if (hist.realizedPnl >= 0) "+" else ""}\$${String.format("%,.2f", hist.realizedPnl)}",
                                                color = if (hist.realizedPnl >= 0) Green400 else Red400,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Entry: \$${String.format("%,.2f", hist.entryPrice)}", color = TextMuted, fontSize = 11.sp)
                                        Text("Close: \$${String.format("%,.2f", hist.closePrice)}", color = TextMuted, fontSize = 11.sp)
                                    }
                                    val dateFormat = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault())
                                    Text(dateFormat.format(java.util.Date(hist.closedAt)), color = TextMuted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Market List
            item(key = "market_header") {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Markets", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            val currentRole = user.role.lowercase()

            items(marketAssets, key = { "market_${selectedMarketTab}_${it.symbol}" }) { asset ->
                val isAssetLocked = when (currentRole) {
                    "plankton" -> asset.symbol != "BTC" && asset.symbol != "ETH"
                    "dolphin" -> {
                        val index = marketAssets.indexOfFirst { it.symbol == asset.symbol }
                        index > 9
                    }
                    else -> false // whale = all unlocked
                }
                

                Box {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isAssetLocked) {
                                    showLockedDialog = true
                                } else {
                                    // Asset locked for current level
                                    selectedAsset = asset
                                    tradeType = "LONG"
                                    if (selectedMarketTab == "Spot") showTradeDialog = true else showFuturesDialog = true
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Symbol Icon Placeholder
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(if (isAssetLocked) WireframeGrayDark else Purple700, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(asset.symbol.take(1), color = WireframeWhite, fontWeight = FontWeight.Bold)
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    asset.name, 
                                    color = if (isAssetLocked) TextMuted else TextPrimary, 
                                    fontSize = 14.sp, 
                                    fontWeight = FontWeight.Medium
                                )
                                Text(asset.symbol, color = TextMuted, fontSize = 12.sp)
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$${String.format("%,.2f", asset.priceUsd)}", 
                                    color = if (isAssetLocked) TextMuted else TextPrimary, 
                                    fontSize = 14.sp, 
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (asset.changePercent24Hr >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                        null,
                                        tint = if (isAssetLocked) TextMuted else (if (asset.changePercent24Hr >= 0) Green400 else Red400),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        "${String.format("%.2f", asset.changePercent24Hr)}%",
                                        color = if (isAssetLocked) TextMuted else (if (asset.changePercent24Hr >= 0) Green400 else Red400),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            
                            if (isAssetLocked) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.Lock, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLockedDialog) {
        AlertDialog(
            onDismissRequest = { showLockedDialog = false },
            containerColor = DarkSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Feature Locked") },
            text = { 
                val message = when (user.role.lowercase()) {
                    "plankton" -> "As a Plankton, you can only trade BTC and ETH in Spot. Complete 50% of your Financial Planner goals to unlock Dolphin level (Top 10 coins + \$5,000 balance). Futures trading unlocks at Whale level."
                    "dolphin" -> "As a Dolphin, you have access to the Top 10 coins in Spot. Complete 100% of your goals to unlock Whale level (all coins + Futures trading + \$10,000 balance)."
                    else -> "This feature is currently unavailable."
                }
                Text(message)
            },
            confirmButton = {
                Button(
                    onClick = { showLockedDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple700, contentColor = WireframeWhite)
                ) {
                    Text("Understood")
                }
            }
        )
    }

    if (showTradeDialog && selectedAsset != null) {
        val asset = selectedAsset!!
        val currentHolding = portfolioTotals.find { it.assetSymbol == asset.symbol }?.totalAmount ?: 0.0
        SpotTradeDialog(
            asset = asset,
            currentBalance = virtualBalance,
            currentHolding = currentHolding,
            initialType = if (tradeType == "LONG") "BUY" else tradeType,
            onDismiss = { showTradeDialog = false },
            onConfirm = { type, amount ->
                scope.launch {
                    repository.executeSimulationTrade(user.id, asset.symbol, amount, asset.priceUsd, type)
                    showTradeDialog = false
                }
            }
        )
    }

    if (showFuturesDialog && selectedAsset != null) {
        val asset = selectedAsset!!
        FuturesTradeDialog(
            asset = asset,
            currentBalance = virtualBalance,
            onDismiss = { showFuturesDialog = false },
            onConfirm = { type, margin, leverage ->
                scope.launch {
                    repository.executeFuturesTrade(user.id, asset.symbol, type, margin, leverage, asset.priceUsd)
                    showFuturesDialog = false
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = DarkSurface,
            titleContentColor = Red400,
            textContentColor = TextSecondary,
            title = { Text("Reset Simulation?") },
            text = { Text("This will delete all your trade history, holdings, and open positions. Your balance will be reset to your level's baseline ($${String.format("%,.0f", if (user.role == "whale") 10000.0 else if (user.role == "dolphin") 5000.0 else 1000.0)}).") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.resetSimulation(user.id)
                            showResetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Red400)
                ) { Text("Reset All", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}

@Composable
fun SpotTradeDialog(
    asset: MarketAsset,
    currentBalance: Double,
    currentHolding: Double,
    initialType: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var type by remember { mutableStateOf(if (initialType == "BUY" || initialType == "SELL") initialType else "BUY") }
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val totalCost = amount * asset.priceUsd

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("${asset.name} (Spot)", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                MarketDataBox(asset)
                Spacer(modifier = Modifier.height(16.dp))
                CoinDetailsSection(asset)
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    FilterChip(
                        selected = type == "BUY", onClick = { type = "BUY" }, label = { Text("Buy") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green400.copy(alpha = 0.2f), selectedLabelColor = Green400)
                    )
                    FilterChip(
                        selected = type == "SELL", onClick = { type = "SELL" }, label = { Text("Sell") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red400.copy(alpha = 0.2f), selectedLabelColor = Red400)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (${asset.symbol})") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Purple700, unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = Purple700, unfocusedLabelColor = TextMuted,
                        cursorColor = Purple700, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (type == "BUY") {
                    Text("Cost: \$${String.format("%,.2f", totalCost)}", color = if (totalCost > currentBalance) Red400 else TextSecondary)
                    Text("Available: \$${String.format("%,.2f", currentBalance)}", fontSize = 12.sp, color = TextMuted)
                } else {
                    Text("Proceeds: \$${String.format("%,.2f", totalCost)}", color = TextSecondary)
                    Text("Holding: ${String.format("%.4f", currentHolding)} ${asset.symbol}", fontSize = 12.sp, color = TextMuted)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(type, amount) },
                enabled = amount > 0 && (type == "SELL" || totalCost <= currentBalance) && (type == "BUY" || amount <= currentHolding),
                colors = ButtonDefaults.buttonColors(containerColor = if (type == "BUY") Green400 else Red400, contentColor = DarkSurface)
            ) { Text("Confirm ${if (type == "BUY") "Buy" else "Sell"}", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) } }
    )
}

@Composable
fun FuturesTradeDialog(
    asset: MarketAsset,
    currentBalance: Double,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Double) -> Unit // type, margin, leverage
) {
    var type by remember { mutableStateOf("LONG") }
    var marginText by remember { mutableStateOf("") }
    var selectedLeverage by remember { mutableStateOf(10.0) }
    val leverageOptions = listOf(5.0, 10.0, 20.0, 50.0)
    
    val margin = marginText.toDoubleOrNull() ?: 0.0
    val leverage = selectedLeverage
    val cost = margin

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("${asset.name} (Futures)", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                MarketDataBox(asset)
                Spacer(modifier = Modifier.height(16.dp))
                CoinDetailsSection(asset)
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    FilterChip(
                        selected = type == "LONG", onClick = { type = "LONG" }, label = { Text("Long") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green400.copy(alpha = 0.2f), selectedLabelColor = Green400)
                    )
                    FilterChip(
                        selected = type == "SHORT", onClick = { type = "SHORT" }, label = { Text("Short") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Red400.copy(alpha = 0.2f), selectedLabelColor = Red400)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = marginText, onValueChange = { marginText = it }, label = { Text("Margin (USD)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Purple700, unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = Purple700, unfocusedLabelColor = TextMuted,
                        cursorColor = Purple700, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("Leverage", color = TextSecondary, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    leverageOptions.forEach { lev ->
                        FilterChip(
                            selected = selectedLeverage == lev,
                            onClick = { selectedLeverage = lev },
                            label = { Text("${lev.toInt()}x", fontWeight = if (selectedLeverage == lev) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Purple700.copy(alpha = 0.3f),
                                selectedLabelColor = TextPrimary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Cost (Margin): \$${String.format("%,.2f", cost)}", color = if (cost > currentBalance) Red400 else TextSecondary)
                Text("Available: \$${String.format("%,.2f", currentBalance)}", fontSize = 12.sp, color = TextMuted)
                
                if (margin > 0 && leverage > 0) {
                    val liqPrice = if (type == "LONG") {
                        asset.priceUsd * (1 - (1 / leverage))
                    } else {
                        asset.priceUsd * (1 + (1 / leverage))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Est. Liquidation Price: \$${String.format("%,.2f", liqPrice)}", fontSize = 12.sp, color = Red400)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(type, margin, leverage) },
                enabled = margin > 0 && leverage >= 1 && cost <= currentBalance,
                colors = ButtonDefaults.buttonColors(containerColor = if (type == "LONG") Green400 else Red400, contentColor = DarkSurface)
            ) { Text("Confirm ${type}", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) } }
    )
}

@Composable
fun MarketDataBox(asset: MarketAsset) {
    GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Price", color = TextMuted, fontSize = 12.sp)
            Text("\$${String.format("%,.2f", asset.priceUsd)}", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("24h Change", color = TextMuted, fontSize = 12.sp)
            Text("${String.format("%.2f", asset.changePercent24Hr)}%", color = if (asset.changePercent24Hr >= 0) Green400 else Red400, fontSize = 12.sp)
        }
    }
}

@Composable
fun CoinDetailsSection(asset: MarketAsset) {
    var expandedSection by remember { mutableStateOf<String?>(null) }
    
    // News
    GlassCard(modifier = Modifier.fillMaxWidth().clickable { expandedSection = if (expandedSection == "News") null else "News" }, backgroundColor = GlassWhite15) {
        Text("📰 Latest News", fontWeight = FontWeight.SemiBold, color = TextPrimary)
        if (expandedSection == "News") {
            Spacer(modifier = Modifier.height(8.dp))
            Text("• Analysts predict ${asset.symbol} might break resistance soon.", fontSize = 12.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text("• Institutional interest in ${asset.name} surges.", fontSize = 12.sp, color = TextSecondary)
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    // Chart
    GlassCard(modifier = Modifier.fillMaxWidth().clickable { expandedSection = if (expandedSection == "Chart") null else "Chart" }, backgroundColor = GlassWhite15) {
         Text("📈 Market Overview (Chart)", fontWeight = FontWeight.SemiBold, color = TextPrimary)
         if (expandedSection == "Chart") {
             Spacer(modifier = Modifier.height(8.dp))
             Text("[ Interactive Chart for ${asset.symbol} ]", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 16.dp))
         }
    }
    Spacer(modifier = Modifier.height(8.dp))
    // FAQ
    GlassCard(modifier = Modifier.fillMaxWidth().clickable { expandedSection = if (expandedSection == "FAQ") null else "FAQ" }, backgroundColor = GlassWhite15) {
         Text("💡 FAQ (FLOQ)", fontWeight = FontWeight.SemiBold, color = TextPrimary)
         if (expandedSection == "FAQ") {
             Spacer(modifier = Modifier.height(8.dp))
             Text("Q: What is ${asset.name}?\nA: ${asset.name} is a cryptocurrency used for decentralized transactions.", fontSize = 12.sp, color = TextSecondary)
         }
    }
}

private fun formatLargeNumber(value: Double): String {
    return when {
        value >= 1_000_000_000_000 -> String.format("%.2fT", value / 1_000_000_000_000)
        value >= 1_000_000_000 -> String.format("%.2fB", value / 1_000_000_000)
        value >= 1_000_000 -> String.format("%.2fM", value / 1_000_000)
        value >= 1_000 -> String.format("%.2fK", value / 1_000)
        else -> String.format("%.2f", value)
    }
}
