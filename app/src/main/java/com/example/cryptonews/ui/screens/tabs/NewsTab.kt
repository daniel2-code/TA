package com.example.cryptonews.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.cryptonews.data.model.NewsItem
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun NewsTab(
    repository: CryptoNewsRepository,
    user: User? = null,
    onNavigateToPlanner: () -> Unit = {},
    onNavigateToSimulation: () -> Unit = {},
    onNavigateToMarkets: () -> Unit = {}
) {
    val news by repository.getCachedNews().collectAsState(initial = emptyList())
    var isLoading by remember { mutableStateOf(false) }
    var showQuiz by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    // Collect data if user is logged in
    val portfolioTotals by if (user != null) {
        repository.getPortfolioTotals(user.id).collectAsState(initial = emptyList())
    } else {
        remember { mutableStateOf(emptyList()) }
    }
    
    val marketAssets by repository.getMarketOverview().collectAsState(initial = emptyList())
    val areMandatoryGoalsSet by if (user != null) {
        repository.getMandatoryGoalsSetStatus(user.id).collectAsState(initial = true)
    } else {
        remember { mutableStateOf(true) }
    }

    // Calculate total value
    val totalValue = remember(portfolioTotals, marketAssets) {
        portfolioTotals.sumOf { total ->
            val price = marketAssets.find { it.symbol == total.assetSymbol }?.priceUsd ?: 0.0
            total.totalAmount * price
        }
    }

    // Initial data load
    LaunchedEffect(Unit) {
        if (news.isEmpty()) {
            isLoading = true
            try {
                if (user != null) {
                    repository.initializeDefaultGoals(user.id)
                }
                repository.refreshMarketOverview()
                repository.fetchNews()
            } catch (e: Exception) {
                errorMessage = "Failed to load news. Check your connection."
            } finally {
                isLoading = false
            }
        }
    }

    fun refreshNews() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                repository.refreshMarketOverview()
                repository.fetchNews()
            } catch (e: Exception) {
                errorMessage = "Failed to refresh news."
            } finally {
                isLoading = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                // Mandatory Goals Notification
                if (user != null && !areMandatoryGoalsSet) {
                    item(key = "mandatory_goals_notif") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToPlanner() },
                            backgroundColor = Red400.copy(alpha = 0.2f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PriorityHigh, null, tint = Red400)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Mandatory Goals Not Set", color = TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("Set targets for Cash, Emergency Fund, and Debt to unlock full features.", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Quiz Card
                item(key = "quiz_card") {
                    Box {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showQuiz = true },
                            backgroundColor = BadgePurpleBg
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(
                                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                                    listOf(Purple500, Blue500)
                                                ),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Psychology,
                                            contentDescription = null,
                                            tint = TextPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Take Your Quiz Now",
                                            color = TextPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Test your crypto knowledge!",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Row {
                                    Icon(Icons.Default.EmojiEvents, null, tint = TextSecondary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TextSecondary)
                                }
                            }
                        }
                    }
                }

                // Market Overview (Dynamic)
                item(key = "market_overview") {
                    Box {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToMarkets() }
                        ) {
                            Text(
                                text = "Market Overview",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            if (marketAssets.isEmpty()) {
                                Text("Loading market data...", color = TextSecondary, fontSize = 14.sp)
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    marketAssets.take(2).forEach { asset ->
                                        MarketItem(
                                            name = asset.name,
                                            price = "$${String.format("%,.0f", asset.priceUsd)}",
                                            change = "${String.format("%.1f", asset.changePercent24Hr)}%",
                                            isPositive = asset.changePercent24Hr >= 0
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Portfolio Overview (Dynamic)
                if (user != null) {
                    item(key = "portfolio_overview") {
                        Box {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToPlanner() }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AccountBalanceWallet, null, tint = Blue500)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("My Portfolio", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Row {
                                        Icon(Icons.Default.PieChart, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                    Text("Total Value", color = TextSecondary, fontSize = 12.sp)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(com.example.cryptonews.util.FormatUtils.formatUsd(totalValue), color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                        StatusBadge(text = "+2.4%", type = BadgeType.GREEN)
                                    }

                                Spacer(modifier = Modifier.height(12.dp))

                                if (portfolioTotals.isEmpty()) {
                                    Text("No assets added yet.", color = TextMuted, fontSize = 14.sp)
                                } else {
                                    portfolioTotals.take(3).forEach { total ->
                                        val assetPrice = marketAssets.find { it.symbol == total.assetSymbol }?.priceUsd ?: 0.0
                                        val color = when (total.assetSymbol) {
                                            "BTC" -> 0xFFF7931A
                                            "ETH" -> 0xFF627EEA
                                            "SOL" -> 0xFF9945FF
                                            else -> 0xFF666666
                                        }
                                        
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .background(
                                                            androidx.compose.ui.graphics.Color(color),
                                                            CircleShape
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(total.assetSymbol, color = TextSecondary, fontSize = 14.sp)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("$${String.format("%,.0f", total.totalAmount * assetPrice)}", color = TextPrimary, fontSize = 14.sp)
                                                Text("${String.format("%.2f", total.totalAmount)} ${total.assetSymbol}", color = TextMuted, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = GlassBorder, thickness = 1.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Tap to view full portfolio →",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Simulation Entry Button
                item(key = "simulation_entry") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        IconTextButton(
                            text = "Try Trading Simulation",
                            onClick = onNavigateToSimulation,
                            icon = { Icon(Icons.Default.PlayArrow, null, tint = WireframeBlack) }
                        )
                    }
                }

                // Latest News header with refresh
                item(key = "news_header") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Latest News",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isLoading && news.isNotEmpty()) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Purple700
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                IconButton(onClick = { refreshNews() }) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh",
                                        tint = if (isLoading) Purple700 else TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (isLoading && news.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = Purple700,
                                trackColor = androidx.compose.ui.graphics.Color.Transparent
                            )
                        }
                    }
                }

                // Inline loading indicator for initial news load
                if (isLoading && news.isEmpty()) {
                    item(key = "news_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Purple700)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Loading news...", color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                }

                // Error message
                errorMessage?.let { error ->
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, null, tint = Yellow400)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(error, color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                }

                // News items
                items(news, key = { it.id }) { article ->
                    Box {
                        NewsCard(
                            article = article,
                            onClick = {
                                if (article.url.isNotEmpty()) {
                                    uriHandler.openUri(article.url)
                                    // Award EXP for reading news
                                    user?.let { u ->
                                        scope.launch {
                                            repository.onNewsRead(u.id)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

    if (showQuiz) {
        QuizDialog(
            user = user,
            repository = repository,
            onDismiss = { showQuiz = false },
            onComplete = { _ ->
                showQuiz = false
            }
        )
    }
}

@Composable
private fun MarketItem(name: String, price: String, change: String, isPositive: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, color = TextSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(price, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isPositive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                contentDescription = null,
                tint = if (isPositive) Green400 else Red400,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(change, color = if (isPositive) Green400 else Red400, fontSize = 12.sp)
        }
    }
}

@Composable
private fun NewsCard(article: NewsItem, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            if (article.imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (article.category.isNotEmpty()) {
                            StatusBadge(
                                text = article.category.replaceFirstChar { it.uppercase() },
                                type = if (article.trend == "up") BadgeType.GREEN else BadgeType.BLUE
                            )
                        }
                        if (article.source.isNotEmpty()) {
                            Text(
                                article.source,
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (article.priceChange.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (article.trend == "up") Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                contentDescription = null,
                                tint = if (article.trend == "up") Green400 else Red400,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = article.priceChange,
                                color = if (article.trend == "up") Green400 else Red400,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.summary.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = article.summary,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, tint = TextMuted, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = article.time.ifEmpty { article.publishedAt.take(10) },
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Blue500, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
