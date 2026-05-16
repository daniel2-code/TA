package com.example.cryptonews.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cryptonews.data.local.*
import com.example.cryptonews.data.model.*
import com.example.cryptonews.data.remote.CryptoNewsApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.verify
import org.mockito.kotlin.argumentCaptor
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class CryptoNewsRepositoryIntegrationTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: CryptoNewsRepository
    private lateinit var api: CryptoNewsApi
    private lateinit var context: Context

    // DAOs for direct verification
    private lateinit var userDao: UserDao
    private lateinit var newsDao: CachedNewsDao
    private lateinit var simulationDao: SimulationDao

    @Before
    fun createDb() {
        context = ApplicationProvider.getApplicationContext<Context>()
        // In-memory database is cleared after each test
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        
        userDao = database.userDao()
        newsDao = database.cachedNewsDao()
        simulationDao = database.simulationDao()
        
        api = mock()
        repository = CryptoNewsRepository(database, context, api)
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    @Test
    fun testNewsFetchingAndCachingIntegrity() = runTest {
        // 1. Prepare Mock API Response
        val mockArticles = listOf(
            ApiArticle(id = "1", title = "Integrasi Berita", description = "Test Deskripsi", source = "Source", url = "url")
        )
        val response = NewsApiResponse(articles = mockArticles)
        whenever(api.getNews(any(), anyOrNull(), any())).thenReturn(response)

        // 2. Execute Repository call
        repository.fetchNews()

        // 3. Verify Integration: Check if data exists in the REAL in-memory database
        val cachedNews = newsDao.getAllCachedNews().first()
        assertEquals(1, cachedNews.size)
        assertEquals("Integrasi Berita", cachedNews[0].title)
    }

    @Test
    fun testUserLevelingPersistence() = runTest {
        // 1. Setup real user in DB
        val initialUser = UserEntity(
            id = 1L,
            name = "Tester",
            email = "test@mail.com",
            exp = 95,
            virtualBalance = 1000.0,
            isLoggedIn = true
        )
        userDao.insertUser(initialUser)

        // 2. Add EXP through repository
        repository.addExp(1L, 10) // Should trigger Dolphin level (105 exp)

        // 3. Verify database state
        val updatedUser = userDao.getUserById(1L)
        assertNotNull(updatedUser)
        assertEquals(105, updatedUser?.exp)
        assertEquals("dolphin", updatedUser?.role)
        assertEquals(5000.0, updatedUser?.virtualBalance!!, 0.01)
    }

    @Test
    fun testFuturesTradingDataConsistency() = runTest {
        // 1. Setup user with enough balance
        val user = UserEntity(
            id = 1L,
            name = "Trader",
            email = "trade@mail.com",
            virtualBalance = 10000.0,
            role = "whale",
            isLoggedIn = true
        )
        userDao.insertUser(user)

        // 2. Open a Futures Position
        // BTC LONG, 1000 margin, 10x leverage, price 60000
        val success = repository.executeFuturesTrade(1L, "BTC", "LONG", 1000.0, 10.0, 60000.0)
        assertTrue(success)

        // 3. Verify atomicity: balance reduced and position created in DB
        val updatedUser = userDao.getUserById(1L)
        assertEquals(9000.0, updatedUser?.virtualBalance!!, 0.01)

        val positions = simulationDao.getOpenPositions(1L).first()
        assertEquals(1, positions.size)
        assertEquals("BTC", positions[0].assetSymbol)
        assertEquals(1000.0, positions[0].margin, 0.01)
        
        // 4. Close position at 66000 (+10% price, 10x leverage = +100% PnL = +1000)
        // Expected return: 1000 margin + 1000 profit = 2000
        // New balance: 9000 + 2000 = 11000
        repository.closeFuturesPosition(1L, positions[0].id, 66000.0)
        
        val finalUser = userDao.getUserById(1L)
        assertTrue("Balance should be around 11000", finalUser?.virtualBalance!! >= 10990.0)
        
        val openPositionsAfterClose = simulationDao.getOpenPositions(1L).first()
        assertTrue(openPositionsAfterClose.isEmpty())
        
        val history = simulationDao.getSimulationHistory(1L).first()
        assertEquals(1, history.size)
        assertEquals("BTC", history[0].assetSymbol)
    }
}
