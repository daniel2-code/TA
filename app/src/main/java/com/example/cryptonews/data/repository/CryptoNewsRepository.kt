package com.example.cryptonews.data.repository

import com.example.cryptonews.data.local.*
import com.example.cryptonews.data.model.*
import com.example.cryptonews.data.remote.CryptoNewsApi
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class CryptoNewsRepository(
    private val database: AppDatabase,
    private val context: android.content.Context,
    private val api: CryptoNewsApi = CryptoNewsApi.create()
) {
    private val gson = Gson()

    // User operations
    fun getUser(): Flow<User?> = database.userDao().getUser().map { entity ->
        entity?.toUser()
    }
    
    suspend fun getUserById(userId: Long): User? = database.userDao().getUserById(userId)?.toUser()

    suspend fun getUserSync(): User? = database.userDao().getUserSync()?.toUser()
    suspend fun saveUser(user: User): Long {
        println("Saving user: ${user.email}, current id: ${user.id}")
        database.userDao().clearAllSessions()
        val toSave = user.copy(
            lastLoginAt = System.currentTimeMillis(),
            isLoggedIn = true
        ).toEntity()
        if (user.id == 0L) {
            val existing = database.userDao().getUserByEmail(user.email)
            if (existing != null) {
                println("Existing user found by email: ${existing.id}, updating...")
                database.userDao().updateUser(toSave.copy(id = existing.id))
                return existing.id
            }
        }
        val newId = database.userDao().insertUser(toSave)
        println("User saved/inserted with id: $newId")
        return newId
    }

    suspend fun updatePassword(userId: Long, currentPassword: String, newPassword: String): Boolean {
        val user = database.userDao().getUserSync() ?: return false
        if (user.password != currentPassword) return false
        database.userDao().updatePassword(userId, newPassword)
        return true
    }

    suspend fun updateDarkMode(userId: Long, enabled: Boolean) {
        database.userDao().updateDarkMode(userId, enabled)
    }

    suspend fun updatePushNotifications(userId: Long, enabled: Boolean) {
        database.userDao().updatePushNotifications(userId, enabled)
    }

    suspend fun updatePriceAlerts(userId: Long, enabled: Boolean) {
        database.userDao().updatePriceAlerts(userId, enabled)
    }

    suspend fun updateNewsAlerts(userId: Long, enabled: Boolean) {
        database.userDao().updateNewsAlerts(userId, enabled)
    }

    suspend fun updateUserRole(userId: Long, role: String) {
        database.userDao().updateRole(userId, role)
    }

    suspend fun login(email: String, password: String): User {
        println("Attempting login for: $email")
        val userEntity = database.userDao().getUserByEmail(email)
        if (userEntity == null) {
            println("Login failed: User $email not found in database")
            throw Exception("User not found")
        }
        if (userEntity.password != password) {
            println("Login failed: Incorrect password for $email")
            throw Exception("Incorrect password")
        }
        database.userDao().clearAllSessions()
        val updated = userEntity.copy(
            lastLoginAt = System.currentTimeMillis(),
            isLoggedIn = true
        )
        database.userDao().updateUser(updated)
        println("Login successful for $email, session updated.")
        return updated.toUser()
    }

    suspend fun logout() {
        database.userDao().clearAllSessions()
    }

    // News API operations
    suspend fun fetchNews(category: String? = null): List<NewsItem> {
        val timestamp = System.currentTimeMillis()
        return try {
            val response = if (category != null) {
                api.getNewsByCategory(categories = category, timestamp = timestamp)
            } else {
                api.getNews(timestamp = timestamp)
            }
            response.articles.map { it.toNewsItem() }.also { cacheNews(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            getCachedNews().first()
        }
    }

    suspend fun fetchResearch(query: String? = null): List<ResearchPaper> {
        val timestamp = System.currentTimeMillis()
        return try {
            val response = if (!query.isNullOrEmpty()) {
                api.searchNews(categories = query, timestamp = timestamp)
            } else {
                api.getResearch(timestamp = timestamp)
            }
            response.articles.map { it.toResearchPaper() }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getOrFetchResearchContent(paper: ResearchPaper, userId: Long): String {
        val savedPaper = database.savedPaperDao().getPaperById(paper.id, userId)
        if (savedPaper != null && savedPaper.content.isNotEmpty() && savedPaper.content != savedPaper.abstract) {
            return savedPaper.content
        }

        // Mocking full content fetch for research paper.
        // In a real app, this would use a scraper or a dedicated full-text API.
        val fullContent = """
            # ${paper.title}
            **Source:** ${paper.source} | **Category:** ${paper.category}
            
            ## Abstract
            ${paper.abstract}
            
            ## Full Analysis
            The cryptocurrency market remains a highly dynamic environment. This research explores the ${paper.category} landscape in depth.
            
            ### Market Context
            Current trends suggest a significant shift towards institutional adoption. The data analyzed shows a direct correlation between market sentiment and price volatility in the ${paper.category} sector.
            
            ### Methodology
            Our team analyzed 30 days of on-chain data and social sentiment to derive these conclusions. We focused on liquidity pools, transaction volume, and unique wallet interactions.
            
            ### Key Findings
            - **Growth**: A 15% increase in active addresses over the last quarter.
            - **Security**: Enhanced protocol security has led to higher trust scores.
            - **Integration**: Cross-chain compatibility is becoming a standard requirement for new projects.
            
            ## Conclusion
            The long-term outlook for ${paper.title} remains positive, provided the current growth trajectory continues.
            
            *Content generated for in-app reading demonstration.*
        """.trimIndent()
        
        // If it was already saved, update it. If not, we just return the content for the reader.
        if (savedPaper != null) {
            database.savedPaperDao().insertSavedPaper(savedPaper.copy(content = fullContent))
        }
        
        return fullContent
    }

    suspend fun fetchBreakingNews(): List<NewsItem> {
        return try {
            api.getBreakingNews().articles.map { it.toNewsItem() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchNews(query: String): List<NewsItem> {
        return try {
            api.searchNews(categories = query).articles.map { it.toNewsItem() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun cacheNews(news: List<NewsItem>) {
        val entities = news.map { it.toCachedEntity() }
        database.cachedNewsDao().insertAllNews(entities)
    }

    fun getCachedNews(): Flow<List<NewsItem>> = database.cachedNewsDao().getAllCachedNews()
        .map { entities -> entities.map { it.toNewsItem() } }

    // Market Overview Operations
    fun getMarketOverview(): Flow<List<MarketAsset>> = database.marketAssetDao().getAllMarketAssets()
        .map { entities -> entities.map { it.toMarketAsset() } }

    suspend fun refreshMarketOverview(): List<MarketAsset> {
        return try {
            val response = api.getMarketOverview()
            val assets = response.map { it.toMarketAsset() }
            val entities = assets.map { it.toEntity() }
            database.marketAssetDao().insertAllMarketAssets(entities)
            assets
        } catch (e: Exception) {
            e.printStackTrace()
            val dbAssets = database.marketAssetDao().getTopMarketAssets(10).map { it.toMarketAsset() }
            if (dbAssets.isEmpty()) {
                // Return mock fallback data if both API and DB fail
                val mockAssets = listOf(
                    MarketAsset("bitcoin", "BTC", "Bitcoin", 65000.0, 2.5, 1200000000000.0, 30000000000.0),
                    MarketAsset("ethereum", "ETH", "Ethereum", 3500.0, 1.8, 400000000000.0, 15000000000.0),
                    MarketAsset("solana", "SOL", "Solana", 145.0, -0.5, 60000000000.0, 5000000000.0),
                    MarketAsset("ripple", "XRP", "Ripple", 0.6, 0.2, 30000000000.0, 2000000000.0),
                    MarketAsset("cardano", "ADA", "Cardano", 0.45, 1.2, 15000000000.0, 1000000000.0)
                )
                // Cache mock data to prevent loading forever next time
                database.marketAssetDao().insertAllMarketAssets(mockAssets.map { it.toEntity() })
                mockAssets
            } else {
                dbAssets
            }
        }
    }
    
    suspend fun getMarketPrice(symbol: String): Double {
        val cached = database.marketAssetDao().getMarketAssetBySymbol(symbol.uppercase())
        return cached?.priceUsd ?: 0.0
    }

    // Financial Goal operations (User Specific)
    fun getAllGoals(userId: Long): Flow<List<FinancialGoal>> = 
        database.financialGoalDao().getAllGoals(userId).map { entities ->
            entities.map { it.toFinancialGoal() }
        }

    suspend fun insertGoal(goal: FinancialGoal): Long {
        val id = database.financialGoalDao().insertGoal(goal.toEntity())
        return id
    }

    suspend fun updateGoal(goal: FinancialGoal) {
        database.financialGoalDao().updateGoal(goal.toEntity())
    }

    suspend fun updateGoalProgress(goalId: Long, userId: Long, current: Double) {
        database.financialGoalDao().updateGoalProgress(goalId, current)
    }

    suspend fun updateGoalTarget(goalId: Long, userId: Long, target: Double) {
        val goal = database.financialGoalDao().getGoalById(goalId) ?: return
        database.financialGoalDao().updateGoal(
            goal.copy(target = target)
        )
    }

    suspend fun deleteGoal(goalId: Long) {
        val goal = database.financialGoalDao().getGoalById(goalId) ?: return
        // Prevent deletion of mandatory goals
        if (goal.goalType == "CASH" || goal.goalType == "EMERGENCY_FUND" || goal.goalType == "DEBT") {
            return
        }
        database.financialGoalDao().deleteGoalById(goalId)
    }
    
    suspend fun initializeDefaultGoals(userId: Long) {
        val existing = database.financialGoalDao().getAllGoals(userId).first()
        
        if (existing.none { it.goalType == "CASH" }) {
            database.financialGoalDao().insertGoal(FinancialGoalEntity(
                userId = userId, title = "Cash Savings", target = 0.0, current = 0.0,
                deadline = "TBD", priority = "high", goalType = "CASH"
            ))
        }
        if (existing.none { it.goalType == "EMERGENCY_FUND" }) {
            database.financialGoalDao().insertGoal(FinancialGoalEntity(
                userId = userId, title = "Emergency Fund (3 mo)", target = 0.0, current = 0.0,
                deadline = "TBD", priority = "medium", goalType = "EMERGENCY_FUND"
            ))
        }
        if (existing.none { it.goalType == "DEBT" }) {
            database.financialGoalDao().insertGoal(FinancialGoalEntity(
                userId = userId, title = "Debt Repayment", target = 0.0, current = 0.0,
                deadline = "TBD", priority = "low", goalType = "DEBT"
            ))
        }
    }

    // Portfolio Entry operations (User Specific, Dynamic Pricing)
    fun getAllPortfolioEntries(userId: Long): Flow<List<PortfolioEntry>> = 
        database.portfolioEntryDao().getAllEntries(userId)
            .map { entities -> entities.map { it.toPortfolioEntry() } }

    fun getPortfolioTotals(userId: Long): Flow<List<PortfolioTotal>> = 
        database.portfolioEntryDao().getTotalsBySymbol(userId)

    suspend fun addPortfolioEntry(userId: Long, assetName: String, assetSymbol: String, amount: Double): Long {
        val entry = PortfolioEntryEntity(
            userId = userId,
            assetName = assetName,
            assetSymbol = assetSymbol.uppercase(),
            amount = amount,
            updatedAt = System.currentTimeMillis()
        )
        val id = database.portfolioEntryDao().insertEntry(entry)

        // Record history snapshot with current market price
        recordPortfolioHistory(userId, assetSymbol.uppercase())

        return id
    }

    suspend fun deletePortfolioEntry(entryId: Long) {
        // Need to fetch entry first to know symbol and userId for history update... 
        // For simplicity, just delete query and let history reflect on next add/update
        database.portfolioEntryDao().deleteEntryById(entryId)
    }
    
    suspend fun initializeDefaultAssets(userId: Long) {
        val existing = database.portfolioEntryDao().getAllEntries(userId).first()
        if (existing.isEmpty()) {
            // Optional: Don't force defaults if isolating users, let them start empty.
            // Leaving empty for clean user experience.
        }
    }

    // Portfolio History operations (User Specific)
    private suspend fun recordPortfolioHistory(userId: Long, symbol: String) {
        val totals = database.portfolioEntryDao().getTotalsBySymbolSync(userId)
        val total = totals.find { it.assetSymbol == symbol }?.totalAmount ?: 0.0
        
        // Get current price
        val price = getMarketPrice(symbol)

        database.portfolioHistoryDao().insertHistory(
            PortfolioHistoryEntity(
                userId = userId,
                assetSymbol = symbol,
                totalAmount = total,
                priceUsd = price,
                totalValueUsd = total * price,
                recordedAt = System.currentTimeMillis()
            )
        )
    }

    fun getPortfolioHistory(userId: Long, symbol: String): Flow<List<PortfolioHistoryEntity>> =
        database.portfolioHistoryDao().getHistoryBySymbol(userId, symbol)

    fun getAllPortfolioHistory(userId: Long): Flow<List<PortfolioHistoryEntity>> =
        database.portfolioHistoryDao().getAllHistory(userId)
        
    suspend fun getMonthlyPortfolioChange(userId: Long): Double {
        val history = database.portfolioHistoryDao().getAllHistory(userId).firstOrNull() ?: emptyList()
        if (history.isEmpty()) return 0.0
        
        val now = System.currentTimeMillis()
        val oneMonthAgo = now - (30L * 24 * 60 * 60 * 1000)
        
        // Group by symbol to get latest value sum
        val currentTotals = database.portfolioEntryDao().getTotalsBySymbolSync(userId)
        var currentValue = 0.0
        currentTotals.forEach { 
             currentValue += it.totalAmount * getMarketPrice(it.assetSymbol)
        }
        
        // This is a simplified logic. 
        // Real monthly Change requires storing "Total Portfolio Value" snapshots daily.
        // For now, we return 0.0 or mock it, or best effort if we had history snapshots.
        return 0.0 
    }

    // Saved papers operations (User Specific)
    fun getSavedPaperIds(userId: Long): Flow<Set<String>> = database.savedPaperDao().getSavedPaperIds(userId)
        .map { it.toSet() }

    fun getSavedPapers(userId: Long): Flow<List<ResearchPaper>> = database.savedPaperDao().getAllSavedPapers(userId)
        .map { entities -> entities.map { it.toResearchPaper(gson) } }

    suspend fun savePaper(userId: Long, paper: ResearchPaper) {
        database.savedPaperDao().insertSavedPaper(paper.toEntity(gson, userId))
    }

    suspend fun deleteSavedPaper(userId: Long, paperId: String) {
        database.savedPaperDao().deletePaperById(paperId, userId)
    }

    suspend fun toggleSavedPaper(userId: Long, paper: ResearchPaper) {
        val isSaved = database.savedPaperDao().isPaperSaved(paper.id, userId)
        if (isSaved) {
            database.savedPaperDao().deletePaperById(paper.id, userId)
        } else {
            database.savedPaperDao().insertSavedPaper(paper.toEntity(gson, userId))
        }
    }

    suspend fun isPaperSaved(userId: Long, paperId: String): Boolean {
        return database.savedPaperDao().isPaperSaved(paperId, userId)
    }

    // ===== GAMIFICATION & EXP SYSTEM =====

    suspend fun addExp(userId: Long, amount: Int): Int {
        val user = database.userDao().getUserById(userId) ?: return 0
        val currentExp = user.exp
        val newExp = (currentExp + amount).coerceAtMost(500)
        database.userDao().updateExp(userId, newExp)
        
        // Check for level up and update role accordingly
        val currentRole = user.role
        val newRole = when {
            newExp >= 301 -> "whale"
            newExp >= 101 -> "dolphin"
            else -> user.role
        }
        
        if (newRole != currentRole && (
            (currentRole == "plankton" && (newRole == "dolphin" || newRole == "whale")) || 
            (currentRole == "dolphin" && newRole == "whale")
        )) {
            database.userDao().updateRole(userId, newRole)
            
            // Level-up Balance Grants (Accumulative)
            if (currentRole == "plankton" && newRole == "dolphin") {
                // Grant +$4,000 to reach $5,000 baseline
                database.userDao().updateVirtualBalance(userId, user.virtualBalance + 4000.0)
            } else if (currentRole == "dolphin" && newRole == "whale") {
                // Grant +$5,000 to reach $10,000 baseline
                database.userDao().updateVirtualBalance(userId, user.virtualBalance + 5000.0)
            } else if (currentRole == "plankton" && newRole == "whale") {
                // Rare case: jump direct from plankton to whale
                database.userDao().updateVirtualBalance(userId, user.virtualBalance + 9000.0)
            }
        }
        
        return newExp
    }

    suspend fun getExp(userId: Long): Int {
        return database.userDao().getExp(userId) ?: 0
    }

    suspend fun claimDailyReward(userId: Long): Boolean {
        val lastReward = database.userDao().getLastDailyRewardAt(userId) ?: 0L
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L
        
        // Check if 24 hours have passed since last reward
        if (now - lastReward >= oneDayMs) {
            addExp(userId, 5)
            database.userDao().updateLastDailyReward(userId, now)
            return true
        }
        return false
    }

    suspend fun canClaimDailyReward(userId: Long): Boolean {
        val lastReward = database.userDao().getLastDailyRewardAt(userId) ?: 0L
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L
        return now - lastReward >= oneDayMs
    }

    suspend fun onGoalCompleted(userId: Long) {
        addExp(userId, 50)
    }

    suspend fun onNewsRead(userId: Long) {
        addExp(userId, 10)
    }

    suspend fun onResearchRead(userId: Long) {
        addExp(userId, 10)
    }

    // ===== ACADEMY MODULE SYSTEM =====

    fun getAllModules(): Flow<List<AcademyModule>> = database.academyDao().getAllModules()
        .map { entities -> entities.map { it.toAcademyModule() } }

    fun getModulesByLevel(level: String): Flow<List<AcademyModule>> = database.academyDao().getModulesByLevel(level)
        .map { entities -> entities.map { it.toAcademyModule() } }

    suspend fun getModuleById(moduleId: String): AcademyModule? = 
        database.academyDao().getModuleById(moduleId)?.toAcademyModule()

    // ===== SIMULATION SYSTEM =====

    fun getSimulationEntries(userId: Long): Flow<List<SimulationEntry>> = 
        database.simulationDao().getAllEntries(userId).map { entities ->
            entities.map { it.toSimulationEntry() }
        }

    fun getSimulationPortfolio(userId: Long): Flow<List<SimulationTotal>> = 
        database.simulationDao().getTotalsBySymbol(userId)

    suspend fun executeSimulationTrade(
        userId: Long, 
        symbol: String, 
        amount: Double, 
        priceUsd: Double, 
        type: String
    ): Boolean {
        val user = database.userDao().getUserById(userId) ?: return false
        val cost = amount * priceUsd
        
        if (type == "BUY") {
            if (user.virtualBalance < cost) return false
            database.userDao().updateVirtualBalance(userId, user.virtualBalance - cost)
        } else {
            // SELL: Check if user has enough units (simple check from flow or query)
            // For now, allow sell and validate in UI or add a sync check here
            database.userDao().updateVirtualBalance(userId, user.virtualBalance + cost)
        }
        
        database.simulationDao().insertEntry(
            SimulationEntryEntity(
                userId = userId,
                assetSymbol = symbol.uppercase(),
                amount = amount,
                priceUsd = priceUsd,
                type = type
            )
        )
        return true
    }

    suspend fun resetSimulation(userId: Long) {
        val user = database.userDao().getUserById(userId)
        val initialBalance = when (user?.role) {
            "whale" -> 10000.0
            "dolphin" -> 5000.0
            else -> 1000.0
        }
        database.simulationDao().deleteAllEntriesForUser(userId)
        database.userDao().updateVirtualBalance(userId, initialBalance)
    }

    // --- Goal-Based Unlocking Logic ---
    suspend fun isSimulationUnlocked(userId: Long): Boolean {
        val exp = database.userDao().getExp(userId) ?: 0
        if (exp >= 101) return true // Dolphin or Whale always unlocked
        
        // For Plankton, check mandatory goals
        val goals = database.financialGoalDao().getAllGoals(userId).first()
        val hasCashGoal = goals.any { it.goalType == "CASH" && it.current >= 10_000_000.0 }
        val hasEmergencyFund = goals.any { it.goalType == "EMERGENCY_FUND" && it.current >= it.target && it.target > 0 }
        val hasDebtRepaid = goals.any { it.goalType == "DEBT" && it.current >= it.target && it.target > 0 }
        
        return hasCashGoal && hasEmergencyFund && hasDebtRepaid
    }

    fun getMandatoryGoalsSetStatus(userId: Long): Flow<Boolean> = 
        database.financialGoalDao().getAllGoals(userId).map { entities ->
            val cashGoal = entities.find { it.goalType == "CASH" }
            val efGoal = entities.find { it.goalType == "EMERGENCY_FUND" }
            val debtGoal = entities.find { it.goalType == "DEBT" }
            
            (cashGoal?.target ?: 0.0) > 0.0 && 
            (efGoal?.target ?: 0.0) > 0.0 && 
            (debtGoal?.target ?: 0.0) > 0.0
        }

    suspend fun areMandatoryGoalsSet(userId: Long): Boolean {
        return getMandatoryGoalsSetStatus(userId).first()
    }

    // --- Futures Trading ---
    fun getOpenPositions(userId: Long): Flow<List<SimulationPosition>> =
        database.simulationDao().getOpenPositions(userId).map { entities ->
            entities.map { it.toSimulationPosition() }
        }

    fun getFuturesHistory(userId: Long): Flow<List<SimulationHistory>> =
        database.simulationDao().getSimulationHistory(userId).map { entities ->
            entities.map { it.toSimulationHistory() }
        }

    suspend fun executeFuturesTrade(
        userId: Long,
        symbol: String,
        type: String, // "LONG" or "SHORT"
        margin: Double,
        leverage: Double,
        entryPrice: Double
    ): Boolean {
        val user = database.userDao().getUserById(userId) ?: return false
        if (user.virtualBalance < margin) return false

        // Deduct margin from balance
        database.userDao().updateVirtualBalance(userId, user.virtualBalance - margin)

        val quantity = (margin * leverage) / entryPrice
        val liquidationPrice = if (type == "LONG") {
            entryPrice * (1 - (1 / leverage))
        } else {
            entryPrice * (1 + (1 / leverage))
        }

        val position = SimulationPositionEntity(
            id = java.util.UUID.randomUUID().toString(),
            userId = userId,
            assetSymbol = symbol.uppercase(),
            icon = "", // Assuming you have an icon URL mechanism or defaults
            type = type,
            entryPrice = entryPrice,
            currentPrice = entryPrice,
            margin = margin,
            leverage = leverage,
            quantity = quantity,
            liquidationPrice = liquidationPrice
        )
        database.simulationDao().insertPosition(position)
        return true
    }

    suspend fun closeFuturesPosition(userId: Long, positionId: String, currentPrice: Double) {
        val position = database.simulationDao().getPositionById(positionId, userId) ?: return

        // Calculate PnL
        val priceDiff = if (position.type == "LONG") {
            currentPrice - position.entryPrice
        } else {
            position.entryPrice - currentPrice
        }
        val realizedPnl = priceDiff * position.quantity

        // Return margin + pnl to user balance
        val user = database.userDao().getUserById(userId)
        if (user != null) {
            val balanceUpdate = user.virtualBalance + position.margin + realizedPnl
            database.userDao().updateVirtualBalance(userId, balanceUpdate)
        }

        // Add history and delete open position
        val history = SimulationHistoryEntity(
            id = position.id,
            userId = userId,
            assetSymbol = position.assetSymbol,
            icon = position.icon,
            type = position.type,
            entryPrice = position.entryPrice,
            closePrice = currentPrice,
            margin = position.margin,
            leverage = position.leverage,
            realizedPnl = realizedPnl
        )
        database.simulationDao().insertHistory(history)
        database.simulationDao().deletePosition(positionId, userId)
    }

    suspend fun insertDefaultModules() {
        val assetManager = context.assets
        val levels = listOf("plankton", "dolphin", "whale")
        val modules = mutableListOf<AcademyModuleEntity>()

        for (level in levels) {
            try {
                val folderPath = "modul/$level"
                val files = assetManager.list(folderPath) ?: continue
                for (file in files) {
                    if (file.endsWith(".md")) {
                        try {
                            val filePath = "$folderPath/$file"
                            val content = assetManager.open(filePath).bufferedReader().use { it.readText() }
                            val id = file.removeSuffix(".md")
                            val parsedModule = parseMarkdownModule(id, level, content)
                            if (parsedModule != null) {
                                modules.add(parsedModule)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        if (modules.isNotEmpty()) {
            database.academyDao().insertAllModules(modules)
        }
    }

    private fun parseMarkdownModule(id: String, levelFolder: String, content: String): AcademyModuleEntity? {
        val frontmatterRegex = Regex("^---\\r?\\n(.*?)\\r?\\n---\\r?\\n(.*)", RegexOption.DOT_MATCHES_ALL)
        val match = frontmatterRegex.find(content.trim())
        
        if (match != null) {
            val frontmatter = match.groupValues[1]
            val textContent = match.groupValues[2].trim()
            
            var title = id.replace("-", " ").replaceFirstChar { it.uppercase() }
            var level = levelFolder // fallback
            var estimatedTime = 5
            
            frontmatter.lines().forEach { line ->
                val parts = line.split(":", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val value = parts[1].trim()
                    when (key) {
                        "title" -> title = value
                        "estimatedTime" -> estimatedTime = value.toIntOrNull() ?: estimatedTime
                        // Ignore level from frontmatter since files might still use old nomenclature like "beginner"
                    }
                }
            }
            
            // Use the directory name as the source of truth for the level
            val finalLevel = levelFolder.lowercase()
            
            return AcademyModuleEntity(
                id = id,
                title = title,
                level = finalLevel,
                estimatedMinutes = estimatedTime,
                url = "file:///android_asset/modul/$levelFolder/$id.md",
                description = textContent.take(100).replace("\n", " ") + "...",
                content = textContent
            )
        }
        return null
    }

    suspend fun getOrFetchModuleContent(moduleId: String): String {
        val module = database.academyDao().getModuleById(moduleId) ?: return ""
        if (module.content.isNotEmpty()) return module.content
        return "Content not available offline."
    }

    fun getModuleProgress(userId: Long): Flow<List<AcademyProgress>> = database.academyDao().getAllProgress(userId)
        .map { entities -> entities.map { it.toAcademyProgress() } }

    suspend fun getProgress(userId: Long, moduleId: String): AcademyProgress? = 
        database.academyDao().getProgress(userId, moduleId)?.toAcademyProgress()

    suspend fun saveModuleProgress(userId: Long, moduleId: String, timeSpentSeconds: Long): Int {
        val module = database.academyDao().getModuleById(moduleId) ?: return 0
        val estimatedSeconds = module.estimatedMinutes * 60L
        
        // Calculate EXP based on time percentage (max 20 EXP)
        val percentage = (timeSpentSeconds.toFloat() / estimatedSeconds).coerceAtMost(1f)
        val expEarned = (percentage * 20).toInt()
        
        val completed = timeSpentSeconds >= estimatedSeconds
        val now = System.currentTimeMillis()
        
        val existingProgress = database.academyDao().getProgress(userId, moduleId)
        if (existingProgress != null) {
            // Only add EXP if not previously completed or if earning more EXP
            val additionalExp = if (!existingProgress.completed && expEarned > existingProgress.expEarned) {
                expEarned - existingProgress.expEarned
            } else 0
            
            database.academyDao().updateProgress(
                userId, moduleId, timeSpentSeconds, completed, 
                maxOf(existingProgress.expEarned, expEarned), now
            )
            
            if (additionalExp > 0) {
                addExp(userId, additionalExp)
            }
            return additionalExp
        } else {
            database.academyDao().insertProgress(
                AcademyProgressEntity(userId, moduleId, timeSpentSeconds, completed, expEarned, now)
            )
            addExp(userId, expEarned)
            return expEarned
        }
    }

    // Extension functions for mapping
    private fun UserEntity.toUser() = User(
        id = id, name = name, email = email, password = password,
        age = age, phone = phone, role = role,
        darkMode = darkMode, pushNotifications = pushNotifications,
        priceAlerts = priceAlerts, newsAlerts = newsAlerts,
        lastLoginAt = lastLoginAt, isLoggedIn = isLoggedIn,
        exp = exp, lastDailyRewardAt = lastDailyRewardAt,
        virtualBalance = virtualBalance
    )

    private fun User.toEntity() = UserEntity(
        id = id, name = name, email = email, password = password,
        age = age, phone = phone, role = role,
        darkMode = darkMode, pushNotifications = pushNotifications,
        priceAlerts = priceAlerts, newsAlerts = newsAlerts,
        lastLoginAt = lastLoginAt, isLoggedIn = isLoggedIn,
        exp = exp, lastDailyRewardAt = lastDailyRewardAt,
        virtualBalance = virtualBalance
    )

    private fun SimulationEntryEntity.toSimulationEntry() = SimulationEntry(
        id = id, userId = userId, assetSymbol = assetSymbol,
        amount = amount, priceUsd = priceUsd, type = type, timestamp = timestamp
    )

    private fun FinancialGoalEntity.toFinancialGoal() = FinancialGoal(
        id = id, userId = userId, title = title, target = target,
        current = current, deadline = deadline, priority = priority,
        goalType = goalType, createdAt = createdAt
    )

    private fun FinancialGoal.toEntity() = FinancialGoalEntity(
        id = id, userId = userId, title = title, target = target,
        current = current, deadline = deadline, priority = priority,
        goalType = goalType, createdAt = createdAt
    )

    private fun PortfolioEntryEntity.toPortfolioEntry() = PortfolioEntry(
        id = id, userId = userId, assetName = assetName, assetSymbol = assetSymbol,
        amount = amount, updatedAt = updatedAt
    )
    
    private fun MarketAssetEntity.toMarketAsset() = MarketAsset(
        id = id, symbol = symbol, name = name,
        priceUsd = priceUsd, changePercent24Hr = changePercent24Hr,
        marketCapUsd = marketCapUsd, volumeUsd24Hr = volumeUsd24Hr
    )
    
    private fun MarketAsset.toEntity() = MarketAssetEntity(
        id = id, symbol = symbol, name = name,
        priceUsd = priceUsd, changePercent24Hr = changePercent24Hr,
        marketCapUsd = marketCapUsd, volumeUsd24Hr = volumeUsd24Hr
    )

    private fun NewsItem.toCachedEntity() = CachedNewsEntity(
        id = id, title = title, summary = summary, category = category,
        url = url, source = source, imageUrl = imageUrl,
        publishedAt = publishedAt, timeAgo = time
    )

    private fun CachedNewsEntity.toNewsItem() = NewsItem(
        id = id, title = title, summary = summary, category = category,
        trend = "up", time = timeAgo.ifEmpty { publishedAt },
        imageUrl = imageUrl, priceChange = "",
        url = url, source = source, publishedAt = publishedAt
    )

    private fun SavedPaperEntity.toResearchPaper(gson: Gson) = ResearchPaper(
        id = paperId, title = title,
        authors = try { gson.fromJson(authors, Array<String>::class.java).toList() } catch (e: Exception) { emptyList() },
        publishDate = publishDate, category = category, difficulty = difficulty,
        readTime = readTime, downloads = downloads, rating = rating,
        abstract = abstract,
        tags = try { gson.fromJson(tags, Array<String>::class.java).toList() } catch (e: Exception) { emptyList() },
        featured = featured, url = url, source = source, content = content
    )

    private fun ResearchPaper.toEntity(gson: Gson, userId: Long) = SavedPaperEntity(
        paperId = id, userId = userId, title = title,
        authors = gson.toJson(authors), publishDate = publishDate,
        category = category, difficulty = difficulty, readTime = readTime,
        downloads = downloads, rating = rating, abstract = abstract,
        tags = gson.toJson(tags), featured = featured, url = url,
        source = source, content = content
    )

    private fun AcademyModuleEntity.toAcademyModule() = AcademyModule(
        id = id, title = title, level = level,
        estimatedMinutes = estimatedMinutes, url = url, description = description, content = content
    )

    private fun AcademyProgressEntity.toAcademyProgress() = AcademyProgress(
        userId = userId, moduleId = moduleId, timeSpentSeconds = timeSpentSeconds,
        completed = completed, expEarned = expEarned, lastAccessedAt = lastAccessedAt
    )

    private fun SimulationPositionEntity.toSimulationPosition() = SimulationPosition(
        id = id, userId = userId, assetSymbol = assetSymbol, icon = icon,
        type = type, entryPrice = entryPrice, currentPrice = currentPrice,
        margin = margin, leverage = leverage, quantity = quantity,
        liquidationPrice = liquidationPrice, timestamp = timestamp
    )

    private fun SimulationHistoryEntity.toSimulationHistory() = SimulationHistory(
        id = id, userId = userId, assetSymbol = assetSymbol, icon = icon,
        type = type, entryPrice = entryPrice, closePrice = closePrice,
        margin = margin, leverage = leverage, realizedPnl = realizedPnl,
        closedAt = closedAt
    )
}
