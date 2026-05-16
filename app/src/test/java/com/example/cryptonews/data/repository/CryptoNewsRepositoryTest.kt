package com.example.cryptonews.data.repository

import android.content.Context
import com.example.cryptonews.data.local.*
import com.example.cryptonews.data.model.*
import com.example.cryptonews.data.remote.CryptoNewsApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

class CryptoNewsRepositoryTest {

    private lateinit var repository: CryptoNewsRepository
    private val database: AppDatabase = mock()
    private val context: Context = mock()
    private val api: CryptoNewsApi = mock()

    // DAOs
    private val userDao: UserDao = mock()
    private val goalDao: FinancialGoalDao = mock()
    private val portfolioDao: PortfolioEntryDao = mock()
    private val marketDao: MarketAssetDao = mock()
    private val newsDao: CachedNewsDao = mock()
    private val paperDao: SavedPaperDao = mock()
    private val academyDao: AcademyDao = mock()
    private val simulationDao: SimulationDao = mock()

    @Before
    fun setup() {
        whenever(database.userDao()).thenReturn(userDao)
        whenever(database.financialGoalDao()).thenReturn(goalDao)
        whenever(database.portfolioEntryDao()).thenReturn(portfolioDao)
        whenever(database.marketAssetDao()).thenReturn(marketDao)
        whenever(database.cachedNewsDao()).thenReturn(newsDao)
        whenever(database.savedPaperDao()).thenReturn(paperDao)
        whenever(database.academyDao()).thenReturn(academyDao)
        whenever(database.simulationDao()).thenReturn(simulationDao)

        repository = CryptoNewsRepository(database, context, api)
    }

    // --- Use Case 1: News & Market ---
    @Test
    fun `fetchNews returns news from API and caches them`() = runTest {
        val mockArticles = listOf(
            ApiArticle(
                id = "1",
                title = "Title",
                description = "Summary",
                source = "Source",
                url = "url",
                imageUrl = "image",
                publishedOn = 1715068800L
            )
        )
        val response = NewsApiResponse(articles = mockArticles)
        whenever(api.getNews()).thenReturn(response)

        val result = repository.fetchNews()

        assertEquals(1, result.size)
        assertEquals("Title", result[0].title)
        verify(newsDao).insertAllNews(any())
    }

    @Test
    fun `refreshMarketOverview updates database with API data`() = runTest {
        val mockApiResponse = listOf(
            CoinGeckoMarketAsset(
                id = "bitcoin",
                symbol = "BTC",
                name = "Bitcoin",
                currentPrice = 65000.0,
                priceChangePercentage24h = 2.5,
                marketCap = 1.2e12,
                totalVolume = 3e10
            )
        )
        whenever(api.getMarketOverview()).thenReturn(mockApiResponse)

        val result = repository.refreshMarketOverview()

        assertEquals(1, result.size)
        assertEquals("BTC", result[0].symbol)
        verify(marketDao).insertAllMarketAssets(any())
    }

    // --- Use Case 2: Financial Planner ---
    @Test
    fun `initializeDefaultGoals creates mandatory goals if missing`() = runTest {
        whenever(goalDao.getAllGoals(1L)).thenReturn(flowOf(emptyList()))

        repository.initializeDefaultGoals(1L)

        // Verify 3 mandatory goals are inserted
        verify(goalDao, times(3)).insertGoal(any())
    }

    @Test
    fun `deleteGoal prevents deletion of mandatory goals`() = runTest {
        val mandatoryGoal = FinancialGoalEntity(1L, 1L, "Cash", 0.0, 0.0, "TBD", "high", "CASH")
        whenever(goalDao.getGoalById(1L)).thenReturn(mandatoryGoal)

        repository.deleteGoal(1L)

        verify(goalDao, never()).deleteGoalById(any())
    }

    // --- Use Case 3: Leveling System ---
    @Test
    fun `addExp updates role and grants balance when crossing Dolphin threshold`() = runTest {
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "plankton", exp = 95, virtualBalance = 1000.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        repository.addExp(1L, 10) // New exp = 105 (Dolphin)

        verify(userDao).updateExp(eq(1L), eq(105))
        verify(userDao).updateRole(eq(1L), eq("dolphin"))
        verify(userDao).updateVirtualBalance(eq(1L), eq(5000.0)) // 1000 + 4000 bonus
    }

    @Test
    fun `addExp updates role and grants balance when crossing Whale threshold`() = runTest {
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "dolphin", exp = 295, virtualBalance = 5000.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        repository.addExp(1L, 10) // New exp = 305 (Whale)

        verify(userDao).updateExp(eq(1L), eq(305))
        verify(userDao).updateRole(eq(1L), eq("whale"))
        verify(userDao).updateVirtualBalance(eq(1L), eq(10000.0)) // 5000 + 5000 bonus
    }

    // --- Use Case 4: Spot Trading ---
    @Test
    fun `executeSimulationTrade BUY fails if balance insufficient`() = runTest {
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "plankton", exp = 10, virtualBalance = 100.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        val result = repository.executeSimulationTrade(1L, "BTC", 1.0, 65000.0, "BUY")

        assertFalse(result)
        verify(userDao, never()).updateVirtualBalance(any(), any())
    }

    @Test
    fun `executeSimulationTrade BUY succeeds if balance enough`() = runTest {
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "plankton", exp = 10, virtualBalance = 70000.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        val result = repository.executeSimulationTrade(1L, "BTC", 1.0, 65000.0, "BUY")

        assertTrue(result)
        verify(userDao).updateVirtualBalance(eq(1L), eq(5000.0))
        verify(simulationDao).insertEntry(any())
    }

    // --- Use Case 5: Futures Trading ---
    @Test
    fun `executeFuturesTrade opens position correctly`() = runTest {
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "whale", exp = 400, virtualBalance = 10000.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        val result = repository.executeFuturesTrade(1L, "BTC", "LONG", 1000.0, 10.0, 65000.0)

        assertTrue(result)
        verify(userDao).updateVirtualBalance(eq(1L), eq(9000.0))
        verify(simulationDao).insertPosition(any())
    }

    @Test
    fun `closeFuturesPosition calculates PnL correctly and returns balance`() = runTest {
        val position = SimulationPositionEntity("pos1", 1L, "BTC", "", "LONG", 60000.0, 60000.0, 1000.0, 10.0, 0.1666, 54000.0)
        whenever(simulationDao.getPositionById("pos1", 1L)).thenReturn(position)
        val user = UserEntity(1L, "Test", "test@mail.com", "pass", 25, "123", "whale", exp = 400, virtualBalance = 9000.0)
        whenever(userDao.getUserById(1L)).thenReturn(user)

        // Close at 66000 (+10% price, 10x leverage = +100% PnL = +1000 margin)
        repository.closeFuturesPosition(1L, "pos1", 66000.0)

        // PnL = (66000 - 60000) * 0.1666 = 999.6 (approx 1000)
        // Return = 1000 (margin) + 1000 (pnl) = 2000
        // New balance = 9000 + 2000 = 11000
        val balanceCaptor = argumentCaptor<Double>()
        verify(userDao).updateVirtualBalance(eq(1L), balanceCaptor.capture())
        assertTrue(balanceCaptor.firstValue >= 10990.0)

        verify(simulationDao).insertHistory(any())
        verify(simulationDao).deletePosition("pos1", 1L)
    }

    // --- Use Case 8: Academy ---
    @Test
    fun `saveModuleProgress awards EXP and marks completed if time spent enough`() = runTest {
        val module = AcademyModuleEntity("m1", "Title", "plankton", 5, "url", "desc", "content")
        whenever(academyDao.getModuleById("m1")).thenReturn(module)
        whenever(academyDao.getProgress(1L, "m1")).thenReturn(null)
        
        // Est minutes = 5 (300 seconds)
        // Spent = 300 seconds
        val expEarned = repository.saveModuleProgress(1L, "m1", 300)

        assertEquals(20, expEarned)
        verify(academyDao).insertProgress(argThat { this.completed })
    }
}
