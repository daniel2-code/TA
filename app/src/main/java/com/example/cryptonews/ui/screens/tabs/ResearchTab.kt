package com.example.cryptonews.ui.screens.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.data.model.ResearchPaper
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.launch

private val allDifficulties = listOf("All", "Plankton", "Dolphin", "Whale")

// Difficulties available based on user role
private fun getDifficultiesForRole(role: String): List<String> {
    return when (role.lowercase()) {
        "plankton" -> listOf("All", "Plankton")
        "dolphin" -> listOf("All", "Plankton", "Dolphin")
        "whale" -> allDifficulties
        else -> listOf("All", "Plankton")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResearchTab(
    repository: CryptoNewsRepository,
    user: User? = null,
    onReadPaper: (ResearchPaper) -> Unit = {}
) {
    val userRole = user?.role ?: "plankton"
    val availableDifficulties = getDifficultiesForRole(userRole)

    var selectedCategory by remember { mutableStateOf("All") }
    var selectedDifficulty by remember { mutableStateOf("All") }
    var selectedTab by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var apiPapers by remember { mutableStateOf<List<ResearchPaper>>(emptyList()) }
    var availableCategories by remember { mutableStateOf(listOf("All")) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    // Collect saved paper IDs with userId isolation
    val savedPaperIds by repository.getSavedPaperIds(user?.id ?: 0L).collectAsState(initial = emptySet())

    // Collect saved papers for offline with userId isolation
    val savedPapers by repository.getSavedPapers(user?.id ?: 0L).collectAsState(initial = emptyList())

    // Determine level-based keywords
    val levelKeywords = remember(userRole) {
        when (userRole.lowercase()) {
            "plankton" -> "nft"
            "dolphin" -> "nft, ethereum, solana"
            "whale" -> "nft, ethereum, solana, bitcoin, defi, infrastructure"
            else -> "nft"
        }
    }

    // Load research papers from API with level-based keywords
    LaunchedEffect(userRole) {
        try {
            isLoading = true
            // Use the repository's new query capability
            apiPapers = repository.fetchResearch(levelKeywords)
            
            // Extract unique categories
            val categories = apiPapers.map { it.category }.distinct().filter { it.isNotEmpty() }
            availableCategories = listOf("All") + categories
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    fun refreshResearch() {
        scope.launch {
            isLoading = true
            try {
                // Refresh with current level keywords
                apiPapers = repository.fetchResearch(levelKeywords)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    // Filter papers based on role and user selection
    // Note: The API query already filters by topic, but we still apply 
    // local difficulty filtering if the API metadata supports it.
    val filteredPapers = apiPapers.filter { paper ->
        val categoryMatch = selectedCategory == "All" || paper.category.equals(selectedCategory, ignoreCase = true)
        val difficultyMatch = selectedDifficulty == "All" || paper.difficulty == selectedDifficulty
        val roleAllowed = when (userRole.lowercase()) {
            "plankton" -> paper.difficulty == "Plankton"
            "dolphin" -> paper.difficulty != "Whale"
            else -> true
        }
        categoryMatch && difficultyMatch && roleAllowed
    }

    val tabs = listOf("All Papers", "Saved")

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Purple700)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Loading research...", color = TextSecondary, fontSize = 14.sp)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MenuBook, null, tint = TextPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Research Papers", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                StatusBadge(text = "${filteredPapers.size} papers", type = BadgeType.BLUE)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Level: ${userRole.replaceFirstChar { it.uppercase() }}",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = { refreshResearch() }) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Access the latest research and analysis on cryptocurrency, blockchain technology, and digital assets.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Category filters
                    if (availableCategories.size > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FilterList, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Category:", color = TextSecondary, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableCategories.take(6).forEach { category ->
                                val displayName = if (category == "All") "All" else category.replaceFirstChar { it.uppercase() }
                                FilterChip(
                                    selected = selectedCategory.equals(category, ignoreCase = true),
                                    onClick = { selectedCategory = category },
                                    label = { Text(displayName, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BadgeBlueBg,
                                        selectedLabelColor = BadgeBlueText,
                                        containerColor = GlassWhite,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Difficulty filters
                    Text("Difficulty:", color = TextSecondary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableDifficulties.forEach { difficulty ->
                            FilterChip(
                                selected = selectedDifficulty == difficulty,
                                onClick = { selectedDifficulty = difficulty },
                                label = { Text(difficulty, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BadgePurpleBg,
                                    selectedLabelColor = BadgePurpleText,
                                    containerColor = GlassWhite,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // Tabs
            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = GlassWhite,
                    contentColor = TextPrimary,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(title, fontSize = 14.sp)
                                    if (index == 2 && savedPaperIds.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("(${savedPaperIds.size})", fontSize = 12.sp, color = TextMuted)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Papers
            val displayPapers = when (selectedTab) {
                0 -> filteredPapers
                1 -> savedPapers
                else -> filteredPapers
            }

            if (displayPapers.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                if (selectedTab == 2) Icons.Default.Star else Icons.Default.MenuBook,
                                null,
                                tint = TextMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                if (selectedTab == 2) "No saved papers yet" else "No papers found",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                if (selectedTab == 2)
                                    "Save papers by clicking the star icon to read them offline later."
                                else
                                    "Try adjusting your filters or check back later.",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                items(displayPapers, key = { it.id }) { paper ->
                    PaperCard(
                        paper = paper,
                        isSaved = savedPaperIds.contains(paper.id),
                        onToggleSave = {
                            scope.launch {
                                user?.id?.let { userId ->
                                    repository.toggleSavedPaper(userId, paper)
                                }
                            }
                        },
                        onRead = {
                            onReadPaper(paper)
                        }
                    )
                }
            }

            // Level up hint for non-whale users
            if (userRole.lowercase() != "whale") {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.TrendingUp, null, tint = Purple700, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Unlock more research",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "Take the knowledge test in Profile to access whale papers.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaperCard(
    paper: ResearchPaper,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onRead: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isSaved) {
                        StatusBadge(text = "Saved", type = BadgeType.GREEN)
                    }
                    DifficultyBadge(difficulty = paper.difficulty)
                    if (paper.category.isNotEmpty()) {
                        CategoryBadge(category = paper.category)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(paper.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Text(paper.abstract, color = TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Star else Icons.Default.StarOutline,
                    contentDescription = if (isSaved) "Remove from saved" else "Save for offline",
                    tint = if (isSaved) Yellow400 else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Person, null, tint = TextMuted, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(paper.authors.joinToString(", ").ifEmpty { paper.source }, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Default.CalendarToday, null, tint = TextMuted, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(paper.publishDate.take(10), color = TextMuted, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(paper.readTime, color = TextMuted, fontSize = 12.sp)
                if (paper.downloads > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Download, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(paper.downloads.toString(), color = TextMuted, fontSize = 12.sp)
                    }
                }
                if (paper.rating > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, null, tint = Yellow400, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(paper.rating.toString(), color = TextMuted, fontSize = 12.sp)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton(text = "Read", onClick = onRead, type = BadgeType.BLUE)
                SmallButton(text = if (isSaved) "Saved" else "Save", onClick = onToggleSave, type = if (isSaved) BadgeType.GREEN else BadgeType.PURPLE)
            }
        }

        if (paper.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                paper.tags.take(5).forEach { tag ->
                    Text(
                        text = "#$tag",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(GlassWhite)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
