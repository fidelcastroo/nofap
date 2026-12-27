package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BadgeCategory
import com.example.domain.ElapsedDuration
import com.example.domain.StreakEngine
import com.example.ui.AppTab
import com.example.ui.theme.CreamText
import com.example.ui.theme.InterFamily
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDivider
import com.example.ui.theme.NavyHalo
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.theme.SlateTickInactive
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FilizCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(22.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
            content = content
        )
    }
}

@Composable
fun GoldPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = WarmGold,
            contentColor = NavyBackground,
            disabledContainerColor = WarmGold.copy(alpha = 0.45f),
            disabledContentColor = NavyBackground.copy(alpha = 0.7f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun OutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, NavyBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = NavyCard.copy(alpha = 0.35f),
            contentColor = CreamText
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Gold-bordered serif rank badge pill shown directly below the radial timer ring.
 */
@Composable
fun RankBadgePill(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .testTag("rank_badge_pill")
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(24.dp),
        color = NavyBackground,
        border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.55f))
    ) {
        Text(
            text = title,
            fontFamily = PlayfairDisplayFamily,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            color = WarmGold.copy(alpha = 0.94f),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
        )
    }
}

/**
 * 4-tab bottom navigation bar with lightweight offline XML vector icons.
 */
@Composable
fun FilizBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NavyBackground)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            thickness = 1.dp,
            color = NavyDivider
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val contentColor = if (isSelected) WarmGold else SlateMuted
                val iconRes = when (tab) {
                    AppTab.TODAY -> R.drawable.ic_tab_today
                    AppTab.PROGRESS -> R.drawable.ic_tab_progress
                    AppTab.NOTES -> R.drawable.ic_tab_notes
                    AppTab.SUPPORT -> R.drawable.ic_tab_support
                }
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .testTag("tab_${tab.name.lowercase()}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Outer radial tick progress ring matching temiz-gun-sayaci__1__db541921.png.
 * Unit vectors are memoized per totalTicks. The 1-second timer runs inside the isolated
 * [LiveStreakTimer] leaf composable so only the timer digits recompose every second.
 */
@Composable
fun LiveStreakTimerRing(
    streakStartAt: Long,
    elapsedDays: Int,
    goalDays: Int,
    isTimerActive: Boolean,
    onElapsedDaysChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalTicks = StreakEngine.ringTickCount(goalDays)
    val filledTicks = StreakEngine.filledTickCount(elapsedDays, goalDays)
    val unitVectors = remember(totalTicks) {
        Array(totalTicks) { i ->
            val angleRad = (-90.0 + (360.0 / totalTicks) * i) * (PI / 180.0)
            cos(angleRad).toFloat() to sin(angleRad).toFloat()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val ringSize: Dp = minOf(maxWidth, 340.dp)

        Box(
            modifier = Modifier.size(ringSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasSize = this.size.minDimension
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val outerRadius = canvasSize / 2f - 2.dp.toPx()
                val innerRadius = outerRadius - 17.dp.toPx()
                val strokeWidth = 2.6.dp.toPx()

                for (i in 0 until totalTicks) {
                    val (cosA, sinA) = unitVectors[i]
                    val start = Offset(
                        x = center.x + innerRadius * cosA,
                        y = center.y + innerRadius * sinA
                    )
                    val end = Offset(
                        x = center.x + outerRadius * cosA,
                        y = center.y + outerRadius * sinA
                    )

                    drawLine(
                        color = if (i < filledTicks) WarmGold else SlateTickInactive,
                        start = start,
                        end = end,
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 26.dp)
            ) {
                Text(
                    text = "Temiz geçen süre",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp
                    ),
                    color = WarmGold
                )

                Spacer(modifier = Modifier.height(14.dp))

                LiveStreakTimer(
                    streakStartAt = streakStartAt,
                    isActive = isTimerActive,
                    onElapsedDaysChanged = onElapsedDaysChanged
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(1.dp)
                        .background(SlateTickInactive)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "$goalDays günlük hedef",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = SlateMuted
                )
            }
        }
    }
}

/**
 * Isolated leaf composable that ticks once per second only while [isActive] is true.
 * Always computes elapsed time directly from [streakStartAt] epoch millis — zero drift.
 * Uses tabular numerals ("tnum") so digits never jitter horizontally.
 */
@Composable
fun LiveStreakTimer(
    streakStartAt: Long,
    isActive: Boolean,
    onElapsedDaysChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsed by remember(streakStartAt) {
        mutableStateOf(StreakEngine.elapsedFromStart(streakStartAt))
    }
    val latestOnDayChanged by rememberUpdatedState(onElapsedDaysChanged)
    var lastReportedDays by remember(streakStartAt) { mutableIntStateOf(elapsed.days) }

    LaunchedEffect(streakStartAt, isActive) {
        val immediate = StreakEngine.elapsedFromStart(streakStartAt)
        elapsed = immediate
        if (immediate.days != lastReportedDays) {
            lastReportedDays = immediate.days
            latestOnDayChanged(immediate.days)
        }
        if (!isActive) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val millisIntoSecond = (now - streakStartAt).coerceAtLeast(0L) % 1000L
            val nextDelay = (1000L - millisIntoSecond).coerceIn(250L, 1000L)
            delay(nextDelay)
            val updated = StreakEngine.elapsedFromStart(streakStartAt)
            elapsed = updated
            if (updated.days != lastReportedDays) {
                lastReportedDays = updated.days
                latestOnDayChanged(updated.days)
            }
        }
    }

    val digitSize = when {
        elapsed.days >= 1000 -> 30.sp
        elapsed.days >= 100 -> 34.sp
        else -> 40.sp
    }

    val digitStyle = remember(digitSize) {
        TextStyle(
            fontFamily = PlayfairDisplayFamily,
            fontSize = digitSize,
            lineHeight = digitSize * 1.1f,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum"
        )
    }
    val colonStyle = remember(digitSize) {
        TextStyle(
            fontFamily = InterFamily,
            fontSize = (digitSize.value * 0.62f).sp,
            fontWeight = FontWeight.Light,
            color = SlateSubtle.copy(alpha = 0.72f)
        )
    }
    val labelStyle = remember {
        TextStyle(
            fontFamily = InterFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
            color = SlateMuted
        )
    }

    Row(
        modifier = modifier.testTag("live_streak_timer"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Center
    ) {
        TimerSegment(
            value = elapsed.days.toString(),
            label = "gün",
            color = CreamText,
            digitStyle = digitStyle,
            labelStyle = labelStyle
        )
        Text(
            text = ":",
            style = colonStyle,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
        )
        TimerSegment(
            value = String.format(Locale.ROOT, "%02d", elapsed.hours),
            label = "saat",
            color = CreamText,
            digitStyle = digitStyle,
            labelStyle = labelStyle
        )
        Text(
            text = ":",
            style = colonStyle,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
        )
        TimerSegment(
            value = String.format(Locale.ROOT, "%02d", elapsed.minutes),
            label = "dakika",
            color = CreamText,
            digitStyle = digitStyle,
            labelStyle = labelStyle
        )
        Text(
            text = ":",
            style = colonStyle,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
        )
        TimerSegment(
            value = String.format(Locale.ROOT, "%02d", elapsed.seconds),
            label = "saniye",
            color = WarmGold,
            digitStyle = digitStyle,
            labelStyle = labelStyle
        )
    }
}

@Composable
private fun TimerSegment(
    value: String,
    label: String,
    color: Color,
    digitStyle: TextStyle,
    labelStyle: TextStyle
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = digitStyle,
            color = color,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = labelStyle,
            maxLines = 1
        )
    }
}

private enum class BreathPhase(val label: String, val durationSeconds: Int, val targetScale: Float) {
    INHALE("Nefes al", 4, 1.07f),
    HOLD("Tut", 4, 1.07f),
    EXHALE("Nefes ver", 4, 0.88f)
}

/**
 * Isolated leaf composable for the 4-4-4 calming breathing ring.
 */
@Composable
fun BreathingCircle(
    isActive: Boolean,
    autoStartToken: Long,
    onCycleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var running by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf(BreathPhase.INHALE) }
    var secondsLeft by remember { mutableIntStateOf(BreathPhase.INHALE.durationSeconds) }
    val latestOnCycleCompleted by rememberUpdatedState(onCycleCompleted)

    LaunchedEffect(autoStartToken) {
        if (autoStartToken > 0L) {
            running = true
            phase = BreathPhase.INHALE
            secondsLeft = BreathPhase.INHALE.durationSeconds
        }
    }

    LaunchedEffect(isActive, running) {
        if (!isActive || !running) return@LaunchedEffect
        val cycle = listOf(BreathPhase.INHALE, BreathPhase.HOLD, BreathPhase.EXHALE)
        var idx = cycle.indexOf(phase).coerceAtLeast(0)
        while (true) {
            val currentPhase = cycle[idx]
            phase = currentPhase
            for (s in currentPhase.durationSeconds downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            if (currentPhase == BreathPhase.EXHALE) {
                latestOnCycleCompleted()
            }
            idx = (idx + 1) % cycle.size
        }
    }

    val targetScale = if (isActive && running) phase.targetScale else 1f
    val animDuration = when (phase) {
        BreathPhase.INHALE -> 3800
        BreathPhase.EXHALE -> 3800
        BreathPhase.HOLD -> 400
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
        label = "breathScale"
    )

    Box(
        modifier = modifier
            .size(220.dp)
            .clip(CircleShape)
            .testTag("breathing_circle")
            .clickable {
                running = !running
                if (running) {
                    phase = BreathPhase.INHALE
                    secondsLeft = BreathPhase.INHALE.durationSeconds
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        ) {
            val maxR = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = NavyHalo.copy(alpha = 0.72f),
                radius = maxR * 0.90f,
                center = center
            )
            drawCircle(
                color = WarmGold,
                radius = maxR * 0.74f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (running) phase.label else "Başlat",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 31.sp,
                lineHeight = 36.sp,
                color = CreamText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (running) "$secondsLeft saniye" else "Dokun ve nefes al",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Minimalist navy/gold/cream vector emblem for badges matching the app's sprout/wave motif.
 */
@Composable
fun BadgeEmblem(
    category: BadgeCategory,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isUnlocked) WarmGold else SlateTickInactive
    val leafRight = if (isUnlocked) CreamText else SlateMuted.copy(alpha = 0.35f)
    val bg = if (isUnlocked) NavyHalo else NavyBackground

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 1.dp.toPx()

            drawCircle(
                color = accent,
                radius = r,
                center = c,
                style = Stroke(width = 1.5.dp.toPx())
            )

            if (category == BadgeCategory.STREAK) {
                drawLine(
                    color = accent,
                    start = Offset(c.x, c.y + r * 0.42f),
                    end = Offset(c.x, c.y - r * 0.05f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val leftLeaf = Path().apply {
                    moveTo(c.x, c.y + r * 0.04f)
                    quadraticTo(c.x - r * 0.48f, c.y - r * 0.06f, c.x - r * 0.34f, c.y - r * 0.38f)
                    quadraticTo(c.x - r * 0.02f, c.y - r * 0.25f, c.x, c.y + r * 0.04f)
                    close()
                }
                val rightLeaf = Path().apply {
                    moveTo(c.x, c.y - r * 0.02f)
                    quadraticTo(c.x + r * 0.06f, c.y - r * 0.45f, c.x + r * 0.44f, c.y - r * 0.42f)
                    quadraticTo(c.x + r * 0.42f, c.y - r * 0.04f, c.x, c.y - r * 0.02f)
                    close()
                }
                drawPath(leftLeaf, color = accent)
                drawPath(rightLeaf, color = leafRight)
            } else {
                val wave = Path().apply {
                    moveTo(c.x - r * 0.46f, c.y + r * 0.08f)
                    quadraticTo(c.x - r * 0.22f, c.y - r * 0.32f, c.x, c.y + r * 0.04f)
                    quadraticTo(c.x + r * 0.22f, c.y + r * 0.36f, c.x + r * 0.46f, c.y - r * 0.04f)
                }
                drawPath(
                    wave,
                    color = if (isUnlocked) WarmGold else SlateTickInactive,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
