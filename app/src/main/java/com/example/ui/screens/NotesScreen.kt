package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DailyTips
import com.example.domain.NoteItem
import com.example.domain.StreakEngine
import com.example.ui.NotesUiState
import com.example.ui.components.FilizCard
import com.example.ui.components.GoldPillButton
import com.example.ui.theme.CreamText
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyCard
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold

enum class NotesSubTab(val label: String) {
    NOTES("Notlarım"),
    FAVORITES("Favoriler")
}

/**
 * Journal & saved daily tips screen.
 * - "Notlarım": per-user Firestore notes with offline cache and anchored "+ Yeni not" button.
 * - "Favoriler": offline-capable bookmarked tips sorted ascending by day ID; "+ Yeni not" hidden.
 */
@Composable
fun NotesScreen(
    notesState: NotesUiState,
    favoriteTipIds: List<Int>,
    selectedSubTab: NotesSubTab,
    onSelectSubTab: (NotesSubTab) -> Unit,
    onToggleFavoriteTip: (Int) -> Unit,
    onAddNoteClick: () -> Unit,
    onNoteClick: (NoteItem) -> Unit,
    notesListState: LazyListState = rememberLazyListState(),
    favoritesListState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val sortedFavoriteIds = remember(favoriteTipIds) {
        favoriteTipIds.filter { it in 0..DailyTips.TIPS.size }.distinct().sorted()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
            .imePadding(),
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
                text = selectedSubTab.label,
                fontFamily = PlayfairDisplayFamily,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                color = CreamText
            )

            Spacer(modifier = Modifier.height(14.dp))

            NotesSegmentedSwitch(
                selected = selectedSubTab,
                onSelect = onSelectSubTab
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedSubTab) {
                NotesSubTab.NOTES -> {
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
                                    state = notesListState,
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

                NotesSubTab.FAVORITES -> {
                    if (sortedFavoriteIds.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_tab_support),
                                    contentDescription = null,
                                    tint = WarmGold.copy(alpha = 0.7f),
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Henüz favori bilgin yok",
                                    fontFamily = PlayfairDisplayFamily,
                                    fontSize = 24.sp,
                                    color = CreamText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Bugün ekranındaki \"Günün bilgisi\" kartında kalp simgesine dokunarak beğendiğin bilgileri burada saklayabilirsin.",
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
                            state = favoritesListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("favorites_list"),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 28.dp)
                        ) {
                            items(
                                items = sortedFavoriteIds,
                                key = { "tip_$it" }
                            ) { tipId ->
                                FavoriteTipCard(
                                    tipId = tipId,
                                    onRemoveFavorite = { onToggleFavoriteTip(tipId) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Anchored primary CTA strictly visible only on "Notlarım"
        if (selectedSubTab == NotesSubTab.NOTES) {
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
}

@Composable
private fun NotesSegmentedSwitch(
    selected: NotesSubTab,
    onSelect: (NotesSubTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NotesSubTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val tag = if (tab == NotesSubTab.NOTES) {
                    "notes_subtab_notes"
                } else {
                    "notes_subtab_favorites"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isSelected) WarmGold else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) NavyBackground else SlateMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteTipCard(
    tipId: Int,
    onRemoveFavorite: () -> Unit
) {
    val label = remember(tipId) { DailyTips.tipLabelById(tipId) }
    val body = remember(tipId) { DailyTips.tipTextById(tipId) }

    FilizCard(modifier = Modifier.testTag("favorite_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = WarmGold
            )
            IconButton(
                onClick = onRemoveFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("favorite_remove_button")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_heart_filled),
                    contentDescription = "Favorilerden çıkar",
                    tint = WarmGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 24.sp
            ),
            color = CreamText
        )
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
