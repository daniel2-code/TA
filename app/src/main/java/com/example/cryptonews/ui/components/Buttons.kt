package com.example.cryptonews.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cryptonews.ui.theme.*

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = false
) {
    val backgroundBrush = if (isPrimary) {
        Brush.horizontalGradient(listOf(Blue500, Purple500))
    } else {
        Brush.horizontalGradient(listOf(GlassWhite, GlassWhite))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundBrush)
            .border(1.dp, if (isPrimary) Color.Transparent else GlassBorder, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) TextPrimary else TextMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun SmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: BadgeType = BadgeType.BLUE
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
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
fun IconTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    type: BadgeType = BadgeType.BLUE
) {
    val (backgroundColor, textColor, borderColor) = when (type) {
        BadgeType.GREEN -> Triple(BadgeGreenBg, BadgeGreenText, Green500.copy(alpha = 0.3f))
        BadgeType.RED -> Triple(BadgeRedBg, BadgeRedText, Red500.copy(alpha = 0.3f))
        BadgeType.YELLOW -> Triple(BadgeYellowBg, BadgeYellowText, Yellow500.copy(alpha = 0.3f))
        BadgeType.BLUE -> Triple(BadgeBlueBg, BadgeBlueText, Blue500.copy(alpha = 0.3f))
        BadgeType.PURPLE -> Triple(BadgePurpleBg, BadgePurpleText, Purple500.copy(alpha = 0.3f))
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
