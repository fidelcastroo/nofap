package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BadgesAndPhases
import com.example.domain.PeakHourAnalyzer
import com.example.domain.PeakUrgeWindow
import com.example.domain.StreakEngine
import com.example.domain.UserProgress
import com.example.ui.components.BadgeEmblem
import com.example.ui.components.NoFapCard
import com.example.ui.theme.CreamText
import com.example.ui.theme.MutedError
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyDivider
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.theme.WarmGold
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private val TurkishLocale = Locale.forLanguageTag("tr-TR")

@Composable
fun ProgressScreen(
    progress: UserProgress,
    today: LocalDate,
    userEmail: String?,
    peakWindow: PeakUrgeWindow?,
    onOpenReminderDialog: () -> Unit,
    onDisableReminder: () -> Unit,
    onOpenGoalDialog: () -> Unit,
    onOpenContactDialog: () -> Unit,
    onOpenRelapseDialog: () -> Unit,
    onOpenBadgesModal: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenDeleteAccountDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    val currentPhase = BadgesAndPhases.currentPhase(progress.currentStreak)
    val badgeStatuses = remember(
        progress.currentStreak,
        progress.longestStreak,
        progress.urgesOvercomeCount,
        progress.unlockedBadges
    ) {
        BadgesAndPhases.buildBadgeStatuses(
            currentStreak = progress.currentStreak,
            longestStreak = progress.longestStreak,
            urgesOvercomeCount = progress.urgesOvercomeCount,
            unlockedBadges = progress.unlockedBadges
        )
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
                .widthIn(max = 520.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "İlerlemen",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                color = CreamText
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Calendar card: Monday start, NO weekday header row, subtle minimal month arrows
            NoFapCard(modifier = Modifier.testTag("calendar_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val monthName = displayedMonth.month
                        .getDisplayName(TextStyle.FULL, TurkishLocale)
                        .replaceFirstChar { it.titlecase(TurkishLocale) }

                    Text(
                        text = "$monthName ${displayedMonth.year}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = CreamText
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                            modifier = Modifier.testTag("prev_month_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Önceki ay",
                                tint = SlateSubtle.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                            modifier = Modifier.testTag("next_month_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Sonraki ay",
                                tint = SlateSubtle.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                MondayStartCalendarGrid(
                    yearMonth = displayedMonth,
                    today = today,
                    progress = progress,
                    zoneId = zone
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Side-by-side stat cards with serif values (including "gün")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NoFapCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("longest_streak_card")
                ) {
                    Text(
                        text = "En uzun seri",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${progress.longestStreak} gün",
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        color = CreamText
                    )
                }

                NoFapCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("urges_overcome_card")
                ) {
                    Text(
                        text = "Atlatılan dürtü",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${progress.urgesOvercomeCount}",
                        fontFamily = PlayfairDisplayFamily,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        color = CreamText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic peak urge hour insight card
            NoFapCard(
                modifier = Modifier.testTag("peak_hour_card"),
                onClick = onOpenReminderDialog
            ) {
                Text(
                    text = "Zorlandığın saatler",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = WarmGold
                )
                Spacer(modifier = Modifier.height(10.dp))
                val insightBody = if (peakWindow != null) {
                    val reminderHint = if (progress.bedtimeReminderTime != null) {
                        "Uyku hatırlatıcın ${PeakHourAnalyzer.formatStorageTimeToTurkish(progress.bedtimeReminderTime)} için aktif."
                    } else {
                        "${peakWindow.reminderFormattedTurkish} için bir uyku hatırlatıcısı kur."
                    }
                    "Dürtülerin çoğu ${peakWindow.startFormatted} ile ${peakWindow.endFormatted} arasında geliyor. $reminderHint"
                } else {
                    "Dürtülerin kaydedildikçe en çok zorlandığın saatler burada görünecek."
                }
                Text(
                    text = insightBody,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    color = CreamText
                )
            }

            // Below-the-fold: Phases & Badges
            Spacer(modifier = Modifier.height(34.dp))

            Text(
                text = "Evre ve rozetler",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 26.sp,
                color = CreamText
            )

            Spacer(modifier = Modifier.height(14.dp))

            NoFapCard(onClick = onOpenBadgesModal) {
                Text(
                    text = currentPhase.rangeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmGold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentPhase.title,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 22.sp,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentPhase.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    color = SlateMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Rutin önerisi: ${currentPhase.routineAdvice}",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = CreamText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val unlockedCount = badgeStatuses.count { it.isUnlocked }
            Text(
                text = "Rozetlerin ($unlockedCount / ${badgeStatuses.size})",
                style = MaterialTheme.typography.titleMedium,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(12.dp))

            badgeStatuses.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { badge ->
                        NoFapCard(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 10.dp),
                            onClick = onOpenBadgesModal
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BadgeEmblem(
                                    category = badge.definition.category,
                                    isUnlocked = badge.isUnlocked
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = badge.definition.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (badge.isUnlocked) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (badge.isUnlocked) CreamText else SlateMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (badge.isUnlocked) {
                                        "Açıldı"
                                    } else {
                                        "${badge.remaining} kaldı"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (badge.isUnlocked) WarmGold else SlateSubtle,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Below-the-fold: Account & Settings
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Hesap ve ayarlar",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 26.sp,
                color = CreamText
            )

            Spacer(modifier = Modifier.height(14.dp))

            NoFapCard(modifier = Modifier.testTag("settings_card")) {
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = "Google hesabı",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CreamText
                    )
                    SettingsDivider()
                }

                SettingsRow(
                    title = "Günlük hedef",
                    subtitle = "${progress.goalDays} gün",
                    onClick = onOpenGoalDialog,
                    testTag = "setting_goal_row"
                )
                SettingsDivider()

                SettingsRow(
                    title = "Güvendiğin kişi",
                    subtitle = when {
                        progress.trustedContactPhone.isNotBlank() && progress.trustedContactName.isNotBlank() ->
                            "${progress.trustedContactName} · ${progress.trustedContactPhone}"
                        progress.trustedContactPhone.isNotBlank() -> progress.trustedContactPhone
                        else -> "Eklenmedi"
                    },
                    onClick = onOpenContactDialog,
                    testTag = "setting_contact_row"
                )
                SettingsDivider()

                SettingsRow(
                    title = "Uyku hatırlatıcısı",
                    subtitle = progress.bedtimeReminderTime?.let {
                        PeakHourAnalyzer.formatStorageTimeToTurkish(it)
                    } ?: "Kapalı",
                    onClick = onOpenReminderDialog,
                    testTag = "setting_reminder_row"
                )

                if (progress.bedtimeReminderTime != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hatırlatıcıyı kapat",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDisableReminder)
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("disable_reminder_button")
                    )
                }

                SettingsDivider()

                SettingsRow(
                    title = "Seriyi sıfırla (nüks kaydı)",
                    subtitle = "Takvim geçmişin ve rozetlerin korunur",
                    titleColor = CreamText,
                    onClick = onOpenRelapseDialog,
                    testTag = "setting_relapse_row"
                )
                SettingsDivider()

                SettingsRow(
                    title = "Çıkış yap",
                    subtitle = "Oturumu bu cihazda sonlandır",
                    onClick = onSignOutClick,
                    testTag = "setting_sign_out_row"
                )
                SettingsDivider()

                SettingsRow(
                    title = "Hesabı ve bulut verilerini sil",
                    subtitle = "Tüm kayıtları kalıcı olarak kaldırır",
                    titleColor = MutedError,
                    onClick = onOpenDeleteAccountDialog,
                    testTag = "setting_delete_account_row"
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun MondayStartCalendarGrid(
    yearMonth: YearMonth,
    today: LocalDate,
    progress: UserProgress,
    zoneId: ZoneId
) {
    val firstDay = yearMonth.atDay(1)
    // Monday = 0, ..., Sunday = 6
    val leadingEmptyCells = when (firstDay.dayOfWeek) {
        DayOfWeek.MONDAY -> 0
        DayOfWeek.TUESDAY -> 1
        DayOfWeek.WEDNESDAY -> 2
        DayOfWeek.THURSDAY -> 3
        DayOfWeek.FRIDAY -> 4
        DayOfWeek.SATURDAY -> 5
        DayOfWeek.SUNDAY -> 6
    }

    val totalDays = yearMonth.lengthOfMonth()
    val cells = buildList<Int?> {
        repeat(leadingEmptyCells) { add(null) }
        for (d in 1..totalDays) add(d)
        while (size % 7 != 0) add(null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                week.forEach { dayNumber ->
                    if (dayNumber == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    } else {
                        val date = yearMonth.atDay(dayNumber)
                        val isToday = date == today
                        val isRelapsed = StreakEngine.isRelapsedOnDate(
                            date, progress.relapseDates, progress.streakResetAt, zoneId
                        )
                        // Relapse overrides clean state so a same-day reset shows dark-navy + gold outline
                        val isClean = StreakEngine.isEffectivelyCleanOnDate(
                            date = date,
                            cleanDates = progress.cleanDates,
                            relapseDates = progress.relapseDates,
                            streakResetAt = progress.streakResetAt,
                            today = today,
                            zoneId = zoneId
                        )

                        val shape = RoundedCornerShape(10.dp)
                        val boxModifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(shape)
                            .then(
                                when {
                                    isToday && isClean -> Modifier
                                        .background(WarmGold)
                                        .border(2.dp, CreamText.copy(alpha = 0.45f), shape)
                                    isToday -> Modifier
                                        .background(NavyBackground)
                                        .border(2.dp, WarmGold, shape)
                                    isClean -> Modifier.background(WarmGold)
                                    else -> Modifier
                                }
                            )

                        Box(
                            modifier = boxModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$dayNumber",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = when {
                                        isClean -> FontWeight.SemiBold
                                        isToday -> FontWeight.SemiBold
                                        else -> FontWeight.Normal
                                    }
                                ),
                                color = when {
                                    isClean -> NavyBackground
                                    isToday -> CreamText
                                    isRelapsed -> SlateMuted
                                    else -> SlateSubtle.copy(alpha = 0.72f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: androidx.compose.ui.graphics.Color = CreamText,
    testTag: String = ""
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
            color = titleColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = SlateMuted
        )
    }
}

@Composable
private fun SettingsDivider() {
    Spacer(modifier = Modifier.height(4.dp))
    HorizontalDivider(thickness = 1.dp, color = NavyDivider)
    Spacer(modifier = Modifier.height(4.dp))
}
