package com.example.cryptonews

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.cryptonews.data.local.AppDatabase
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.navigation.CryptoNewsNavHost
import com.example.cryptonews.ui.theme.CryptoNewsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = CryptoNewsRepository(database, applicationContext)

        setContent {
            CryptoNewsTheme {
                CryptoNewsNavHost(
                    repository = repository,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
