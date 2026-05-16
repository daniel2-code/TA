package com.example.cryptonews.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.data.model.AcademyModule
import com.example.cryptonews.data.model.ResearchPaper
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.GlassBottomNav
import com.example.cryptonews.ui.components.GlassHeader
import com.example.cryptonews.ui.components.GradientBackground
import com.example.cryptonews.ui.screens.tabs.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.launch

enum class TabItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("Home", Icons.Filled.Home, Icons.Outlined.Home),
    Planner("Planner", Icons.Filled.PieChart, Icons.Outlined.PieChart),
    Learn("Learn", Icons.Filled.School, Icons.Outlined.School),
    Research("Research", Icons.Filled.Description, Icons.Outlined.Description),
    Profile("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun MainScreen(
    user: User?,
    onUserUpdate: (User) -> Unit,
    onLogout: () -> Unit,
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    repository: CryptoNewsRepository
) {
    var selectedTab by remember { mutableStateOf(TabItem.Home) }
    var showSettings by remember { mutableStateOf(false) }
    
    // Reading state
    var readingTitle by remember { mutableStateOf("") }
    var readingContent by remember { mutableStateOf("") }
    var readingMetadata by remember { mutableStateOf("") }
    var readingAcademyModule by remember { mutableStateOf<AcademyModule?>(null) }
    var readingResearchPaper by remember { mutableStateOf<ResearchPaper?>(null) }
    var showSimulation by remember { mutableStateOf(false) }
    var showMarketOverview by remember { mutableStateOf(false) }
    var selectedMarketAsset by remember { mutableStateOf<com.example.cryptonews.data.model.MarketAsset?>(null) }
    var isReading by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    
    // Level Up Notification state
    var previousLevel by remember { mutableStateOf(user?.level ?: "Plankton") }
    var showLevelUpDialog by remember { mutableStateOf(false) }
    var newLevelName by remember { mutableStateOf("") }

    // Detect Level Up
    LaunchedEffect(user?.level) {
        val currentLevel = user?.level ?: "Plankton"
        if (currentLevel != previousLevel) {
            // Only notify if it's an upgrade (rank order: Plankton < Dolphin < Whale)
            val levelRank = mapOf("Plankton" to 0, "Dolphin" to 1, "Whale" to 2)
            if ((levelRank[currentLevel] ?: 0) > (levelRank[previousLevel] ?: 0)) {
                newLevelName = currentLevel
                showLevelUpDialog = true
            }
            previousLevel = currentLevel
        }
    }
    GradientBackground(darkMode = darkMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // Header
            GlassHeader {
                Column {
                    Text(
                        text = "CryptoNews",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Welcome back, ${user?.name ?: "User"}",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            repository.logout()
                            onLogout()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Logout",
                        tint = TextSecondary
                    )
                }
            }

            // Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    showSettings -> SettingsTab(
                        user = user,
                        onDarkModeChange = onDarkModeChange,
                        onBack = { showSettings = false },
                        repository = repository
                    )
                    showSimulation -> SimulationTab(
                        repository = repository,
                        user = user,
                        onBack = { showSimulation = false }
                    )
                    isReading -> InAppReaderScreen(
                        title = readingTitle,
                        content = readingContent,
                        metadata = readingMetadata,
                        academyModule = readingAcademyModule,
                        researchPaper = readingResearchPaper,
                        user = user,
                        repository = repository,
                        onUserUpdate = onUserUpdate,
                        onBack = { isReading = false }
                    )
                    else -> when (selectedTab) {
                        TabItem.Home -> NewsTab(
                            repository = repository,
                            user = user,
                            onNavigateToPlanner = { selectedTab = TabItem.Planner },
                            onNavigateToSimulation = { showSimulation = true },
                            onNavigateToMarkets = { showMarketOverview = true }
                        )
                        TabItem.Planner -> FinancialPlannerTab(repository = repository, user = user)
                        TabItem.Learn -> AcademyTab(
                            repository = repository,
                            user = user,
                            onUserUpdate = onUserUpdate,
                            onReadModule = { module ->
                                scope.launch {
                                    readingTitle = module.title
                                    readingMetadata = "Level: ${module.level} • ${module.estimatedMinutes} min"
                                    readingAcademyModule = module
                                    readingResearchPaper = null
                                    readingContent = repository.getOrFetchModuleContent(module.id)
                                    isReading = true
                                }
                            }
                        )
                        TabItem.Research -> ResearchTab(
                            repository = repository, 
                            user = user,
                            onReadPaper = { paper ->
                                scope.launch {
                                    readingTitle = paper.title
                                    readingMetadata = "By ${paper.authors.joinToString(", ")} • ${paper.publishDate}"
                                    readingAcademyModule = null
                                    readingResearchPaper = paper
                                    readingContent = repository.getOrFetchResearchContent(paper, user?.id ?: 0)
                                    isReading = true
                                }
                            }
                        )
                        TabItem.Profile -> ProfileTab(
                            user = user,
                            onUserUpdate = onUserUpdate,
                            onSettingsClick = { showSettings = true },
                            repository = repository
                        )
                    }
                }

                // Overlay screens
                if (showMarketOverview) {
                    val assets by repository.getMarketOverview().collectAsState(initial = emptyList())
                    MarketListScreen(
                        assets = assets,
                        onBack = { showMarketOverview = false },
                        onAssetClick = { selectedMarketAsset = it }
                    )
                }

                if (selectedMarketAsset != null) {
                    AssetStatisticsDialog(
                        asset = selectedMarketAsset!!,
                        onDismiss = { selectedMarketAsset = null }
                    )
                }

                // Level Up Dialog
                if (showLevelUpDialog) {
                    AlertDialog(
                        onDismissRequest = { showLevelUpDialog = false },
                        containerColor = DarkSurface,
                        titleContentColor = Purple700,
                        textContentColor = TextPrimary,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Yellow400,
                                modifier = Modifier.size(48.dp)
                            )
                        },
                        title = {
                            Text(
                                "Congratulations!",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Level Up!",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Purple700
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "You have reached $newLevelName level!",
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                if (newLevelName == "Dolphin") {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "Altcoin trading is now unlocked on spot trading!",
                                        color = Green400,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (newLevelName == "Whale") {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        "Futures trading unlocked in simulation!",
                                        color = Green400,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = { showLevelUpDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                            ) {
                                Text("Continue")
                            }
                        }
                    )
                }
            }

            // Bottom Navigation
            GlassBottomNav {
                TabItem.values().forEach { tab ->
                    val isSelected = selectedTab == tab && !showSettings
                    Column(
                        modifier = Modifier
                            .clickable {
                                isReading = false
                                showSettings = false
                                showSimulation = false
                                showMarketOverview = false
                                selectedTab = tab
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .background(
                                if (isSelected) BadgeBlueBg else androidx.compose.ui.graphics.Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.title,
                            tint = if (isSelected) TextPrimary else TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.title,
                            color = if (isSelected) TextPrimary else TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
