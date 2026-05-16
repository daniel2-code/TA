package com.example.cryptonews.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        FinancialGoalEntity::class,
        PortfolioEntryEntity::class,
        PortfolioHistoryEntity::class,
        MarketAssetEntity::class,
        SavedPaperEntity::class,
        CachedNewsEntity::class,
        AcademyModuleEntity::class,
        AcademyProgressEntity::class,
        SimulationEntryEntity::class,
        SimulationPositionEntity::class,
        SimulationHistoryEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun financialGoalDao(): FinancialGoalDao
    abstract fun portfolioEntryDao(): PortfolioEntryDao
    abstract fun portfolioHistoryDao(): PortfolioHistoryDao
    abstract fun marketAssetDao(): MarketAssetDao
    abstract fun savedPaperDao(): SavedPaperDao
    abstract fun cachedNewsDao(): CachedNewsDao
    abstract fun academyDao(): AcademyDao
    abstract fun simulationDao(): SimulationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add new columns to users table
                database.execSQL("ALTER TABLE users ADD COLUMN password TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE users ADD COLUMN darkMode INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE users ADD COLUMN pushNotifications INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE users ADD COLUMN priceAlerts INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE users ADD COLUMN newsAlerts INTEGER NOT NULL DEFAULT 0")

                // Recreate saved_papers with new schema
                database.execSQL("DROP TABLE IF EXISTS saved_papers")
                database.execSQL("""
                    CREATE TABLE saved_papers (
                        paperId TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL DEFAULT '',
                        authors TEXT NOT NULL DEFAULT '',
                        publishDate TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL DEFAULT '',
                        difficulty TEXT NOT NULL DEFAULT '',
                        readTime TEXT NOT NULL DEFAULT '',
                        downloads INTEGER NOT NULL DEFAULT 0,
                        rating REAL NOT NULL DEFAULT 0,
                        abstract TEXT NOT NULL DEFAULT '',
                        tags TEXT NOT NULL DEFAULT '',
                        featured INTEGER NOT NULL DEFAULT 0,
                        url TEXT NOT NULL DEFAULT '',
                        source TEXT NOT NULL DEFAULT '',
                        content TEXT NOT NULL DEFAULT ''
                    )
                """)

                // Create cached_news table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS cached_news (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        summary TEXT NOT NULL DEFAULT '',
                        category TEXT NOT NULL DEFAULT '',
                        url TEXT NOT NULL DEFAULT '',
                        source TEXT NOT NULL DEFAULT '',
                        imageUrl TEXT NOT NULL DEFAULT '',
                        publishedAt TEXT NOT NULL DEFAULT '',
                        sentiment TEXT NOT NULL DEFAULT '',
                        cachedAt INTEGER NOT NULL DEFAULT 0
                    )
                """)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Drop old goals and portfolio_assets tables
                database.execSQL("DROP TABLE IF EXISTS goals")
                database.execSQL("DROP TABLE IF EXISTS portfolio_assets")

                // Create financial_goals table
                database.execSQL("""
                    CREATE TABLE financial_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        target REAL NOT NULL,
                        current REAL NOT NULL DEFAULT 0.0,
                        deadline TEXT NOT NULL,
                        priority TEXT NOT NULL
                    )
                """)

                // Create portfolio_entries table
                database.execSQL("""
                    CREATE TABLE portfolio_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assetName TEXT NOT NULL,
                        assetSymbol TEXT NOT NULL,
                        amount REAL NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """)

                // Create portfolio_history table
                database.execSQL("""
                    CREATE TABLE portfolio_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        assetSymbol TEXT NOT NULL,
                        totalAmount REAL NOT NULL,
                        recordedAt INTEGER NOT NULL
                    )
                """)

                // Add timeAgo column to cached_news
                database.execSQL("ALTER TABLE cached_news ADD COLUMN timeAgo TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add userId to financial_goals
                database.execSQL("ALTER TABLE financial_goals ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE financial_goals ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")

                // Add userId to portfolio_entries
                database.execSQL("ALTER TABLE portfolio_entries ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")

                // Add userId and value fields to portfolio_history
                database.execSQL("ALTER TABLE portfolio_history ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE portfolio_history ADD COLUMN priceUsd REAL NOT NULL DEFAULT 0.0")
                database.execSQL("ALTER TABLE portfolio_history ADD COLUMN totalValueUsd REAL NOT NULL DEFAULT 0.0")

                // Add userId to saved_papers
                database.execSQL("ALTER TABLE saved_papers ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
                
                // Fix cached_news schema mismatch (Remove sentiment, remove DEFAULTs)
                // This table is just a cache, so dropping and recreating is safe.
                database.execSQL("DROP TABLE IF EXISTS cached_news")
                database.execSQL("""
                    CREATE TABLE cached_news (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        category TEXT NOT NULL,
                        url TEXT NOT NULL,
                        source TEXT NOT NULL,
                        imageUrl TEXT NOT NULL,
                        publishedAt TEXT NOT NULL,
                        timeAgo TEXT NOT NULL,
                        cachedAt INTEGER NOT NULL
                    )
                """)

                // Create market_assets table (Corrected: removed DEFAULTs to match Entity)
                database.execSQL("""
                    CREATE TABLE market_assets (
                        id TEXT NOT NULL PRIMARY KEY,
                        symbol TEXT NOT NULL,
                        name TEXT NOT NULL,
                        priceUsd REAL NOT NULL,
                        changePercent24Hr REAL NOT NULL,
                        marketCapUsd REAL NOT NULL,
                        volumeUsd24Hr REAL NOT NULL,
                        cachedAt INTEGER NOT NULL
                    )
                """)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "crypto_news_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE users ADD COLUMN lastLoginAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE users ADD COLUMN isLoggedIn INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add EXP columns to users
                database.execSQL("ALTER TABLE users ADD COLUMN exp INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE users ADD COLUMN lastDailyRewardAt INTEGER NOT NULL DEFAULT 0")

                // Create academy_modules table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS academy_modules (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        level TEXT NOT NULL,
                        estimatedMinutes INTEGER NOT NULL,
                        url TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT ''
                    )
                """)

                // Create academy_progress table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS academy_progress (
                        userId INTEGER NOT NULL,
                        moduleId TEXT NOT NULL,
                        timeSpentSeconds INTEGER NOT NULL DEFAULT 0,
                        completed INTEGER NOT NULL DEFAULT 0,
                        expEarned INTEGER NOT NULL DEFAULT 0,
                        lastAccessedAt INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(userId, moduleId)
                    )
                """)
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE academy_modules ADD COLUMN content TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Empty migration just in case version 9 was missing
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add goalType to financial_goals
                database.execSQL("ALTER TABLE financial_goals ADD COLUMN goalType TEXT NOT NULL DEFAULT 'CUSTOM'")
                
                // Create simulation_positions table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS simulation_positions (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId INTEGER NOT NULL,
                        assetSymbol TEXT NOT NULL,
                        icon TEXT NOT NULL DEFAULT '',
                        type TEXT NOT NULL,
                        entryPrice REAL NOT NULL,
                        currentPrice REAL NOT NULL,
                        margin REAL NOT NULL,
                        leverage REAL NOT NULL,
                        quantity REAL NOT NULL,
                        liquidationPrice REAL NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """)

                // Create simulation_history table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS simulation_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId INTEGER NOT NULL,
                        assetSymbol TEXT NOT NULL,
                        icon TEXT NOT NULL DEFAULT '',
                        type TEXT NOT NULL,
                        entryPrice REAL NOT NULL,
                        closePrice REAL NOT NULL,
                        margin REAL NOT NULL,
                        leverage REAL NOT NULL,
                        realizedPnl REAL NOT NULL,
                        closedAt INTEGER NOT NULL
                    )
                """)
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Clear academy modules to force a refresh from assets
                database.execSQL("DELETE FROM academy_modules")
            }
        }
        
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Clear academy modules once again to apply the correct level mappings
                database.execSQL("DELETE FROM academy_modules")
            }
        }
    }
}
