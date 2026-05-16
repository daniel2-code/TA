package com.example.cryptonews.data.remote

import com.example.cryptonews.data.model.NewsApiResponse
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface CryptoNewsApi {

    @GET("data/v2/news/")
    suspend fun getNews(
        @Query("lang") lang: String = "EN",
        @Query("categories") categories: String? = null,
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse

    @GET("data/v2/news/")
    suspend fun getResearch(
        @Query("lang") lang: String = "EN",
        @Query("categories") categories: String = "Research",
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse

    @GET("data/v2/news/")
    suspend fun getBreakingNews(
        @Query("lang") lang: String = "EN",
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse

    @GET("data/v2/news/")
    suspend fun getTrendingNews(
        @Query("lang") lang: String = "EN",
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse

    @GET("data/v2/news/")
    suspend fun searchNews(
        @Query("lang") lang: String = "EN",
        @Query("categories") categories: String,
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse

    @GET("data/v2/news/")
    suspend fun getNewsByCategory(
        @Query("lang") lang: String = "EN",
        @Query("categories") categories: String,
        @Query("t") timestamp: Long = System.currentTimeMillis()
    ): NewsApiResponse
    
    // CoinGecko Market Data
    @GET
    suspend fun getMarketOverview(
        @Url url: String = "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&order=market_cap_desc&per_page=50&page=1&sparkline=false",
        @Header("x-cg-demo-api-key") apiKey: String = "CG-5Gu5dAdkoMF2qyMoT53ibgKR"
    ): List<com.example.cryptonews.data.model.CoinGeckoMarketAsset>

    companion object {
        private const val BASE_URL = "https://min-api.cryptocompare.com/"
        private const val COINGECKO_BASE_URL = "https://api.coingecko.com/api/v3/"

        fun create(): CryptoNewsApi {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .addInterceptor { chain ->
                    val originalRequest = chain.request()
                    
                    // Add API key for CryptoCompare requests
                    val requestBuilder = originalRequest.newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    
                    if (originalRequest.url.host.contains("cryptocompare.com")) {
                        // TODO: Insert valid CryptoCompare API Key
                        requestBuilder.header("authorization", "Apikey 6925015a36da702a5880ff4c8b940894f4e6283c30a9854d4ebf8f209ef9baa3")
                    }
                    
                    val request = requestBuilder.build()
                    chain.proceed(request)
                }
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(CryptoNewsApi::class.java)
        }
    }
}
