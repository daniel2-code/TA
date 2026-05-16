package com.example.cryptonews.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.example.cryptonews.data.model.FinancialGoal
import com.example.cryptonews.data.model.MarketAsset
import com.example.cryptonews.data.model.PortfolioEntry
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import android.app.DatePickerDialog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.window.Dialog

// Crypto asset color mapping
private val cryptoColors = mapOf(
    "BTC" to 0xFFF7931A,
    "ETH" to 0xFF627EEA,
    "SOL" to 0xFF9945FF,
    "ADA" to 0xFF0033AD,
    "XRP" to 0xFF00AAE4,
    "DOT" to 0xFFE6007A,
    "AVAX" to 0xFFE84142,
    "MATIC" to 0xFF8247E5,
    "LINK" to 0xFF2A5ADA,
    "ATOM" to 0xFF2E3148
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinancialPlannerTab(
    repository: CryptoNewsRepository,
    user: User? = null
) {
    if (user == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Please login to view financial planner", color = TextSecondary)
        }
        return
    }

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Overview", "Goals", "Assets")
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddPortfolioDialog by remember { mutableStateOf(false) }
    var goalToUpdate by remember { mutableStateOf<FinancialGoal?>(null) }
    val scope = rememberCoroutineScope()
    
    // EXP Notification state
    var showExpNotification by remember { mutableStateOf(false) }
    var awardedExpAmount by remember { mutableStateOf(0) }

    // Collect data from DB
    val goals by repository.getAllGoals(user.id).collectAsState(initial = emptyList())
    val portfolioEntries by repository.getAllPortfolioEntries(user.id).collectAsState(initial = emptyList())
    val portfolioTotals by repository.getPortfolioTotals(user.id).collectAsState(initial = emptyList())
    val marketAssets by repository.getMarketOverview().collectAsState(initial = emptyList())

    // Refresh market data on load
    LaunchedEffect(Unit) {
        repository.initializeDefaultGoals(user.id)
        repository.refreshMarketOverview()
    }
    
    

    // 50% Progress notification trackers
    var show50PercentDialog by remember { mutableStateOf(false) }
    var dialogMessage50Percent by remember { mutableStateOf("") }
    var initialized50Percent by remember { mutableStateOf(false) }
    var previous50PercentCount by remember { mutableStateOf(0) }

    LaunchedEffect(goals) {
        if (goals.isEmpty()) return@LaunchedEffect
        val mandatoryGoals = goals.filter { it.goalType in listOf("CASH", "EMERGENCY_FUND", "DEBT") }
        val current50PercentCount = mandatoryGoals.count { it.target > 0 && it.progress >= 0.5f }

        if (!initialized50Percent) {
            previous50PercentCount = current50PercentCount
            initialized50Percent = true
        } else {
            if (current50PercentCount > previous50PercentCount) {
                when (current50PercentCount) {
                    1 -> dialogMessage50Percent = "achieved 50% completion! 1/3 mission completed! finish at least 50% progress on all mission on planner tab to level up!"
                    2 -> dialogMessage50Percent = "achieved 50% completion! 2/3 mission completed! finish at least 50% progress on all mission on planner tab to level up!"
                    3 -> {
                        dialogMessage50Percent = "achieved 50% completion! 3/3 mission completed! Level up! You are now a Dolphin! Futures trading on simulation tab unlocked!"
                        if (user.exp < 101) {
                            repository.addExp(user.id, 101 - user.exp)
                        }
                    }
                }
                show50PercentDialog = true
                previous50PercentCount = current50PercentCount
            } else if (current50PercentCount < previous50PercentCount) {
                previous50PercentCount = current50PercentCount
            }
        }
    }

    // Calculate total portfolio value using real market prices
    val totalValue = remember(portfolioTotals, marketAssets) {
        portfolioTotals.sumOf { total ->
            val price = marketAssets.find { it.symbol == total.assetSymbol }?.priceUsd ?: 0.0
            total.totalAmount * price
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Market Overview Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ShowChart, null, tint = TextPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Market Overview", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (marketAssets.isEmpty()) {
                    Text("Loading market data...", color = TextSecondary, fontSize = 12.sp)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        marketAssets.take(3).forEach { asset ->
                            MarketAssetCard(asset = asset, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Tabs
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = GlassWhite,
                contentColor = TextPrimary,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontSize = 14.sp) }
                    )
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            0 -> { // Overview (Analytics + Totals)
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = TextPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Total Assets", color = TextPrimary, fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "\$${String.format("%,.2f", totalValue)}",
                            color = TextPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Notice: Are you sure this data is valid?", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
            1 -> { // Goals
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Your Goals", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        SmallButton(text = "+ Add Goal", onClick = { showAddGoalDialog = true }, type = BadgeType.BLUE)
                    }
                }

                if (goals.isEmpty()) {
                    item {
                        Text("No goals set yet.", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(goals, key = { it.id }) { goal ->
                        GoalCard(
                            goal = goal,
                            onAddFunds = { goalToUpdate = goal },
                            onDelete = {
                                scope.launch {
                                    repository.deleteGoal(goal.id)
                                }
                            }
                        )
                    }
                }
            }
            2 -> { // Assets
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Transaction History", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        SmallButton(text = "+ Add Asset", onClick = { showAddPortfolioDialog = true }, type = BadgeType.GREEN)
                    }
                }
                if (portfolioEntries.isEmpty()) {
                    item {
                        Text("No transactions yet.", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    items(portfolioEntries, key = { it.id }) { entry ->
                        PortfolioEntryCard(
                            entry = entry,
                            onDelete = {
                                scope.launch {
                                    repository.deletePortfolioEntry(entry.id)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Add Goal Dialog
    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { title, target, deadline, priority, goalType ->
                scope.launch {
                    repository.insertGoal(
                        FinancialGoal(
                            userId = user.id,
                            title = title,
                            target = target,
                            current = 0.0,
                            deadline = deadline,
                            priority = priority,
                            goalType = goalType
                        )
                    )
                    showAddGoalDialog = false
                }
            }
        )
    }

    // Add Portfolio Dialog
    if (showAddPortfolioDialog) {
        AddPortfolioDialog(
            onDismiss = { showAddPortfolioDialog = false },
            onConfirm = { assetName, assetSymbol, amount ->
                scope.launch {
                    repository.addPortfolioEntry(user.id, assetName, assetSymbol, amount)
                    showAddPortfolioDialog = false
                }
            }
        )
    }

    // Update Goal Progress Dialog
    goalToUpdate?.let { goal ->
        UpdateGoalProgressDialog(
            goal = goal,
            onDismiss = { goalToUpdate = null },
            onSetTarget = { target ->
                scope.launch {
                    repository.updateGoalTarget(goal.id, user.id, target)
                    goalToUpdate = null
                }
            },
            onConfirm = { amount ->
                scope.launch {
                    val newCurrent = goal.current + amount
                    repository.updateGoalProgress(goal.id, user.id, newCurrent)
                    
                    // Award 10 EXP if adding >= 10% of input/target to mandatory goals
                    val isMandatory = goal.goalType in listOf("CASH", "EMERGENCY_FUND", "DEBT")
                    val isEligibleTarget = when (goal.goalType) {
                        "CASH" -> goal.target >= 1000.0
                        "EMERGENCY_FUND", "DEBT" -> goal.target >= 500.0
                        else -> false
                    }
                    if (isMandatory && isEligibleTarget && amount >= (goal.target * 0.10) && user.exp < 500) {
                        repository.addExp(user.id, 10)
                        awardedExpAmount = 10
                        showExpNotification = true
                    }
                    
                    // Award EXP if completed (reached 100%)
                    if (newCurrent >= goal.target && goal.current < goal.target) {
                        if (user.exp < 500) {
                            repository.onGoalCompleted(user.id)
                            awardedExpAmount = 50
                            showExpNotification = true
                        }
                    }
                    
                    goalToUpdate = null
                }
            }
        )
    }

    if (showExpNotification) {
        AlertDialog(
            onDismissRequest = { showExpNotification = false },
            containerColor = SolidModalBg,
            titleContentColor = Purple700,
            textContentColor = TextPrimary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, contentDescription = "EXP", tint = Purple700)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("EXP Earned!")
                }
            },
            text = { 
                Text(
                    "EXP increases +$awardedExpAmount EXP", 
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                ) 
            },
            confirmButton = {
                TextButton(onClick = { showExpNotification = false }) {
                    Text("Awesome!", color = Purple700)
                }
            }
        )
    }

    if (show50PercentDialog) {
        AlertDialog(
            onDismissRequest = { show50PercentDialog = false },
            containerColor = DarkSurface,
            titleContentColor = Green400,
            textContentColor = TextPrimary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Celebration, contentDescription = "Milestone Reached", tint = Green400)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Milestone Reached!")
                }
            },
            text = { Text(dialogMessage50Percent) },
            confirmButton = {
                Button(
                    onClick = { show50PercentDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Green400, contentColor = DarkSurface)
                ) { Text("Awesome", fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
fun MarketAssetCard(asset: MarketAsset, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, backgroundColor = GlassWhite15) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(asset.symbol, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("\$${String.format("%,.2f", asset.priceUsd)}", color = TextPrimary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(2.dp))
            TrendBadge(
                priceChange = "${String.format("%.2f", asset.changePercent24Hr)}%",
                isPositive = asset.changePercent24Hr >= 0
            )
        }
    }
}

// Reusing previous components with slight updates for decimal inputs

@Composable
private fun GoalCard(goal: FinancialGoal, onAddFunds: () -> Unit, onDelete: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(goal.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (goal.goalType != "CUSTOM") {
                    val label = when(goal.goalType) {
                        "CASH" -> "Cash"
                        "EMERGENCY_FUND" -> "Emergency"
                        "DEBT" -> "Debt"
                        else -> ""
                    }
                    Text(
                        text = "[$label]", 
                        color = Purple700, 
                        fontSize = 12.sp, 
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                PriorityBadge(priority = goal.priority)
                Spacer(modifier = Modifier.width(8.dp))
                if (goal.goalType == "CUSTOM") {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, null, tint = Red400, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Icon(Icons.Default.Lock, contentDescription = "Mandatory Goal", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Progress", color = TextSecondary, fontSize = 12.sp)
            Text(
                "\$${String.format("%,.0f", goal.current)} / \$${String.format("%,.0f", goal.target)}",
                color = TextPrimary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { goal.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = Purple700,
            trackColor = GlassWhite20
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text("${String.format("%.1f", goal.progress * 100)}% complete", color = TextMuted, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarToday, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(goal.deadline, color = TextSecondary, fontSize = 12.sp)
            }
            SmallButton(
                text = if (goal.target <= 0.0) "Set Target" else "Add Funds", 
                onClick = onAddFunds, 
                type = if (goal.target <= 0.0) BadgeType.PURPLE else BadgeType.GREEN
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text("\$${String.format("%,.0f", goal.remaining)} remaining", color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun PortfolioEntryCard(entry: PortfolioEntry, onDelete: () -> Unit) {
    val color = cryptoColors[entry.assetSymbol] ?: 0xFF888888
    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

    GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = GlassWhite15) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(androidx.compose.ui.graphics.Color(color), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(entry.assetSymbol.take(1), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(entry.assetName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(entry.assetSymbol, color = TextMuted, fontSize = 12.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(String.format("%.4f", entry.amount), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(dateFormat.format(Date(entry.updatedAt)), color = TextMuted, fontSize = 10.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = Red400, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remove", color = Red400, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun AddGoalDialog(onDismiss: () -> Unit, onConfirm: (String, Double, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("medium") }
    var selectedType by remember { mutableStateOf("CUSTOM") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SolidModalBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Add Financial Goal", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Goal Title", color = TextSecondary) },
                placeholder = { Text("e.g. Buy 1 Bitcoin", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple700,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = { Text("Target Amount ($)", color = TextSecondary) },
                placeholder = { Text("e.g. 50000", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple700,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Spacer(modifier = Modifier.height(12.dp))

            // Category removed from UI as per user request, defaults to CUSTOM internally
            val selectedType = "CUSTOM" 

            val context = LocalContext.current
            val calendar = Calendar.getInstance()
            val datePickerDialog = DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    deadline = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )

            Box(modifier = Modifier.fillMaxWidth().clickable { datePickerDialog.show() }) {
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Deadline (YYYY-MM-DD)", color = TextSecondary) },
                    placeholder = { Text("Select date", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Purple700,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    trailingIcon = {
                        IconButton(onClick = { datePickerDialog.show() }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = "Select Date", tint = TextSecondary)
                        }
                    },
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Priority", color = TextSecondary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("high", "medium", "low").forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (p) {
                                "high" -> BadgeRedBg
                                "medium" -> BadgeYellowBg
                                else -> BadgeGreenBg
                            },
                            selectedLabelColor = when (p) {
                                "high" -> BadgeRedText
                                "medium" -> BadgeYellowText
                                else -> BadgeGreenText
                            },
                            containerColor = GlassWhite,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            error?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = Red400, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        val targetVal = target.toDoubleOrNull()
                        when {
                            title.isBlank() -> error = "Enter a goal title"
                            targetVal == null || targetVal <= 0 -> error = "Enter a valid target amount"
                            deadline.isBlank() -> error = "Enter a deadline"
                            else -> {
                                onConfirm(title, targetVal, deadline, priority, selectedType)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                ) { Text("Add Goal") }
            }
        }
    }
}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPortfolioDialog(onDismiss: () -> Unit, onConfirm: (String, String, Double) -> Unit) {
    var assetName by remember { mutableStateOf("") }
    var assetSymbol by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val commonAssets = listOf(
        "Bitcoin" to "BTC",
        "Ethereum" to "ETH",
        "Solana" to "SOL",
        "Cardano" to "ADA",
        "XRP" to "XRP",
        "Polkadot" to "DOT"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SolidModalBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Add Portfolio Asset", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            Text("Quick Select", color = TextSecondary, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                commonAssets.forEach { (name, symbol) ->
                    FilterChip(
                        selected = assetSymbol == symbol,
                        onClick = {
                            assetName = name
                            assetSymbol = symbol
                        },
                        label = { Text(symbol, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BadgeBlueBg,
                            selectedLabelColor = BadgeBlueText,
                            containerColor = GlassWhite,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = assetName,
                onValueChange = { assetName = it },
                label = { Text("Asset Name", color = TextSecondary) },
                placeholder = { Text("e.g. Bitcoin", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple700,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = assetSymbol,
                onValueChange = { assetSymbol = it.uppercase() },
                label = { Text("Symbol", color = TextSecondary) },
                placeholder = { Text("e.g. BTC", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple700,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount", color = TextSecondary) },
                placeholder = { Text("e.g. 0.5", color = TextMuted) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Purple700,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                singleLine = true
            )

            error?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = Red400, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        when {
                            assetName.isBlank() -> error = "Enter asset name"
                            assetSymbol.isBlank() -> error = "Enter symbol"
                            amount.toDoubleOrNull() == null -> error = "Enter valid amount"
                            else -> onConfirm(assetName, assetSymbol, amount.toDouble())
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Green400)
                ) { Text("Add Asset") }
            }
        }
    }
}
}

@Composable
private fun UpdateGoalProgressDialog(
    goal: FinancialGoal,
    onDismiss: () -> Unit,
    onSetTarget: (Double) -> Unit,
    onConfirm: (Double) -> Unit
) {
    val needsTarget = goal.target <= 0.0
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SolidModalBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (needsTarget) "Set Target for ${goal.title}" else "Add Funds to ${goal.title}",
                    color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                if (needsTarget) {
                    Text(
                        "This goal doesn't have a target yet. Set a target amount to start tracking your progress.",
                        color = TextSecondary, fontSize = 13.sp
                    )
                } else {
                    Text(
                        "Current: \$${String.format("%,.0f", goal.current)} / \$${String.format("%,.0f", goal.target)}",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (needsTarget) "Target Amount (\$)" else "Amount (\$)", color = TextSecondary) },
                    placeholder = { Text(if (needsTarget) "e.g. 10000000" else "e.g. 50.0", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Purple700,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true
                )

                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = Red400, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val valDouble = amount.toDoubleOrNull()
                            if (valDouble == null || valDouble <= 0) {
                                error = "Enter a valid amount"
                            } else if (needsTarget) {
                                // Validate minimum target for mandatory goals
                                if (goal.goalType == "CASH" && valDouble < 1000.0) {
                                    error = "Minimum target for Cash Savings is $1000"
                                } else if ((goal.goalType == "EMERGENCY_FUND" || goal.goalType == "DEBT") && valDouble < 500.0) {
                                    error = "Minimum target for this category is $500"
                                } else {
                                    onSetTarget(valDouble)
                                }
                            } else {
                                onConfirm(valDouble)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (needsTarget) Purple700 else Green400
                        )
                    ) { Text(if (needsTarget) "Set Target" else "Add Funds") }
                }
            }
        }
    }
}
