package com.example.cryptonews.data.model

import com.google.gson.annotations.SerializedName

data class NewsItem(
    val id: String = "",
    val title: String,
    val summary: String = "",
    val category: String = "",
    val trend: String = "up", // "up" or "down"
    val time: String = "",
    val imageUrl: String = "",
    val priceChange: String = "",
    val url: String = "",
    val source: String = "",
    val publishedAt: String = ""
)

data class PortfolioAsset(
    val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    val symbol: String,
    val amount: Double,
    val value: Double,
    val allocation: Int,
    val color: Long // Color as ARGB Long
)

data class FinancialGoal(
    val id: Long = 0,
    val userId: Long = 0,
    val title: String,
    val target: Double,
    val current: Double = 0.0,
    val deadline: String,
    val priority: String, // high, medium, low
    val goalType: String = "CUSTOM", // EMERGENCY_FUND, DEBT, CASH, CUSTOM
    val createdAt: Long = System.currentTimeMillis()
) {
    val progress: Float
        get() = if (target > 0) (current / target).toFloat().coerceIn(0f, 1f) else 0f
    
    val remaining: Double
        get() = (target - current).coerceAtLeast(0.0)
}

data class PortfolioEntry(
    val id: Long = 0,
    val userId: Long = 0,
    val assetName: String,
    val assetSymbol: String,
    val amount: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

data class MarketAsset(
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val changePercent24Hr: Double,
    val marketCapUsd: Double = 0.0,
    val volumeUsd24Hr: Double = 0.0
)

data class ResearchPaper(
    val id: String = "",
    val title: String,
    val authors: List<String> = emptyList(),
    val publishDate: String = "",
    val category: String = "",
    val difficulty: String = "Plankton", // Plankton, Dolphin, Whale
    val readTime: String = "",
    val downloads: Int = 0,
    val rating: Float = 0f,
    val abstract: String = "",
    val tags: List<String> = emptyList(),
    val featured: Boolean = false,
    val url: String = "",
    val source: String = "",
    val content: String = "" // Full content for offline reading
)

data class User(
    val id: Long = 0,
    val name: String,
    val email: String,
    val password: String = "",
    val age: Int = 0,
    val phone: String = "",
    val role: String = "plankton", // plankton, dolphin, whale
    val darkMode: Boolean = true,
    val pushNotifications: Boolean = true,
    val priceAlerts: Boolean = true,
    val newsAlerts: Boolean = false,
    val lastLoginAt: Long = 0,
    val isLoggedIn: Boolean = false,
    val exp: Int = 0,
    val lastDailyRewardAt: Long = 0,
    val virtualBalance: Double = 1000.0
) {
    val level: String
        get() = when {
            exp >= 301 -> "Whale"
            exp >= 101 -> "Dolphin"
            else -> "Plankton"
        }

    val expForNextLevel: Int
        get() = when {
            exp >= 301 -> 500 // Max level target for Whale
            exp >= 101 -> 301
            else -> 101
        }

    val expProgress: Float
        get() = when {
            exp >= 500 -> 1f // Absolute max
            exp >= 301 -> ((exp - 301).toFloat() / 199f).coerceIn(0f, 1f)
            exp >= 101 -> ((exp - 101).toFloat() / 200f).coerceIn(0f, 1f)
            else -> (exp.toFloat() / 100f).coerceIn(0f, 1f)
        }
}

data class AcademyModule(
    val id: String,
    val title: String,
    val level: String, // mulai-dari-sini, dasar, lanjutan, profesional
    val estimatedMinutes: Int,
    val url: String,
    val description: String = "",
    val content: String = ""
)

data class AcademyProgress(
    val userId: Long,
    val moduleId: String,
    val timeSpentSeconds: Long = 0,
    val completed: Boolean = false,
    val expEarned: Int = 0,
    val lastAccessedAt: Long = 0
)

// API Response models - matches CryptoCompare API
data class NewsApiResponse(
    @SerializedName("Data")
    val articles: List<ApiArticle> = emptyList(),
    @SerializedName("Message")
    val message: String = ""
)

// Pagination not directly used in the same way in simple CryptoCompare requests

data class ApiArticle(
    val id: String = "",
    val title: String = "",
    @SerializedName("body")
    val description: String = "",
    val url: String = "",
    @SerializedName("imageurl")
    val imageUrl: String = "",
    val source: String = "",
    @SerializedName("published_on")
    val publishedOn: Long = 0,
    val tags: String = "",
    val categories: String = ""
) {
    fun toNewsItem(): NewsItem {
        val date = java.util.Date(publishedOn * 1000L)
        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        val dateStr = format.format(date)
        
        return NewsItem(
            id = id,
            title = title,
            summary = description,
            category = categories.split("|").firstOrNull() ?: "",
            trend = "up",
            time = "", // Will be handled by publishedAt formatting in UI
            imageUrl = imageUrl,
            priceChange = "",
            url = url,
            source = source,
            publishedAt = dateStr
        )
    }
    
    fun toResearchPaper(): ResearchPaper {
        val date = java.util.Date(publishedOn * 1000L)
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val dateStr = format.format(date)

        return ResearchPaper(
            id = id,
            title = title,
            authors = listOf(source),
            publishDate = dateStr,
            category = categories.split("|").firstOrNull() ?: "",
            difficulty = when {
                categories.contains("research", ignoreCase = true) -> "Whale"
                categories.contains("defi", ignoreCase = true) -> "Dolphin"
                else -> "Plankton"
            },
            readTime = "5 min",
            downloads = 0,
            rating = 4.0f,
            abstract = description,
            tags = categories.split("|"),
            featured = false,
            url = url,
            source = source,
            content = description
        )
    }
}


data class SimulationEntry(
    val id: Long = 0,
    val userId: Long,
    val assetSymbol: String,
    val amount: Double,
    val priceUsd: Double,
    val type: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SimulationTotal(
    val assetSymbol: String,
    val totalAmount: Double
)

data class PortfolioTotal(
    val assetSymbol: String,
    val totalAmount: Double
)

// CoinGecko API Response models
data class CoinGeckoMarketAsset(
    val id: String,
    val symbol: String,
    val name: String,
    val image: String = "",
    @SerializedName("current_price")
    val currentPrice: Double,
    @SerializedName("market_cap")
    val marketCap: Double = 0.0,
    @SerializedName("market_cap_rank")
    val marketCapRank: Int = 0,
    @SerializedName("total_volume")
    val totalVolume: Double = 0.0,
    @SerializedName("price_change_percentage_24h")
    val priceChangePercentage24h: Double = 0.0,
    @SerializedName("last_updated")
    val lastUpdated: String = ""
) {
    fun toMarketAsset(): MarketAsset {
        return MarketAsset(
            id = id,
            symbol = symbol.uppercase(),
            name = name,
            priceUsd = currentPrice,
            changePercent24Hr = priceChangePercentage24h,
            marketCapUsd = marketCap,
            volumeUsd24Hr = totalVolume
        )
    }
}

data class SimulationPosition(
    val id: String = "",
    val userId: Long,
    val assetSymbol: String,
    val icon: String = "",
    val type: String, // "LONG" or "SHORT"
    val entryPrice: Double,
    val currentPrice: Double,
    val margin: Double,
    val leverage: Double,
    val quantity: Double,
    val liquidationPrice: Double,
    val timestamp: Long = System.currentTimeMillis()
)

data class SimulationHistory(
    val id: String = "",
    val userId: Long,
    val assetSymbol: String,
    val icon: String = "",
    val type: String, // "LONG" or "SHORT"
    val entryPrice: Double,
    val closePrice: Double,
    val margin: Double,
    val leverage: Double,
    val realizedPnl: Double,
    val closedAt: Long = System.currentTimeMillis()
)
