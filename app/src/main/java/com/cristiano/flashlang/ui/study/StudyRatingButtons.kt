package com.cristiano.flashlang.ui.study

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cristiano.flashlang.data.model.Card as FlashCard
import com.cristiano.flashlang.data.scheduler.CardScheduleState
import com.cristiano.flashlang.data.scheduler.ReviewRating
import com.cristiano.flashlang.data.scheduler.Scheduler
import com.cristiano.flashlang.ui.theme.BadgeAmberBackgroundDark
import com.cristiano.flashlang.ui.theme.BadgeAmberBackgroundLight
import com.cristiano.flashlang.ui.theme.BadgeAmberTextDark
import com.cristiano.flashlang.ui.theme.BadgeAmberTextLight
import com.cristiano.flashlang.ui.theme.BadgeGreenBackgroundDark
import com.cristiano.flashlang.ui.theme.BadgeGreenBackgroundLight
import com.cristiano.flashlang.ui.theme.BadgeGreenTextDark
import com.cristiano.flashlang.ui.theme.BadgeGreenTextLight
import kotlin.math.roundToInt

fun formatPredictedInterval(
    card: FlashCard,
    rating: ReviewRating,
    now: Long = System.currentTimeMillis(),
): String {
    if (rating == ReviewRating.AGAIN) {
        return "2 min"
    }

    if (!Scheduler.isGraduated(card.intervalDays)) {
        return when (rating) {
            ReviewRating.AGAIN -> "2 min"
            ReviewRating.HARD -> "10 min"
            ReviewRating.GOOD -> "15 min"
            ReviewRating.EASY -> "4 d"
        }
    }

    val current = CardScheduleState(
        easeFactor = card.easeFactor,
        intervalDays = card.intervalDays,
        repetitions = card.repetitions,
        dueAt = card.dueAt,
    )
    val next = Scheduler.review(current, rating, now)
    return if (next.intervalDays == 0) {
        val diffMinutes = ((next.dueAt - now) / 60_000L).coerceAtLeast(1)
        "$diffMinutes min"
    } else {
        formatIntervalDays(next.intervalDays)
    }
}

fun formatIntervalDays(days: Int): String {
    return when {
        days <= 1 -> "1 d"
        days < 30 -> "$days d"
        days < 365 -> "${(days / 30.0).roundToInt().coerceAtLeast(1)} m"
        else -> "${(days / 365.0).roundToInt().coerceAtLeast(1)} a"
    }
}

fun formatRatingSubtitle(card: FlashCard, rating: ReviewRating): String {
    return formatPredictedInterval(card, rating)
}

@Composable
fun StudyRatingBar(
    card: FlashCard,
    enabled: Boolean,
    onRate: (ReviewRating) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val amberBg = if (isDark) BadgeAmberBackgroundDark else BadgeAmberBackgroundLight
    val amberText = if (isDark) BadgeAmberTextDark else BadgeAmberTextLight
    val greenBg = if (isDark) BadgeGreenBackgroundDark else BadgeGreenBackgroundLight
    val greenText = if (isDark) BadgeGreenTextDark else BadgeGreenTextLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudyRatingCardButton(
            title = "De novo",
            subtitle = formatRatingSubtitle(card, ReviewRating.AGAIN),
            icon = Icons.Outlined.Timer,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            enabled = enabled,
            onClick = { onRate(ReviewRating.AGAIN) },
            modifier = Modifier.weight(1f),
        )
        StudyRatingCardButton(
            title = "Difícil",
            subtitle = formatRatingSubtitle(card, ReviewRating.HARD),
            icon = Icons.Outlined.Schedule,
            containerColor = amberBg,
            contentColor = amberText,
            enabled = enabled,
            onClick = { onRate(ReviewRating.HARD) },
            modifier = Modifier.weight(1f),
        )
        StudyRatingCardButton(
            title = "Bom",
            subtitle = formatRatingSubtitle(card, ReviewRating.GOOD),
            icon = Icons.Outlined.Update,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            enabled = enabled,
            onClick = { onRate(ReviewRating.GOOD) },
            modifier = Modifier.weight(1f),
        )
        StudyRatingCardButton(
            title = "Fácil",
            subtitle = formatRatingSubtitle(card, ReviewRating.EASY),
            icon = Icons.Outlined.Verified,
            containerColor = greenBg,
            contentColor = greenText,
            enabled = enabled,
            onClick = { onRate(ReviewRating.EASY) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StudyRatingCardButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
