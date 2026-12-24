package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.NoteItem
import com.example.domain.StreakEngine
import com.example.ui.NotesUiState
import com.example.ui.components.FilizCard
import com.example.ui.components.GoldPillButton
import com.example.ui.theme.CreamText
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold

/**
 * Daily notes journal screen matching notlar_132462d9.png.
 * Displays zero demo/hardcoded notes; synced per-user in Firestore with offline cache.
 */
@Composable
fun NotesScreen(
    notesState: NotesUiState,
    onAddNoteClick: () -> Unit,
    onNoteClick: (NoteItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Notlarım",
                fontFamily = PlayfairDisplayFamily,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                color = CreamText
            )

            Spacer(modifier = Modifier.height(18.dp))

            when (notesState) {
                is NotesUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = WarmGold)
                    }
                }

                is NotesUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = notesState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SlateMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is NotesUiState.Success -> {
                    if (notesState.notes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = 84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Henüz notun yok",
                                    fontFamily = PlayfairDisplayFamily,
                                    fontSize = 24.sp,
                                    color = CreamText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Düşüncelerini, tetikleyicilerini veya seni iyi hissettiren anları kaydedebilirsin.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp
                                    ),
                                    color = SlateMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("notes_list"),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 104.dp)
                        ) {
                            items(
                                items = notesState.notes,
                                key = { it.id.ifBlank { it.clientCreatedAtMs.toString() } }
                            ) { note ->
                                NoteCard(
                                    note = note,
                                    onClick = { onNoteClick(note) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Anchored primary CTA matching notlar_132462d9.png
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(NavyBackground.copy(alpha = 0.94f))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            GoldPillButton(
                text = "+ Yeni not",
                onClick = onAddNoteClick,
                modifier = Modifier.widthIn(max = 520.dp),
                testTag = "add_note_button"
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: NoteItem,
    onClick: () -> Unit
) {
    val dateLabel = remember(note.dateIso) {
        StreakEngine.formatIsoToTurkishDayMonth(note.dateIso)
    }

    FilizCard(
        modifier = Modifier.testTag("note_card"),
        onClick = onClick
    ) {
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = WarmGold
        )
        if (note.title.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = CreamText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = SlateMuted,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
