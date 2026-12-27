package com.example.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BreathingCircle
import com.example.ui.components.FilizCard
import com.example.ui.theme.CreamText
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted

/**
 * Calm support screen matching destek__2__a565ef72.png strictly:
 * - No call/SMS/trusted contact UI or permissions.
 * - Isolated 4-4-4 breathing ring (increments urgesOvercomeCount after completing a cycle).
 * - Strictly 2 action cards.
 * - Centered subtle underlined "Hesabımı sil" link near the bottom.
 */
@Composable
fun SupportScreen(
    isBreathingActive: Boolean,
    breathingAutoStartToken: Long,
    onBreathingCycleCompleted: () -> Unit,
    onOpenDeleteAccountDialog: () -> Unit,
    onShowMessage: (String) -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Bu dalga geçecek",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                color = CreamText,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Dürtüler yükselir ve iner. Sadece bu anı atlat.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                color = SlateMuted,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(34.dp))

            BreathingCircle(
                isActive = isBreathingActive,
                autoStartToken = breathingAutoStartToken,
                onCycleCompleted = onBreathingCycleCompleted
            )

            Spacer(modifier = Modifier.height(34.dp))

            FilizCard(
                onClick = { onShowMessage("Derin bir nefes al ve bulunduğun odadan çık.") }
            ) {
                Text(
                    text = "Ortamını değiştir",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ayağa kalk, başka bir odaya geç.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = SlateMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilizCard(
                onClick = { onShowMessage("10 dakikalık kısa bir yürüyüş zihnini tazeler.") }
            ) {
                Text(
                    text = "10 dakika yürü",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Telefonu yanına alma.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = SlateMuted
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 36.dp, bottom = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Hesabımı sil",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    textDecoration = TextDecoration.Underline
                ),
                color = SlateMuted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenDeleteAccountDialog)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("support_delete_account_link")
            )
        }
    }
}
