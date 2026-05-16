package com.example.cryptonews.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.cryptonews.data.model.SimulationTotal
import com.example.cryptonews.data.model.PortfolioTotal

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    fun getUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getUserSync(): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET password = :newPassword WHERE id = :userId")
    suspend fun updatePassword(userId: Long, newPassword: String)

    @Query("UPDATE users SET darkMode = :darkMode WHERE id = :userId")
    suspend fun updateDarkMode(userId: Long, darkMode: Boolean)

    @Query("UPDATE users SET pushNotifications = :enabled WHERE id = :userId")
    suspend fun updatePushNotifications(userId: Long, enabled: Boolean)

    @Query("UPDATE users SET priceAlerts = :enabled WHERE id = :userId")
    suspend fun updatePriceAlerts(userId: Long, enabled: Boolean)

    @Query("UPDATE users SET newsAlerts = :enabled WHERE id = :userId")
    suspend fun updateNewsAlerts(userId: Long, enabled: Boolean)

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun updateRole(userId: Long, role: String)

    @Query("UPDATE users SET isLoggedIn = 0")
    suspend fun clearAllSessions()

    @Query("DELETE FROM users")
    suspend fun deleteAllUsers()

    @Query("UPDATE users SET exp = :exp WHERE id = :userId")
    suspend fun updateExp(userId: Long, exp: Int)

    @Query("UPDATE users SET lastDailyRewardAt = :timestamp WHERE id = :userId")
    suspend fun updateLastDailyReward(userId: Long, timestamp: Long)

    @Query("SELECT exp FROM users WHERE id = :userId")
    suspend fun getExp(userId: Long): Int?

    @Query("SELECT lastDailyRewardAt FROM users WHERE id = :userId")
    suspend fun getLastDailyRewardAt(userId: Long): Long?

    @Query("UPDATE users SET virtualBalance = :balance WHERE id = :userId")
    suspend fun updateVirtualBalance(userId: Long, balance: Double)
}

@Dao
interface FinancialGoalDao {
    @Query("SELECT * FROM financial_goals WHERE userId = :userId ORDER BY CASE priority WHEN 'high' THEN 1 WHEN 'medium' THEN 2 ELSE 3 END")
    fun getAllGoals(userId: Long): Flow<List<FinancialGoalEntity>>

    @Query("SELECT * FROM financial_goals WHERE id = :goalId")
    suspend fun getGoalById(goalId: Long): FinancialGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: FinancialGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: FinancialGoalEntity)

    @Query("UPDATE financial_goals SET current = :current WHERE id = :goalId")
    suspend fun updateGoalProgress(goalId: Long, current: Double)

    @Delete
    suspend fun deleteGoal(goal: FinancialGoalEntity)

    @Query("DELETE FROM financial_goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: Long)

    @Query("DELETE FROM financial_goals WHERE userId = :userId")
    suspend fun deleteAllGoalsForUser(userId: Long)
}

@Dao
interface PortfolioEntryDao {
    @Query("SELECT * FROM portfolio_entries WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getAllEntries(userId: Long): Flow<List<PortfolioEntryEntity>>

    @Query("SELECT * FROM portfolio_entries WHERE userId = :userId AND assetSymbol = :symbol ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestBySymbol(userId: Long, symbol: String): PortfolioEntryEntity?

    @Query("SELECT assetSymbol, SUM(amount) as totalAmount FROM portfolio_entries WHERE userId = :userId GROUP BY assetSymbol")
    fun getTotalsBySymbol(userId: Long): Flow<List<PortfolioTotal>>

    @Query("SELECT assetSymbol, SUM(amount) as totalAmount FROM portfolio_entries WHERE userId = :userId GROUP BY assetSymbol")
    suspend fun getTotalsBySymbolSync(userId: Long): List<PortfolioTotal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: PortfolioEntryEntity): Long

    @Delete
    suspend fun deleteEntry(entry: PortfolioEntryEntity)

    @Query("DELETE FROM portfolio_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)

    @Query("DELETE FROM portfolio_entries WHERE userId = :userId")
    suspend fun deleteAllEntriesForUser(userId: Long)
}



@Dao
interface PortfolioHistoryDao {
    @Query("SELECT * FROM portfolio_history WHERE userId = :userId AND assetSymbol = :symbol ORDER BY recordedAt DESC")
    fun getHistoryBySymbol(userId: Long, symbol: String): Flow<List<PortfolioHistoryEntity>>

    @Query("SELECT * FROM portfolio_history WHERE userId = :userId ORDER BY recordedAt DESC")
    fun getAllHistory(userId: Long): Flow<List<PortfolioHistoryEntity>>

    @Query("SELECT * FROM portfolio_history WHERE userId = :userId AND recordedAt >= :startTime ORDER BY recordedAt ASC")
    suspend fun getHistorySince(userId: Long, startTime: Long): List<PortfolioHistoryEntity>

    @Query("SELECT * FROM portfolio_history WHERE userId = :userId AND assetSymbol = :symbol ORDER BY recordedAt DESC LIMIT 1")
    suspend fun getLatestBySymbol(userId: Long, symbol: String): PortfolioHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: PortfolioHistoryEntity): Long

    @Query("DELETE FROM portfolio_history WHERE userId = :userId")
    suspend fun deleteAllHistoryForUser(userId: Long)
}

@Dao
interface MarketAssetDao {
    @Query("SELECT * FROM market_assets ORDER BY marketCapUsd DESC")
    fun getAllMarketAssets(): Flow<List<MarketAssetEntity>>

    @Query("SELECT * FROM market_assets ORDER BY marketCapUsd DESC LIMIT :limit")
    suspend fun getTopMarketAssets(limit: Int): List<MarketAssetEntity>

    @Query("SELECT * FROM market_assets WHERE symbol = :symbol LIMIT 1")
    suspend fun getMarketAssetBySymbol(symbol: String): MarketAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketAsset(asset: MarketAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMarketAssets(assets: List<MarketAssetEntity>)

    @Query("DELETE FROM market_assets")
    suspend fun deleteAllMarketAssets()
}

@Dao
interface SavedPaperDao {
    @Query("SELECT * FROM saved_papers WHERE userId = :userId")
    fun getAllSavedPapers(userId: Long): Flow<List<SavedPaperEntity>>

    @Query("SELECT * FROM saved_papers WHERE userId = :userId")
    suspend fun getAllSavedPapersSync(userId: Long): List<SavedPaperEntity>

    @Query("SELECT * FROM saved_papers WHERE paperId = :paperId AND userId = :userId")
    suspend fun getPaperById(paperId: String, userId: Long): SavedPaperEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPaper(paper: SavedPaperEntity)

    @Delete
    suspend fun deleteSavedPaper(paper: SavedPaperEntity)

    @Query("DELETE FROM saved_papers WHERE paperId = :paperId AND userId = :userId")
    suspend fun deletePaperById(paperId: String, userId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM saved_papers WHERE paperId = :paperId AND userId = :userId)")
    suspend fun isPaperSaved(paperId: String, userId: Long): Boolean

    @Query("SELECT paperId FROM saved_papers WHERE userId = :userId")
    fun getSavedPaperIds(userId: Long): Flow<List<String>>
}

@Dao
interface CachedNewsDao {
    @Query("SELECT * FROM cached_news ORDER BY cachedAt DESC")
    fun getAllCachedNews(): Flow<List<CachedNewsEntity>>

    @Query("SELECT * FROM cached_news WHERE category = :category ORDER BY cachedAt DESC")
    fun getNewsByCategory(category: String): Flow<List<CachedNewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNews(news: CachedNewsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllNews(news: List<CachedNewsEntity>)

    @Query("DELETE FROM cached_news WHERE cachedAt < :timestamp")
    suspend fun deleteOldNews(timestamp: Long)

    @Query("DELETE FROM cached_news")
    suspend fun deleteAllNews()
}

@Dao
interface AcademyDao {
    @Query("SELECT * FROM academy_modules ORDER BY level, title")
    fun getAllModules(): Flow<List<AcademyModuleEntity>>

    @Query("SELECT * FROM academy_modules WHERE level = :level ORDER BY title")
    fun getModulesByLevel(level: String): Flow<List<AcademyModuleEntity>>

    @Query("SELECT * FROM academy_modules WHERE id = :moduleId")
    suspend fun getModuleById(moduleId: String): AcademyModuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModule(module: AcademyModuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllModules(modules: List<AcademyModuleEntity>)

    @Query("SELECT * FROM academy_progress WHERE userId = :userId")
    fun getAllProgress(userId: Long): Flow<List<AcademyProgressEntity>>

    @Query("SELECT * FROM academy_progress WHERE userId = :userId AND moduleId = :moduleId")
    suspend fun getProgress(userId: Long, moduleId: String): AcademyProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: AcademyProgressEntity)

    @Query("UPDATE academy_progress SET timeSpentSeconds = :timeSpent, completed = :completed, expEarned = :expEarned, lastAccessedAt = :lastAccessed WHERE userId = :userId AND moduleId = :moduleId")
    suspend fun updateProgress(userId: Long, moduleId: String, timeSpent: Long, completed: Boolean, expEarned: Int, lastAccessed: Long)

    @Query("UPDATE academy_modules SET content = :content WHERE id = :moduleId")
    suspend fun updateContent(moduleId: String, content: String)

    @Query("DELETE FROM academy_modules")
    suspend fun deleteAllModules()
}

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulation_entries WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllEntries(userId: Long): Flow<List<SimulationEntryEntity>>

    @Query("SELECT assetSymbol, SUM(CASE WHEN type = 'BUY' THEN amount ELSE -amount END) as totalAmount FROM simulation_entries WHERE userId = :userId GROUP BY assetSymbol")
    fun getTotalsBySymbol(userId: Long): Flow<List<SimulationTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: SimulationEntryEntity): Long

    @Query("DELETE FROM simulation_entries WHERE userId = :userId")
    suspend fun deleteAllEntriesForUser(userId: Long)

    // --- Futures Positions ---
    @Query("SELECT * FROM simulation_positions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getOpenPositions(userId: Long): Flow<List<SimulationPositionEntity>>

    @Query("SELECT * FROM simulation_positions WHERE id = :positionId AND userId = :userId LIMIT 1")
    suspend fun getPositionById(positionId: String, userId: Long): SimulationPositionEntity?
    
    @Query("SELECT * FROM simulation_positions WHERE userId = :userId")
    suspend fun getOpenPositionsSync(userId: Long): List<SimulationPositionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosition(position: SimulationPositionEntity)
    
    @Update
    suspend fun updatePosition(position: SimulationPositionEntity)

    @Query("DELETE FROM simulation_positions WHERE id = :positionId AND userId = :userId")
    suspend fun deletePosition(positionId: String, userId: Long)

    @Query("DELETE FROM simulation_positions WHERE userId = :userId")
    suspend fun deleteAllPositionsForUser(userId: Long)

    // --- Simulation History ---
    @Query("SELECT * FROM simulation_history WHERE userId = :userId ORDER BY closedAt DESC")
    fun getSimulationHistory(userId: Long): Flow<List<SimulationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: SimulationHistoryEntity)

    @Query("DELETE FROM simulation_history WHERE userId = :userId")
    suspend fun deleteAllHistoryForUser(userId: Long)
}
