package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.UserProgress
import com.example.ui.components.BreathingCircle
import com.example.ui.components.GoldPillButton
import com.example.ui.components.NoFapCard
import com.example.ui.theme.CreamText
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold

private const val DEFAULT_SMS_BODY = "Şu an biraz zorlanıyorum, kısa bir konuşmaya vaktin var mı?"

@Composable
fun SupportScreen(
    progress: UserProgress,
    isBreathingActive: Boolean,
    breathingAutoStartToken: Long,
    onOvercomeUrge: () -> Unit,
    onOpenContactDialog: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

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

            Spacer(modifier = Modifier.height(26.dp))

            BreathingCircle(
                isActive = isBreathingActive,
                autoStartToken = breathingAutoStartToken
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Compact, minimal overcome urge button positioned right below the breathing circle
            OutlinedButton(
                onClick = onOvercomeUrge,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = WarmGold
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("overcome_urge_button")
            ) {
                Text(
                    text = "Dürtüyü atlattım",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3 stacked action cards matching destek_07384d88.png
            NoFapCard(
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

            NoFapCard(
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

            Spacer(modifier = Modifier.height(14.dp))

            NoFapCard(
                modifier = Modifier.testTag("message_contact_card"),
                onClick = {
                    val sanitized = sanitizePhoneNumber(progress.trustedContactPhone)
                    if (sanitized.isBlank()) {
                        onOpenContactDialog()
                    } else {
                        launchSmsIntent(context, sanitized, DEFAULT_SMS_BODY, onShowMessage)
                    }
                }
            ) {
                Text(
                    text = "Birine yaz",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Güvendiğin kişiye kısa bir mesaj gönder.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = SlateMuted
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            GoldPillButton(
                text = "Güvendiğim kişiyi ara",
                onClick = {
                    val sanitized = sanitizePhoneNumber(progress.trustedContactPhone)
                    if (sanitized.isBlank()) {
                        onOpenContactDialog()
                    } else {
                        launchDialIntent(context, sanitized, onShowMessage)
                    }
                },
                testTag = "call_trusted_contact_button"
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private fun sanitizePhoneNumber(raw: String): String {
    return raw.trim().filter { it.isDigit() || it == '+' }
}

private fun launchDialIntent(
    context: Context,
    phoneNumber: String,
    onShowMessage: (String) -> Unit
) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onShowMessage("Bu cihazda arama uygulaması bulunamadı.")
    }
}

private fun launchSmsIntent(
    context: Context,
    phoneNumber: String,
    body: String,
    onShowMessage: (String) -> Unit
) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber")).apply {
        putExtra("sms_body", body)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onShowMessage("Bu cihazda mesaj uygulaması bulunamadı.")
    }
}
