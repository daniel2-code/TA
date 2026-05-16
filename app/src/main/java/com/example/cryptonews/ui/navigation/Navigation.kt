package com.example.cryptonews.ui.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.screens.auth.AuthScreen
import com.example.cryptonews.ui.screens.main.MainScreen

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Auth : Screen("auth")
    object Main : Screen("main")
}

@Composable
fun CryptoNewsNavHost(
    repository: CryptoNewsRepository,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf<User?>(null) }
    var darkMode by remember { mutableStateOf(false) }

    // Collect user from repository
    val userFlow by repository.getUser().collectAsState(initial = null)
    var isSessionChecked by remember { mutableStateOf(false) }

    LaunchedEffect(userFlow) {
        currentUser = userFlow
        // Give a small delay for splash to feel natural
        kotlinx.coroutines.delay(1500)
        
        // Only navigate if we are currently on the Splash screen
        if (navController.currentDestination?.route == Screen.Splash.route) {
            isSessionChecked = true
            val destination = if (currentUser != null) Screen.Main.route else Screen.Auth.route
            navController.navigate(destination) {
                popUpTo(Screen.Splash.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            com.example.cryptonews.ui.screens.splash.SplashScreen()
        }
        
        composable(Screen.Auth.route) {
            AuthScreen(
                onLoginSuccess = { user ->
                    currentUser = user
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                },
                repository = repository
            )
        }

        composable(Screen.Main.route) {
            MainScreen(
                user = currentUser,
                onUserUpdate = { user -> currentUser = user },
                onLogout = {
                    scope.launch {
                        currentUser = null
                        repository.logout()
                        navController.navigate(Screen.Auth.route) {
                            popUpTo(Screen.Main.route) { inclusive = true }
                        }
                    }
                },
                darkMode = darkMode,
                onDarkModeChange = { darkMode = it },
                repository = repository
            )
        }
    }
}
