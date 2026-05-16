package com.example.cryptonews.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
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
)

@Entity(tableName = "financial_goals")
data class FinancialGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val title: String,
    val target: Double,
    val current: Double = 0.0,
    val deadline: String,
    val priority: String, // high, medium, low
    val goalType: String = "CUSTOM", // EMERGENCY_FUND, CASH, DEBT, CUSTOM
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_entries")
data class PortfolioEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val assetName: String,
    val assetSymbol: String,
    val amount: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_history")
data class PortfolioHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val assetSymbol: String,
    val totalAmount: Double,
    val priceUsd: Double = 0.0,
    val totalValueUsd: Double = 0.0,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "market_assets")
data class MarketAssetEntity(
    @PrimaryKey
    val id: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val changePercent24Hr: Double,
    val marketCapUsd: Double = 0.0,
    val volumeUsd24Hr: Double = 0.0,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_papers")
data class SavedPaperEntity(
    @PrimaryKey
    val paperId: String,
    val userId: Long = 0,
    val title: String = "",
    val authors: String = "", // JSON array as string
    val publishDate: String = "",
    val category: String = "",
    val difficulty: String = "",
    val readTime: String = "",
    val downloads: Int = 0,
    val rating: Float = 0f,
    val abstract: String = "",
    val tags: String = "", // JSON array as string
    val featured: Boolean = false,
    val url: String = "",
    val source: String = "",
    val content: String = "" // Full content for offline
)

@Entity(tableName = "cached_news")
data class CachedNewsEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val summary: String = "",
    val category: String = "",
    val url: String = "",
    val source: String = "",
    val imageUrl: String = "",
    val publishedAt: String = "",
    val timeAgo: String = "",
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_modules")
data class AcademyModuleEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val level: String, // mulai-dari-sini, dasar, lanjutan, profesional
    val estimatedMinutes: Int,
    val url: String,
    val description: String = "",
    val content: String = ""
)

@Entity(
    tableName = "academy_progress",
    primaryKeys = ["userId", "moduleId"]
)
data class AcademyProgressEntity(
    val userId: Long,
    val moduleId: String,
    val timeSpentSeconds: Long = 0,
    val completed: Boolean = false,
    val expEarned: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "simulation_entries")
data class SimulationEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,
    val assetSymbol: String,
    val amount: Double,
    val priceUsd: Double,
    val type: String, // "BUY" or "SELL"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "simulation_positions")
data class SimulationPositionEntity(
    @PrimaryKey
    val id: String,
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

@Entity(tableName = "simulation_history")
data class SimulationHistoryEntity(
    @PrimaryKey
    val id: String,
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
