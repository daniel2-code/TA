package com.example.cryptonews.ui.screens.tabs

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cryptonews.data.model.AcademyModule
import com.example.cryptonews.data.model.AcademyProgress
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AcademyTab(
    repository: CryptoNewsRepository,
    user: User? = null,
    onUserUpdate: (User) -> Unit = {},
    onReadModule: (AcademyModule) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val modules by repository.getAllModules().collectAsState(initial = emptyList())
    val progress by repository.getModuleProgress(user?.id ?: 0L).collectAsState(initial = emptyList())
    var selectedModule by remember { mutableStateOf<AcademyModule?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Initialize modules if empty
    LaunchedEffect(Unit) {
        repository.insertDefaultModules()
        isLoading = false
    }

    val progressMap = progress.associateBy { it.moduleId }

    val groupedModules = modules.groupBy { it.level }
    val tabLevels = listOf("Plankton", "Dolphin", "Whale")
    var selectedTabIndex by remember { mutableStateOf(0) }
    
    val userLevel = user?.level ?: "Plankton"
    val userLevelIndex = tabLevels.indexOfFirst { it.equals(userLevel, ignoreCase = true) }.coerceAtLeast(0)

    val tabModuleMapping = mapOf(
        0 to listOf("plankton", "mulai-dari-sini", "dasar"),
        1 to listOf("dolphin", "lanjutan"),
        2 to listOf("whale", "profesional")
    )
    val levelNames = mapOf(
        "plankton" to "Plankton",
        "dolphin" to "Dolphin",
        "whale" to "Whale",
        "mulai-dari-sini" to "Mulai dari Sini",
        "dasar" to "Dasar",
        "lanjutan" to "Lanjutan",
        "profesional" to "Profesional"
    )

    LaunchedEffect(userLevelIndex) {
        if (selectedTabIndex > userLevelIndex) {
            selectedTabIndex = userLevelIndex
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Purple700)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Loading academy...", color = TextSecondary, fontSize = 14.sp)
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
                            Icon(Icons.Default.School, null, tint = TextPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Academy", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                        StatusBadge(
                            text = "${progress.count { it.completed }}/${modules.size} completed",
                            type = BadgeType.BLUE
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Pelajari dasar-dasar cryptocurrency dan trading dari modul-modul.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // EXP Progress
                    user?.let { u ->
                        ExpProgressCard(user = u)
                    }
                }
            }

            // Level Tabs
            item {
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = Purple500,
                    divider = { HorizontalDivider(color = GlassBorder) }
                ) {
                    tabLevels.forEachIndexed { index, title ->
                        val isLocked = index > userLevelIndex
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = {
                                if (!isLocked) {
                                    selectedTabIndex = index
                                }
                            },
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        title,
                                        color = if (isLocked) TextMuted else if (selectedTabIndex == index) Purple500 else TextPrimary,
                                        fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 14.sp
                                    )
                                    if (isLocked) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.Lock, contentDescription = "Locked", modifier = Modifier.size(12.dp), tint = TextMuted)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Show modules for the selected tab
            val activeLevels = tabModuleMapping[selectedTabIndex] ?: emptyList()
            activeLevels.forEach { level ->
                val levelModules = groupedModules[level] ?: emptyList()
                if (levelModules.isNotEmpty()) {
                    item {
                        Text(
                            text = levelNames[level] ?: level,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(levelModules, key = { it.id }) { module ->
                        val moduleProgress = progressMap[module.id]
                        ModuleCard(
                            module = module,
                            progress = moduleProgress,
                            onClick = { selectedModule = module }
                        )
                    }
                }
            }
        }
    }

    // Module Detail Dialog
    selectedModule?.let { module ->
        ModuleDetailDialog(
            module = module,
            progress = progressMap[module.id],
            onDismiss = { selectedModule = null },
            onReadInApp = {
                selectedModule = null
                onReadModule(module)
            }
        )
    }
}

@Composable
fun ExpProgressCard(user: User) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, null, tint = Yellow400, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${user.exp} EXP", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            StatusBadge(
                text = user.level.replaceFirstChar { it.uppercase() },
                type = when (user.level.lowercase()) {
                    "whale" -> BadgeType.PURPLE
                    "dolphin" -> BadgeType.YELLOW
                    else -> BadgeType.GREEN
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = { user.expProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = Purple500,
            trackColor = GlassBorder
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (user.exp >= 500) "Max Level!" else "Next: ${user.expForNextLevel} EXP",
            color = TextMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ModuleCard(
    module: AcademyModule,
    progress: AcademyProgress?,
    onClick: () -> Unit
) {
    val isCompleted = progress?.completed == true

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        backgroundColor = if (isCompleted) BadgeGreenBg.copy(alpha = 0.3f) else GlassWhite
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (isCompleted) Green500.copy(alpha = 0.2f) else Purple700.copy(alpha = 0.2f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = if (isCompleted) Green500 else Purple500,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = module.title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${module.estimatedMinutes} min",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    if (isCompleted) {
                        Text(
                            text = "+${progress?.expEarned ?: 0} EXP",
                            color = Green500,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextMuted
            )
        }
    }
}

@Composable
private fun ModuleDetailDialog(
    module: AcademyModule,
    progress: AcademyProgress?,
    onDismiss: () -> Unit,
    onReadInApp: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SolidModalBg)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = module.title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, null, tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = module.description.ifEmpty { "Learn about ${module.title} in this academy module." },
                    color = TextSecondary,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Read in App
                    Button(
                        onClick = onReadInApp,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                    ) {
                        Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Read Module")
                    }
                }
            }
        }
    }
}
