package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.BadgeDefinition
import com.example.domain.BadgesAndPhases
import com.example.domain.PeakUrgeWindow
import com.example.domain.UserProgress
import com.example.ui.theme.CreamText
import com.example.ui.theme.MutedError
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyDivider
import com.example.ui.theme.NavyHalo
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSubtle
import com.example.ui.theme.WarmGold
import java.util.Locale

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CreamText,
    unfocusedTextColor = CreamText,
    focusedBorderColor = WarmGold,
    unfocusedBorderColor = NavyBorder,
    cursorColor = WarmGold,
    focusedLabelColor = WarmGold,
    unfocusedLabelColor = SlateMuted,
    focusedPlaceholderColor = SlateSubtle,
    unfocusedPlaceholderColor = SlateSubtle
)

@Composable
private fun DarkDialogShell(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = title,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 24.sp,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
fun IntentionEditorDialog(
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    DarkDialogShell(title = "Bugünkü niyetin", onDismiss = onDismiss) {
        OutlinedTextField(
            value = text,
            onValueChange = { if (it.length <= UserProgress.MAX_INTENTION_LENGTH) text = it },
            placeholder = { Text("Bugün kendine küçük bir söz ver...") },
            minLines = 3,
            maxLines = 5,
            colors = darkFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("intention_input")
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = SlateMuted)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onSave(text); onDismiss() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = NavyBackground),
                modifier = Modifier.testTag("save_intention_button")
            ) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun GoalDaysDialog(
    currentGoal: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
    val presets = listOf(30, 60, 90, 180, 365)

    DarkDialogShell(title = "Günlük hedef", onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val selected = input == preset.toString()
                OutlinedButton(
                    onClick = { input = preset.toString() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (selected) WarmGold else NavyBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (selected) WarmGold else SlateMuted
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("$preset", fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) input = it },
            label = { Text("Özel hedef (gün)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = darkFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val value = input.toIntOrNull()?.coerceIn(1, 3650) ?: currentGoal
                    onSave(value)
                    onDismiss()
                },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = NavyBackground)
            ) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun TrustedContactDialog(
    initialName: String,
    initialPhone: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }

    DarkDialogShell(title = "Güvendiğin kişi", onDismiss = onDismiss) {
        Text(
            text = "Zorlandığında tek dokunuşla arayabilir veya kısa bir mesaj gönderebilirsin.",
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= UserProgress.MAX_CONTACT_NAME_LENGTH) name = it },
            label = { Text("Ad") },
            singleLine = true,
            colors = darkFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { if (it.length <= UserProgress.MAX_CONTACT_PHONE_LENGTH) phone = it },
            label = { Text("Telefon numarası") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = darkFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onSave(name, phone); onDismiss() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = NavyBackground)
            ) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun RelapseConfirmDialog(
    currentStreak: Int,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }

    DarkDialogShell(title = "Seriyi sıfırla", onDismiss = onDismiss) {
        Text(
            text = "Mevcut $currentStreak günlük serin sıfırlanacak. Geçmiş takvim kayıtların, en uzun serin ve kazandığın rozetler korunur. Yeni seri yarın başlayacak.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= UserProgress.MAX_RELAPSE_NOTE_LENGTH) note = it },
            label = { Text("Kısa not (isteğe bağlı)") },
            placeholder = { Text("Tetikleyici neydi?") },
            maxLines = 3,
            colors = darkFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(note); onDismiss() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MutedError, contentColor = NavyBackground)
            ) {
                Text("Sıfırla", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun DeleteAccountConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DarkDialogShell(title = "Hesabı kalıcı olarak sil", onDismiss = onDismiss) {
        Text(
            text = "Bu işlem Google yeniden doğrulaması gerektirir; buluttaki tüm ilerleme kayıtların, rozetlerin ve hesabın kalıcı olarak silinir. Bu işlem geri alınamaz.",
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(); onDismiss() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MutedError, contentColor = NavyBackground)
            ) {
                Text("Evet, sil", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeReminderDialog(
    currentReminder: String?,
    peakWindow: PeakUrgeWindow?,
    onSave: (String) -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    val defaultHour = currentReminder?.split(":")?.getOrNull(0)?.toIntOrNull()
        ?: peakWindow?.recommendedReminderHour
        ?: 22
    val defaultMinute = currentReminder?.split(":")?.getOrNull(1)?.toIntOrNull()
        ?: peakWindow?.recommendedReminderMinute
        ?: 30

    val pickerState = rememberTimePickerState(
        initialHour = defaultHour.coerceIn(0, 23),
        initialMinute = defaultMinute.coerceIn(0, 59),
        is24Hour = true
    )

    DarkDialogShell(title = "Uyku hatırlatıcısı", onDismiss = onDismiss) {
        Text(
            text = "Her gün belirlediğin saatte telefonu bırakman için nazik bir hatırlatma gönderilir.",
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            TimePicker(
                state = pickerState,
                colors = TimePickerDefaults.colors(
                    clockDialColor = NavyHalo,
                    clockDialSelectedContentColor = NavyBackground,
                    clockDialUnselectedContentColor = CreamText,
                    selectorColor = WarmGold,
                    containerColor = NavyCard,
                    periodSelectorSelectedContainerColor = WarmGold,
                    timeSelectorSelectedContainerColor = NavyHalo,
                    timeSelectorUnselectedContainerColor = NavyBackground,
                    timeSelectorSelectedContentColor = WarmGold,
                    timeSelectorUnselectedContentColor = CreamText
                )
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentReminder != null) {
                TextButton(onClick = { onDisable(); onDismiss() }) {
                    Text("Kapat", color = MutedError)
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Row {
                TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = {
                        val hhMm = String.format(
                            Locale.ROOT,
                            "%02d:%02d",
                            pickerState.hour,
                            pickerState.minute
                        )
                        onSave(hhMm)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = NavyBackground)
                ) {
                    Text("Kaydet", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BadgeCelebrationDialog(
    badges: List<BadgeDefinition>,
    onDismiss: () -> Unit
) {
    DarkDialogShell(title = "Yeni rozet açıldı", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            badges.forEach { badge ->
                BadgeEmblem(category = badge.category, isUnlocked = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = badge.title,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 24.sp,
                    color = WarmGold
                )
                Text(
                    text = badge.requirementLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            GoldPillButton(text = "Devam et", onClick = onDismiss)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesAndPhasesModal(
    progress: UserProgress,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val phase = BadgesAndPhases.currentPhase(progress.currentStreak)
    val statuses = remember(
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavyBackground,
        contentColor = CreamText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Rozetler ve evreler",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 28.sp,
                color = CreamText
            )
            Spacer(modifier = Modifier.height(14.dp))

            NoFapCard {
                Text(text = phase.rangeLabel, style = MaterialTheme.typography.labelMedium, color = WarmGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = phase.title,
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 22.sp,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = phase.summary, style = MaterialTheme.typography.bodyMedium, color = CreamText)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Yaygın tetikleyiciler: ${phase.commonTriggers}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Rutin önerisi: ${phase.routineAdvice}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Tüm rozetler (${statuses.count { it.isUnlocked }} / ${statuses.size})",
                style = MaterialTheme.typography.titleMedium,
                color = WarmGold
            )
            Spacer(modifier = Modifier.height(12.dp))

            statuses.forEachIndexed { idx, status ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeEmblem(
                        category = status.definition.category,
                        isUnlocked = status.isUnlocked
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = status.definition.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (status.isUnlocked) CreamText else SlateMuted
                        )
                        Text(
                            text = status.definition.requirementLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = SlateSubtle
                        )
                    }
                    Text(
                        text = if (status.isUnlocked) {
                            status.unlockedDateIso ?: "Açıldı"
                        } else {
                            "${status.remaining} kaldı"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status.isUnlocked) WarmGold else SlateMuted
                    )
                }
                if (idx < statuses.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = NavyDivider)
                }
            }
        }
    }
}
