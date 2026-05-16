package com.example.cryptonews.ui.screens.tabs

import com.example.cryptonews.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.cryptonews.data.model.User
import com.example.cryptonews.data.repository.CryptoNewsRepository
import com.example.cryptonews.ui.components.*
import com.example.cryptonews.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ProfileTab(
    user: User?,
    onUserUpdate: (User) -> Unit,
    onSettingsClick: () -> Unit,
    repository: CryptoNewsRepository
) {
    var isEditing by remember { mutableStateOf(false) }
    var showQuiz by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(user?.name ?: "") }
    var email by remember { mutableStateOf(user?.email ?: "") }
    var age by remember { mutableStateOf(user?.age?.toString() ?: "") }
    var phone by remember { mutableStateOf(user?.phone ?: "") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(user) {
        name = user?.name ?: ""
        email = user?.email ?: ""
        age = user?.age?.toString() ?: ""
        phone = user?.phone ?: ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(Purple500, Blue500)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user?.name?.firstOrNull() ?: "U").toString().uppercase(),
                            color = TextPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = user?.name ?: "User",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = user?.email ?: "",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(
                            text = user?.role?.replaceFirstChar { it.uppercase() } ?: "Plankton",
                            type = when (user?.role?.lowercase()) {
                                "whale" -> BadgeType.PURPLE
                                "dolphin" -> BadgeType.YELLOW
                                else -> BadgeType.GREEN
                            }
                        )
                    }

                    // EXP Progress Section
                    user?.let { u ->
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        ExpProgressSection(
                            user = u,
                            repository = repository,
                            onUserUpdate = onUserUpdate
                        )
                    }
                }
            }
        }

        // Profile Details
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, tint = TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Profile Details", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = { isEditing = !isEditing }) {
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                            contentDescription = if (isEditing) "Cancel" else "Edit",
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isEditing) {
                    ProfileEditField("Full Name", name) { name = it }
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileEditField("Email", email) { email = it }
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileEditField("Age", age) { age = it }
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileEditField("Phone", phone) { phone = it }
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                val updatedUser = user?.copy(
                                    name = name,
                                    email = email,
                                    age = age.toIntOrNull() ?: 0,
                                    phone = phone
                                ) ?: User(
                                    name = name,
                                    email = email,
                                    password = user?.password ?: "",
                                    age = age.toIntOrNull() ?: 0,
                                    phone = phone
                                )
                                repository.saveUser(updatedUser)
                                onUserUpdate(updatedUser)
                                isEditing = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                    ) {
                        Text("Save Changes")
                    }
                } else {
                    ProfileDisplayField("Full Name", user?.name ?: "Not set")
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileDisplayField("Email", user?.email ?: "Not set")
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileDisplayField("Age", if ((user?.age ?: 0) > 0) user?.age.toString() else "Not set")
                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileDisplayField("Phone", if (user?.phone?.isNotEmpty() == true) user.phone else "Not set")
                }
            }
        }

        // Education & Quiz
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showQuiz = true },
                backgroundColor = BadgePurpleBg
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Purple700, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.School, null, tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Knowledge Level Quiz", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Test your crypto knowledge to level up!", color = TextSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.ArrowForward, null, tint = TextSecondary)
                }
            }
        }

        // Quick Actions
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, null, tint = TextPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Quick Actions", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                QuickActionItem(
                    icon = Icons.Default.Settings,
                    title = "Settings & Preferences",
                    subtitle = "Dark mode, notifications, privacy",
                    onClick = onSettingsClick
                )
            }
        }

        // CoinGecko Attribution
        item {
            val uriHandler = LocalUriHandler.current
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri("https://www.coingecko.com") }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = R.drawable.coingecko_logo,
                        contentDescription = "CoinGecko Logo",
                        modifier = Modifier.height(32.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Data provided by CoinGecko", color = TextSecondary, fontSize = 12.sp)
                    Text("Price data by CoinGecko", color = TextSecondary, fontSize = 12.sp)
                    Text("Source: CoinGecko", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Powered by CoinGecko API", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showQuiz) {
        QuizDialog(
            user = user,
            repository = repository,
            onDismiss = { showQuiz = false },
            onComplete = { newRole ->
                user?.let { onUserUpdate(it.copy(role = newRole)) }
                showQuiz = false
            }
        )
    }
}

@Composable
fun QuizDialog(
    user: User?,
    repository: CryptoNewsRepository,
    onDismiss: () -> Unit,
    onComplete: (String) -> Unit
) {
    val userId = user?.id ?: 0L
    val scope = rememberCoroutineScope()
    // Select 10 random questions
    val quizQuestions = remember { 
        com.example.cryptonews.data.model.QuizData.questions.shuffled().take(10) 
    }
    
    var currentQuestionIndex by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var isFinished by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SolidModalBg)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
            if (!isFinished) {
                // Quiz Ongoing
                val question = quizQuestions[currentQuestionIndex]
                
                Text(
                    text = "Question ${currentQuestionIndex + 1}/10",
                    color = Purple500,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = question.question,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                question.options.forEachIndexed { index, option ->
                    val isSelected = selectedOptionIndex == index
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedOptionIndex = index },
                        color = if (isSelected) Purple700.copy(alpha = 0.2f) else GlassWhite,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) Purple700 else GlassBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = Purple700)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option, color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        if (selectedOptionIndex == question.correctAnswerIndex) {
                            score++
                        }
                        
                        if (currentQuestionIndex < 9) {
                            currentQuestionIndex++
                            selectedOptionIndex = null
                        } else {
                            isFinished = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedOptionIndex != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                ) {
                    Text(if (currentQuestionIndex < 9) "Next Question" else "Finish Quiz")
                }
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Quit Quiz", color = TextSecondary)
                }
            } else {
                // Results Screen
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Yellow400,
                        modifier = Modifier.size(64.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text("Quiz Completed!", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text("Your Score: $score/10", color = TextSecondary, fontSize = 16.sp)
                    
                    val expEarned = when {
                        score > 8 -> 50 // > 80% (9, 10)
                        score >= 6 -> 25 // 60% - 80% (6, 7, 8)
                        else -> 5 // < 50% (0 - 5)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    if ((user?.exp ?: 0) < 500) {
                        Text(
                            "You earned:",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("+$expEarned EXP", color = Yellow400, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Star, contentDescription = "EXP", tint = Yellow400)
                        }
                    } else {
                         Text(
                            "Max Level Reached!",
                            color = Purple700,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "You're already at the top!",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = {
                            if ((user?.exp ?: 0) < 500) {
                                scope.launch {
                                    repository.addExp(userId, expEarned)
                                    onComplete("exp_$expEarned") // Signal completion to refresh parent state
                                }
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple700)
                    ) {
                        Text(if ((user?.exp ?: 0) < 500) "Claim EXP" else "Close")
                    }
                }
            }
        }
    }
}
}

@Composable
private fun ProfileDisplayField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(value, color = TextPrimary, fontSize = 14.sp)
    }
}

@Composable
private fun ProfileEditField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Purple700,
                unfocusedBorderColor = GlassBorder,
                focusedContainerColor = GlassWhite,
                unfocusedContainerColor = GlassWhite,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            singleLine = true
        )
    }
}

@Composable
private fun QuickActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = TextMuted)
    }
}

@Composable
private fun ExpProgressSection(
    user: User,
    repository: CryptoNewsRepository,
    onUserUpdate: (User) -> Unit
) {
    val scope = rememberCoroutineScope()
    var canClaimReward by remember { mutableStateOf(false) }
    var showRewardClaimed by remember { mutableStateOf(false) }

    LaunchedEffect(user.id) {
        canClaimReward = repository.canClaimDailyReward(user.id)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // EXP Progress bar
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
            Text(
                text = if (user.exp >= 500) "Max Level!" else "Next: ${user.expForNextLevel} EXP",
                color = TextMuted,
                fontSize = 12.sp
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

        Spacer(modifier = Modifier.height(12.dp))

        // Daily Reward Button
        if (canClaimReward && !showRewardClaimed && user.exp < 500) {
            Button(
                onClick = {
                    scope.launch {
                        val claimed = repository.claimDailyReward(user.id)
                        if (claimed) {
                            showRewardClaimed = true
                            canClaimReward = false
                            val newExp = repository.getExp(user.id)
                            onUserUpdate(user.copy(exp = newExp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Yellow500)
            ) {
                Icon(Icons.Default.CardGiftcard, null, tint = Purple900)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Claim Daily Reward (+5 EXP)", color = Purple900)
            }
        } else if (showRewardClaimed && user.exp < 500) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BadgeGreenBg)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("+5 EXP Claimed!", color = BadgeGreenText, fontWeight = FontWeight.Medium)
            }
        }
    }
}
