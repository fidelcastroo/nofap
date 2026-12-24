package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.BadgeDefinition
import com.example.domain.BadgesAndPhases
import com.example.domain.NoteItem
import com.example.domain.PeakUrgeWindow
import com.example.domain.StreakEngine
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
import java.time.LocalDate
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
                    val value = input.toIntOrNull()?.coerceIn(1, UserProgress.MAX_MANUAL_DAYS) ?: currentGoal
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

/**
 * Confirmation dialog for the top-right "Sıfırla" button on Bugün and settings row.
 * Preserves past calendar history, longestStreak, and unlocked badges.
 */
@Composable
fun ResetConfirmDialog(
    currentStreak: Int,
    includeOptionalNote: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }

    DarkDialogShell(title = "Seriyi sıfırla", onDismiss = onDismiss) {
        Text(
            text = if (currentStreak > 0) {
                "Mevcut $currentStreak günlük serin sıfırlanacak. Geçmiş takvim kayıtların, en uzun serin ve kazandığın rozetler korunur."
            } else {
                "Bugün için sıfırlama kaydı eklenecek. Geçmiş takvim kayıtların, en uzun serin ve kazandığın rozetler korunur."
            },
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = SlateMuted
        )
        if (includeOptionalNote) {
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
        }
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = SlateMuted) }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onConfirm(note); onDismiss() },
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MutedError, contentColor = NavyBackground),
                modifier = Modifier.testTag("confirm_reset_button")
            ) {
                Text("Sıfırla", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * "Kaçıncı gündesin?" bottom sheet matching gun-belirle__1__b9f9137f.png.
 * Clamps manual day count strictly to 0..3650 and shows live Turkish start date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetStartDayBottomSheet(
    initialDays: Int,
    today: LocalDate,
    onConfirmDays: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var textValue by remember(initialDays) {
        mutableStateOf(initialDays.coerceIn(0, UserProgress.MAX_MANUAL_DAYS).toString())
    }
    val parsedDays = textValue.toIntOrNull()?.coerceIn(0, UserProgress.MAX_MANUAL_DAYS) ?: 0
    val startDateLabel = remember(parsedDays, today) {
        StreakEngine.formatTurkishFullDate(today.minusDays(parsedDays.toLong()))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavyCard,
        contentColor = CreamText,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Kaçıncı gündesin?",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                color = CreamText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = NavyBackground,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    IconButton(
                        onClick = {
                            val next = (parsedDays - 1).coerceAtLeast(0)
                            textValue = next.toString()
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("day_stepper_minus")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_minus),
                            contentDescription = "Günü azalt",
                            tint = CreamText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(150.dp)
                ) {
                    BasicTextField(
                        value = textValue,
                        onValueChange = { raw ->
                            val digitsOnly = raw.filter(Char::isDigit).take(4)
                            textValue = if (digitsOnly.isEmpty()) {
                                ""
                            } else {
                                digitsOnly.toIntOrNull()
                                    ?.coerceAtMost(UserProgress.MAX_MANUAL_DAYS)
                                    ?.toString()
                                    ?: textValue
                            }
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(WarmGold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            fontFamily = PlayfairDisplayFamily,
                            fontSize = 62.sp,
                            color = CreamText,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_day_input")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(WarmGold)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = NavyBackground,
                    border = BorderStroke(1.dp, NavyBorder)
                ) {
                    IconButton(
                        onClick = {
                            val next = (parsedDays + 1).coerceAtMost(UserProgress.MAX_MANUAL_DAYS)
                            textValue = next.toString()
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("day_stepper_plus")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_plus),
                            contentDescription = "Günü artır",
                            tint = CreamText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Başlangıç tarihi: $startDateLabel",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                color = SlateMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            GoldPillButton(
                text = "Buradan başlat",
                onClick = {
                    onConfirmDays(parsedDays)
                    onDismiss()
                },
                testTag = "confirm_start_day_button"
            )

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "Vazgeç",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = SlateMuted
                )
            }
        }
    }
}

/**
 * Create / Edit / Delete bottom sheet for Notlarım screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorBottomSheet(
    editingNote: NoteItem?,
    onSave: (noteId: String, title: String, content: String) -> Unit,
    onRequestDelete: (NoteItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingNote?.id) { mutableStateOf(editingNote?.title.orEmpty()) }
    var content by remember(editingNote?.id) { mutableStateOf(editingNote?.content.orEmpty()) }
    val canSave = title.trim().isNotEmpty() || content.trim().isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavyCard,
        contentColor = CreamText,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingNote == null) "Yeni not" else "Notu düzenle",
                    fontFamily = PlayfairDisplayFamily,
                    fontSize = 26.sp,
                    color = CreamText
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editingNote != null) {
                        IconButton(
                            onClick = { onRequestDelete(editingNote) },
                            modifier = Modifier.testTag("delete_note_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = "Notu sil",
                                tint = MutedError,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Kapat",
                            tint = SlateMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= NoteItem.MAX_TITLE_LENGTH) title = it },
                label = { Text("Başlık (isteğe bağlı)") },
                singleLine = true,
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= NoteItem.MAX_CONTENT_LENGTH) content = it },
                label = { Text("Notun") },
                placeholder = { Text("Bugün nasıl geçti, ne iyi geldi?") },
                minLines = 4,
                maxLines = 8,
                colors = darkFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )

            Spacer(modifier = Modifier.height(20.dp))

            GoldPillButton(
                text = "Kaydet",
                enabled = canSave,
                onClick = {
                    if (canSave) {
                        onSave(editingNote?.id.orEmpty(), title, content)
                        onDismiss()
                    }
                },
                testTag = "save_note_button"
            )
        }
    }
}

@Composable
fun NoteDeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DarkDialogShell(title = "Notu sil", onDismiss = onDismiss) {
        Text(
            text = "Bu not kalıcı olarak silinecek. Emin misin?",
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
                colors = ButtonDefaults.buttonColors(containerColor = MutedError, contentColor = NavyBackground),
                modifier = Modifier.testTag("confirm_delete_note_button")
            ) {
                Text("Sil", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun DeleteAccountConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DarkDialogShell(title = "Hesabımı sil", onDismiss = onDismiss) {
        Text(
            text = "Bu işlem Google yeniden doğrulaması gerektirir; buluttaki tüm ilerleme kayıtların, notların, rozetlerin ve hesabın kalıcı olarak silinir. Bu işlem geri alınamaz.",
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
                colors = ButtonDefaults.buttonColors(containerColor = MutedError, contentColor = NavyBackground),
                modifier = Modifier.testTag("confirm_delete_account_button")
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

            FilizCard {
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
