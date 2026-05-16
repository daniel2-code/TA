package com.example.cryptonews.ui.screens.tabs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.data.model.MarketAsset
import com.example.cryptonews.ui.components.GlassCard
import com.example.cryptonews.ui.theme.*
import com.example.cryptonews.util.FormatUtils

@Composable
fun MarketListScreen(
    assets: List<MarketAsset>,
    onBack: () -> Unit,
    onAssetClick: (MarketAsset) -> Unit
) {
    BackHandler(onBack = onBack)
    com.example.cryptonews.ui.components.GradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(enabled = true, onClick = {}) // Consume all clicks to prevent propagation
        ) {
        // Header
        com.example.cryptonews.ui.components.GlassHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("Markets", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(modifier = Modifier.height(8.dp))

        // Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
        ) {
            items(assets) { asset ->
                MarketListItem(asset = asset, onClick = { onAssetClick(asset) })
                HorizontalDivider(color = GlassBorder, thickness = 0.5.dp)
            }
        }
    }
}
}

@Composable
private fun MarketListItem(asset: MarketAsset, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    when (asset.symbol) {
                        "BTC" -> BitcoinColor
                        "ETH" -> EthereumColor
                        "SOL" -> SolanaColor
                        else -> Purple700
                    },
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = asset.symbol.take(1),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Name and Symbol Column (Weighted to take remaining middle space)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = asset.symbol,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = asset.name,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Price Column (Aligned to right)
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = FormatUtils.formatIdr(asset.priceUsd),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (asset.changePercent24Hr >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = if (asset.changePercent24Hr >= 0) Green400 else Red400,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = FormatUtils.formatPercent(asset.changePercent24Hr),
                    color = if (asset.changePercent24Hr >= 0) Green400 else Red400,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun AssetStatisticsDialog(
    asset: MarketAsset,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Purple900,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        confirmButton = {}, // No buttons as requested
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Close", tint = TextPrimary)
                }
                Text("Market Statistics", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                StatisticRow(
                    icon = Icons.Default.Payments,
                    label = "Coin Price",
                    value = FormatUtils.formatIdr(asset.priceUsd)
                )
                StatisticRow(
                    icon = Icons.Default.TrendingUp,
                    label = "Market capitalization",
                    value = FormatUtils.formatLargeNumberIdr(asset.marketCapUsd)
                )
                StatisticRow(
                    icon = Icons.Default.DonutLarge,
                    label = "24h volume",
                    value = FormatUtils.formatLargeNumberIdr(asset.volumeUsd24Hr)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = GlassBorder)
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Price in USD", color = TextSecondary, fontSize = 12.sp)
                Text(FormatUtils.formatUsd(asset.priceUsd), color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun StatisticRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(label, color = TextSecondary, fontSize = 14.sp)
            Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
