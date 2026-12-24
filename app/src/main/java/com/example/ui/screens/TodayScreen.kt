package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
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
import com.example.domain.BadgesAndPhases
import com.example.domain.RankSystem
import com.example.domain.StreakEngine
import com.example.domain.UserProgress
import com.example.ui.components.FilizCard
import com.example.ui.components.GoldPillButton
import com.example.ui.components.OutlinedPillButton
import com.example.ui.components.RadialTickRing
import com.example.ui.components.RankBadgePill
import com.example.ui.theme.CreamText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TodayScreen(
    progress: UserProgress,
    today: LocalDate,
    currentHour: Int,
    onEditDayClick: () -> Unit,
    onResetClick: () -> Unit,
    onEditIntentionClick: () -> Unit,
    onOpenBadgesModal: () -> Unit,
    onCheckInToday: () -> Unit,
    onUrgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    val greeting = StreakEngine.greetingForHour(currentHour)
    val isRelapsedToday = remember(today, progress.relapseDates, progress.streakResetAt, zone) {
        StreakEngine.isRelapsedOnDate(today, progress.relapseDates, progress.streakResetAt, zone)
    }
    val isCheckedInToday = remember(today, progress.cleanDates, progress.relapseDates, progress.streakResetAt, zone) {
        StreakEngine.isEffectivelyCleanOnDate(
            date = today,
            cleanDates = progress.cleanDates,
            relapseDates = progress.relapseDates,
            streakResetAt = progress.streakResetAt,
            today = today,
            zoneId = zone
        )
    }
    val rankTitle = remember(progress.currentStreak) {
        RankSystem.rankTitleForStreak(progress.currentStreak)
    }
    val milestone = remember(progress.currentStreak) {
        BadgesAndPhases.nextStreakMilestone(progress.currentStreak)
    }
    val displayIntention = if (progress.intentionDate == today.toString()) {
        progress.dailyIntention.trim()
    } else {
        ""
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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

            // Top bar: Greeting left + circular edit button & bordered Sıfırla pill right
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

            Spacer(modifier = Modifier.height(22.dp))

            RadialTickRing(
                currentStreak = progress.currentStreak,
                goalDays = progress.goalDays,
                size = 278.dp
            )

            Spacer(modifier = Modifier.height(18.dp))

            RankBadgePill(title = rankTitle)

            Spacer(modifier = Modifier.height(24.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

            // Card 2: Next Milestone -> opens Badges & Phases
            FilizCard(
                modifier = Modifier.testTag("milestone_card"),
                onClick = onOpenBadgesModal
            ) {
                if (milestone != null) {
                    val (badge, daysLeft) = milestone
                    Text(
                        text = "Sıradaki kilometre taşı: ${badge.threshold}. gün",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$daysLeft gün kaldı",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                        color = CreamText
                    )
                } else {
                    Text(
                        text = "Tüm seri kilometre taşları tamamlandı",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = WarmGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${progress.currentStreak} gün temiz — yolculuğun sürüyor",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                        color = CreamText
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            val primaryLabel = when {
                isRelapsedToday -> "Yeni seri yarın başlayacak"
                isCheckedInToday -> "Bugün tamamlandı"
                else -> "Bugünü temiz tamamladım"
            }

            GoldPillButton(
                text = primaryLabel,
                onClick = onCheckInToday,
                enabled = !isCheckedInToday && !isRelapsedToday,
                testTag = "check_in_today_button"
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedPillButton(
                text = "Şu an dürtü hissediyorum",
                onClick = onUrgeClick,
                testTag = "feel_urge_button"
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
