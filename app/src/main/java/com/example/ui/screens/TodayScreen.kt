package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DailyTips
import com.example.domain.RankSystem
import com.example.domain.StreakEngine
import com.example.domain.UserProgress
import com.example.ui.components.FilizCard
import com.example.ui.components.LiveStreakTimerRing
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.RankBadgePill
import com.example.ui.theme.CreamText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold
import java.time.LocalDate

/**
 * Redesigned Bugün screen matching temiz-gun-sayaci__1__db541921.png:
 * - No manual daily completion button and no next-milestone card.
 * - Live auto-running tabular timer inside the 90-tick radial ring (isolated 1s leaf).
 * - Single-source-of-truth 365-day rank pill directly below the ring.
 * - Editable daily intention card + favoritable "Günün bilgisi" card.
 * - Full-width "Şu an dürtü hissediyorum" button navigating to Destek.
 */
@Composable
fun TodayScreen(
    progress: UserProgress,
    streakStartAt: Long,
    elapsedDays: Int,
    today: LocalDate,
    currentHour: Int,
    isTimerActive: Boolean,
    scrollState: ScrollState,
    onElapsedDaysChanged: (Int) -> Unit,
    onEditDayClick: () -> Unit,
    onResetClick: () -> Unit,
    onEditIntentionClick: () -> Unit,
    onOpenBadgesModal: () -> Unit,
    onToggleFavoriteTip: (Int) -> Unit,
    onUrgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember(currentHour) { StreakEngine.greetingForHour(currentHour) }
    val rankTitle = remember(elapsedDays) { RankSystem.rankTitleForStreak(elapsedDays) }
    val (tipId, tipText) = remember(elapsedDays) { DailyTips.tipForElapsedDays(elapsedDays) }
    val favoriteSet = remember(progress.favoriteTipIds) { progress.favoriteTipIds.toSet() }
    val isTipFavorited = tipId in favoriteSet
    val displayIntention = if (progress.intentionDate == today.toString()) {
        progress.dailyIntention.trim()
    } else {
        ""
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top bar: Greeting left + circular gold pencil & bordered Sıfırla pill right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = greeting,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    color = CreamText,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder)
                    ) {
                        IconButton(
                            onClick = onEditDayClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_start_day_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_edit),
                                contentDescription = "Günü düzenle",
                                tint = WarmGold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = NavyCard,
                        border = BorderStroke(1.dp, NavyBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onResetClick)
                            .testTag("reset_streak_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_reset),
                                contentDescription = null,
                                tint = CreamText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sıfırla",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = CreamText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LiveStreakTimerRing(
                streakStartAt = streakStartAt,
                elapsedDays = elapsedDays,
                goalDays = progress.goalDays,
                isTimerActive = isTimerActive,
                onElapsedDaysChanged = onElapsedDaysChanged
            )

            Spacer(modifier = Modifier.height(12.dp))

            RankBadgePill(
                title = rankTitle,
                onClick = onOpenBadgesModal
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Card 1: Daily Intention
            FilizCard(
                modifier = Modifier.testTag("intention_card"),
                onClick = onEditIntentionClick
            ) {
                Text(
                    text = "Bugünkü niyetin",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = WarmGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = displayIntention.ifEmpty { "Bugün kendine küçük bir söz ver..." },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        lineHeight = 25.sp
                    ),
                    color = if (displayIntention.isNotEmpty()) CreamText else SlateMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card 2: Günün bilgisi with favorite heart toggle
            FilizCard(modifier = Modifier.testTag("daily_tip_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Günün bilgisi",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = WarmGold
                    )
                    IconButton(
                        onClick = { onToggleFavoriteTip(tipId) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("favorite_tip_button")
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isTipFavorited) R.drawable.ic_heart_filled else R.drawable.ic_tab_support
                            ),
                            contentDescription = if (isTipFavorited) "Favorilerden çıkar" else "Favorilere ekle",
                            tint = WarmGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tipText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    color = CreamText
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedPillButton(
                text = "Şu an dürtü hissediyorum",
                onClick = onUrgeClick,
                testTag = "feel_urge_button"
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
