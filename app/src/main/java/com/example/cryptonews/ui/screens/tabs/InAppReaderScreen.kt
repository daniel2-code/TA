package com.example.cryptonews.ui.screens.tabs

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.data.model.AcademyModule
import com.example.cryptonews.data.model.ResearchPaper
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun InAppReaderScreen(
    title: String,
    content: String,
    metadata: String = "",
    onBack: () -> Unit,
    academyModule: AcademyModule? = null,
    researchPaper: ResearchPaper? = null,
    user: User? = null,
    repository: CryptoNewsRepository,
    onUserUpdate: (User) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var timeSpentSeconds by remember { mutableStateOf(0L) }
    var isTimerActive by remember { mutableStateOf(academyModule != null) }
    var showRewardDialog by remember { mutableStateOf(false) }
    var expEarned by remember { mutableStateOf(0) }

    // Auto-timer for Academy Modules
    LaunchedEffect(isTimerActive) {
        if (isTimerActive) {
            while (true) {
                delay(1000)
                timeSpentSeconds++
                
                // Save progress periodically every 10 seconds
                if (timeSpentSeconds % 10 == 0L && academyModule != null && user != null) {
                    repository.saveModuleProgress(user.id, academyModule.id, timeSpentSeconds)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Purple900)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (academyModule != null && user != null) {
                        scope.launch {
                            expEarned = repository.saveModuleProgress(user.id, academyModule.id, timeSpentSeconds)
                            if (expEarned > 0) {
                                val updatedUser = repository.getUserById(user.id)
                                if (updatedUser != null) onUserUpdate(updatedUser)
                                showRewardDialog = true
                            } else {
                                onBack()
                            }
                        }
                    } else {
                        onBack()
                    }
                }) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = TextPrimary)
                }
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (metadata.isNotEmpty()) {
                        Text(
                            text = metadata,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (academyModule != null) {
                    // Timer Display
                    Surface(
                        color = GlassWhite,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Timer, 
                                null, 
                                tint = Yellow400, 
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format("%02d:%02d", timeSpentSeconds / 60, timeSpentSeconds % 60),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Divider(color = GlassBorder, thickness = 0.5.dp)

            // Content
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(20.dp)
            ) {
                // Formatting content (simple markdown-like parser)
                val lines = content.split("\n")
                var i = 0
                while (i < lines.size) {
                    val line = lines[i].trim()
                    
                    if (line.startsWith("|") && line.endsWith("|")) {
                        val tableRows = mutableListOf<List<String>>()
                        while (i < lines.size && lines[i].trim().startsWith("|") && lines[i].trim().endsWith("|")) {
                            val rowLine = lines[i].trim()
                            if (!rowLine.contains("---")) {
                                val cols = rowLine.removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
                                tableRows.add(cols)
                            }
                            i++
                        }
                        if (tableRows.isNotEmpty()) {
                            MarkdownTable(tableRows)
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        continue
                    }

                    when {
                        line.startsWith("# ") -> {
                            Text(
                                text = line.removePrefix("# "),
                                color = TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                        line.startsWith("## ") -> {
                            Text(
                                text = line.removePrefix("## "),
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                            )
                        }
                        line.startsWith("### ") -> {
                            Text(
                                text = line.removePrefix("### "),
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }
                        line.startsWith("- ") || line.startsWith("* ") -> {
                            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("• ", color = Purple500, fontWeight = FontWeight.Bold)
                                Text(
                                    text = line.substring(2).replace("**", ""),
                                    color = TextSecondary,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        line.isEmpty() -> Spacer(modifier = Modifier.height(12.dp))
                        else -> {
                            Text(
                                text = line.replace("**", ""), // Simple strip of bold tags
                                color = TextSecondary,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                    i++
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                if (academyModule != null) {
                    Button(
                        onClick = {
                            scope.launch {
                            expEarned = repository.saveModuleProgress(user?.id ?: 0, academyModule.id, timeSpentSeconds)
                            if (expEarned > 0 && (user?.exp ?: 0) < 500) {
                                val updatedUser = user?.let { repository.getUserById(it.id) }
                                if (updatedUser != null) onUserUpdate(updatedUser)
                                showRewardDialog = true
                            } else {
                                onBack()
                            }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                    ) {
                        Text("Finish Reading")
                    }
                }
                
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showRewardDialog) {
        AlertDialog(
            onDismissRequest = { onBack() },
            title = { Text("Level Up Progress!") },
            text = { Text("You earned $expEarned EXP for reading this module!") },
            confirmButton = {
                TextButton(onClick = { onBack() }) {
                    Text("Great!")
                }
            },
            containerColor = SolidModalBg,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}

@Composable
fun MarkdownTable(rows: List<List<String>>) {
    if (rows.isEmpty()) return
    
    Surface(
        color = GlassWhite,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            rows.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEachIndexed { colIndex, cell ->
                        val weight = 1f / row.size
                        Text(
                            text = cell,
                            color = if (rowIndex == 0) TextPrimary else TextSecondary,
                            fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .weight(weight)
                                .padding(8.dp)
                        )
                        if (colIndex < row.size - 1) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(IntrinsicSize.Min)
                                    .background(GlassBorder)
                            )
                        }
                    }
                }
                if (rowIndex < rows.size - 1) {
                    Divider(color = GlassBorder, thickness = 1.dp)
                }
            }
        }
    }
}

