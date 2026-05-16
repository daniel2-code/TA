package com.example.cryptonews.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.ui.theme.*

enum class BadgeType {
    GREEN, RED, YELLOW, BLUE, PURPLE
}

@Composable
fun StatusBadge(
    text: String,
    type: BadgeType,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, borderColor) = when (type) {
        BadgeType.GREEN -> Triple(BadgeGreenBg, BadgeGreenText, Green500.copy(alpha = 0.3f))
        BadgeType.RED -> Triple(BadgeRedBg, BadgeRedText, Red500.copy(alpha = 0.3f))
        BadgeType.YELLOW -> Triple(BadgeYellowBg, BadgeYellowText, Yellow500.copy(alpha = 0.3f))
        BadgeType.BLUE -> Triple(BadgeBlueBg, BadgeBlueText, Blue500.copy(alpha = 0.3f))
        BadgeType.PURPLE -> Triple(BadgePurpleBg, BadgePurpleText, Purple500.copy(alpha = 0.3f))
    }

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun TrendBadge(
    priceChange: String,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    StatusBadge(
        text = priceChange,
        type = if (isPositive) BadgeType.GREEN else BadgeType.RED,
        modifier = modifier
    )
}

@Composable
fun CategoryBadge(
    category: String,
    modifier: Modifier = Modifier
) {
    StatusBadge(
        text = category,
        type = BadgeType.BLUE,
        modifier = modifier
    )
}

@Composable
fun PriorityBadge(
    priority: String,
    modifier: Modifier = Modifier
) {
    val type = when (priority.lowercase()) {
        "high" -> BadgeType.RED
        "medium" -> BadgeType.YELLOW
        "low" -> BadgeType.GREEN
        else -> BadgeType.BLUE
    }
    StatusBadge(
        text = priority,
        type = type,
        modifier = modifier
    )
}

@Composable
fun DifficultyBadge(
    difficulty: String,
    modifier: Modifier = Modifier
) {
    val type = when (difficulty.lowercase()) {
        "plankton" -> BadgeType.GREEN
        "dolphin" -> BadgeType.YELLOW
        "whale" -> BadgeType.PURPLE
        else -> BadgeType.BLUE
    }
    StatusBadge(
        text = difficulty,
        type = type,
        modifier = modifier
    )
}
