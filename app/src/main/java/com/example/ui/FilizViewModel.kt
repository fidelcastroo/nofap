package com.example.ui

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FilizRepository
import com.example.data.ReauthMismatchException
import com.example.data.hasActiveNetwork
import com.example.data.isLikelyOfflineError
import com.example.data.reauthenticateWithGoogle
import com.example.data.signOutUser
import com.example.domain.BadgeDefinition
import com.example.domain.BadgesAndPhases
import com.example.domain.NoteItem
import com.example.domain.PeakHourAnalyzer
import com.example.domain.PeakUrgeWindow
import com.example.domain.StreakEngine
import com.example.domain.UserProgress
import com.example.reminders.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class AppTab(val label: String) {
    TODAY("Bugün"),
    PROGRESS("İlerleme"),
    NOTES("Notlar"),
    SUPPORT("Destek")
}

sealed interface ProgressUiState {
    data object Loading : ProgressUiState
    data class Success(
        val progress: UserProgress,
        val streakStartAt: Long,
        val elapsedDays: Int
    ) : ProgressUiState
    data class Error(val message: String) : ProgressUiState
}

sealed interface NotesUiState {
    data object Loading : NotesUiState
    data class Success(val notes: List<NoteItem>) : NotesUiState
    data class Error(val message: String) : NotesUiState
}

data class SnackbarPayload(
    val id: Long = System.currentTimeMillis(),
    val message: String
)

data class ShellUiState(
    val selectedTab: AppTab = AppTab.TODAY,
    val today: LocalDate = StreakEngine.today(),
    val currentHour: Int = LocalTime.now(ZoneId.systemDefault()).hour,
    val syncTriggerMs: Long = 0L,
    val breathingAutoStartToken: Long = 0L,
    val snackbar: SnackbarPayload? = null,
    val newlyUnlockedBadges: List<BadgeDefinition> = emptyList(),
    val isBusyAction: Boolean = false
)

class FilizViewModel(
    private val userId: String,
    private val repository: FilizRepository,
    private val appContext: Context
) : ViewModel() {

    private val _shellState = MutableStateFlow(ShellUiState())
    val shellState: StateFlow<ShellUiState> = _shellState.asStateFlow()

    private val _optimisticFavorites = MutableStateFlow<List<Int>?>(null)
    private val _userDocReady = MutableStateFlow(false)

    private var lastBreathingCycleMs: Long = 0L
    private var lastSyncedKey: String? = null
    private val lastFavoriteTapMs = mutableMapOf<Int, Long>()

    val progressState: StateFlow<ProgressUiState> = combine(
        repository.observeProgress(userId),
        _shellState.map { it.today to it.syncTriggerMs }.distinctUntilChanged(),
        _optimisticFavorites,
        _userDocReady
    ) { raw, (today, _), optimisticFavs, docReady ->
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val syncResult = StreakEngine.syncAutoCleanDates(
            progress = raw,
            today = today,
            zoneId = zone,
            nowMs = nowMs
        )
        val synced = syncResult.progress
        val startAt = synced.streakStartAt ?: nowMs
        val elapsedDays = StreakEngine.elapsedFromStart(startAt, nowMs).days

        if (docReady && syncResult.needsPersist) {
            val syncKey = "$startAt|${synced.currentStreak}|${synced.cleanDates.size}|${synced.longestStreak}|${synced.unlockedBadges.size}"
            if (syncKey != lastSyncedKey) {
                lastSyncedKey = syncKey
                persistAutoSync(synced, syncResult.newlyUnlockedBadges)
            }
        }

        val displayed = if (optimisticFavs != null) {
            synced.copy(favoriteTipIds = optimisticFavs)
        } else {
            synced
        }

        ProgressUiState.Success(
            progress = displayed,
            streakStartAt = startAt,
            elapsedDays = elapsedDays
        ) as ProgressUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            val msg = if (isLikelyOfflineError(root)) {
                "Bağlantı kurulamadı. Çevrimdışı önbellek yüklendiğinde tekrar dene."
            } else {
                "Veriler yüklenemedi. Lütfen biraz sonra tekrar dene."
            }
            emit(ProgressUiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProgressUiState.Loading
        )

    val notesState: StateFlow<NotesUiState> = repository.observeNotes(userId)
        .map<List<NoteItem>, NotesUiState> { NotesUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            val msg = if (isLikelyOfflineError(root)) {
                "Notlara şu an ulaşılamıyor. Bağlantı geldiğinde otomatik eşitlenir."
            } else {
                "Notlar yüklenemedi. Lütfen biraz sonra tekrar dene."
            }
            emit(NotesUiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = NotesUiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserDocument(userId)
            _userDocReady.value = true
        }
    }

    private fun persistAutoSync(
        synced: UserProgress,
        newlyUnlockedBadges: List<BadgeDefinition>
    ) {
        viewModelScope.launch {
            val result = repository.saveProgress(synced)
            if (result.isSuccess && newlyUnlockedBadges.isNotEmpty()) {
                _shellState.update { it.copy(newlyUnlockedBadges = newlyUnlockedBadges) }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _shellState.update { it.copy(selectedTab = tab) }
    }

    fun onAppResume() {
        refreshLocalClockIfNeeded(forceSyncCheck = true)
    }

    fun onDayRollover(newElapsedDays: Int) {
        refreshLocalClockIfNeeded(forceSyncCheck = true)
    }

    fun refreshLocalClockIfNeeded(forceSyncCheck: Boolean = false) {
        val zone = ZoneId.systemDefault()
        val nowDate = LocalDate.now(zone)
        val nowHour = LocalTime.now(zone).hour
        val nowMs = System.currentTimeMillis()
        _shellState.update { state ->
            if (forceSyncCheck || state.today != nowDate || state.currentHour != nowHour) {
                state.copy(
                    today = nowDate,
                    currentHour = nowHour,
                    syncTriggerMs = if (forceSyncCheck || state.today != nowDate) nowMs else state.syncTriggerMs
                )
            } else {
                state
            }
        }
    }

    fun currentProgressOrDefault(): UserProgress {
        return (progressState.value as? ProgressUiState.Success)?.progress ?: UserProgress()
    }

    fun toggleFavoriteTip(tipId: Int) {
        val safeId = tipId.coerceIn(0, UserProgress.MAX_TIP_ID)
        val nowMs = System.currentTimeMillis()
        val prevTap = lastFavoriteTapMs[safeId] ?: 0L
        if (nowMs - prevTap < 350L) return
        lastFavoriteTapMs[safeId] = nowMs

        val current = currentProgressOrDefault()
        val updatedList = StreakEngine.toggleFavoriteTip(current, safeId).favoriteTipIds
        val wasAdded = safeId in updatedList
        _optimisticFavorites.value = updatedList

        viewModelScope.launch {
            val result = repository.updateFavoriteTips(updatedList)
            if (result.isSuccess) {
                _optimisticFavorites.value = null
            } else {
                // Fallback to saveProgress if the user doc didn't exist yet
                val fallback = repository.saveProgress(current.copy(favoriteTipIds = updatedList))
                if (fallback.isSuccess) {
                    _optimisticFavorites.value = null
                } else {
                    _optimisticFavorites.value = null
                    showMessage(
                        if (wasAdded) "Favorilere eklenemedi. Lütfen tekrar dene."
                        else "Favorilerden çıkarılamadı. Lütfen tekrar dene."
                    )
                }
            }
        }
    }

    fun resetStreakToday(note: String = "") {
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val nowMs = System.currentTimeMillis()
        val next = StreakEngine.applyReset(
            progress = current,
            note = note,
            today = today,
            nowMs = nowMs
        )
        lastSyncedKey = "${next.streakStartAt}|0|${next.cleanDates.size}|${next.longestStreak}|${next.unlockedBadges.size}"

        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess) {
                showMessage("Seri sıfırlandı. Geçmişin ve rozetlerin korundu.")
            } else {
                lastSyncedKey = null
                showMessage("Sıfırlama kaydedilemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun setManualStartDay(selectedDays: Int) {
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val resultData = StreakEngine.applyManualStartDay(
            progress = current,
            selectedDays = selectedDays,
            today = today,
            zoneId = zone,
            nowMs = nowMs
        )
        val p = resultData.progress
        lastSyncedKey = "${p.streakStartAt}|${p.currentStreak}|${p.cleanDates.size}|${p.longestStreak}|${p.unlockedBadges.size}"

        viewModelScope.launch {
            val result = repository.saveProgress(p)
            if (result.isSuccess) {
                val safeDays = selectedDays.coerceIn(0, UserProgress.MAX_MANUAL_DAYS)
                _shellState.update {
                    it.copy(
                        newlyUnlockedBadges = resultData.newlyUnlockedBadges,
                        snackbar = SnackbarPayload(
                            message = "Sayaç $safeDays. günden başlatıldı."
                        )
                    )
                }
            } else {
                lastSyncedKey = null
                showMessage("Başlangıç günü kaydedilemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun saveIntention(text: String) {
        val trimmed = text.trim().take(UserProgress.MAX_INTENTION_LENGTH)
        val current = currentProgressOrDefault()
        val todayIso = _shellState.value.today.toString()
        val next = current.copy(
            dailyIntention = trimmed,
            intentionDate = todayIso
        )
        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess) {
                showMessage("Bugünkü niyetin kaydedildi.")
            } else {
                showMessage("Niyet kaydedilemedi. Tekrar dene.")
            }
        }
    }

    fun saveNote(noteId: String, title: String, content: String) {
        val cleanTitle = title.trim().take(NoteItem.MAX_TITLE_LENGTH)
        val cleanContent = content.trim().take(NoteItem.MAX_CONTENT_LENGTH)
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) return

        val todayIso = _shellState.value.today.toString()
        val item = NoteItem(
            id = noteId,
            title = cleanTitle,
            content = cleanContent,
            dateIso = todayIso,
            clientCreatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val result = repository.saveNote(item)
            if (result.isSuccess) {
                showMessage(if (noteId.isBlank()) "Not kaydedildi." else "Not güncellendi.")
            } else {
                showMessage("Not kaydedilemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun deleteNote(noteId: String) {
        if (noteId.isBlank()) return
        viewModelScope.launch {
            val result = repository.deleteNote(noteId)
            if (result.isSuccess) {
                showMessage("Not silindi.")
            } else {
                showMessage("Not silinemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun logUrgeAndOpenSupport() {
        val current = currentProgressOrDefault()
        val nowMs = System.currentTimeMillis()
        val next = current.copy(
            urgeTimestamps = (current.urgeTimestamps + nowMs).takeLast(UserProgress.MAX_URGE_TIMESTAMPS)
        )
        _shellState.update {
            it.copy(
                selectedTab = AppTab.SUPPORT,
                breathingAutoStartToken = nowMs
            )
        }
        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isFailure) {
                showMessage("Dürtü zamanı kaydedilemedi; nefes egzersizi hazır.")
            }
        }
    }

    fun onBreathingCycleCompleted() {
        val nowMs = System.currentTimeMillis()
        // Safeguard against double firing within a cycle (< 10 seconds)
        if (nowMs - lastBreathingCycleMs < 10_000L) return
        lastBreathingCycleMs = nowMs

        val current = currentProgressOrDefault()
        val todayIso = _shellState.value.today.toString()
        val newCount = (current.urgesOvercomeCount + 1).coerceAtMost(100000)

        val (updatedBadges, newlyUnlocked) = BadgesAndPhases.evaluateNewBadges(
            currentStreak = current.currentStreak,
            urgesOvercomeCount = newCount,
            existingUnlocked = current.unlockedBadges,
            todayIso = todayIso
        )

        val next = current.copy(
            urgesOvercomeCount = newCount,
            unlockedBadges = updatedBadges
        )

        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess && newlyUnlocked.isNotEmpty()) {
                _shellState.update { it.copy(newlyUnlockedBadges = newlyUnlocked) }
            }
        }
    }

    fun updateGoalDays(goalDays: Int) {
        val safeGoal = goalDays.coerceIn(1, UserProgress.MAX_MANUAL_DAYS)
        val current = currentProgressOrDefault()
        val next = current.copy(goalDays = safeGoal)
        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess) {
                showMessage("Hedef $safeGoal gün olarak güncellendi.")
            } else {
                showMessage("Hedef güncellenemedi.")
            }
        }
    }

    fun updateBedtimeReminder(hhMm: String?) {
        val current = currentProgressOrDefault()
        if (hhMm == null) {
            ReminderScheduler.cancelReminder(appContext)
        } else {
            ReminderScheduler.scheduleDailyReminder(appContext, hhMm)
        }
        val next = current.copy(bedtimeReminderTime = hhMm)
        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess) {
                if (hhMm == null) {
                    showMessage("Uyku hatırlatıcısı kapatıldı.")
                } else {
                    showMessage("Uyku hatırlatıcısı ${PeakHourAnalyzer.formatStorageTimeToTurkish(hhMm)} için kuruldu.")
                }
            } else {
                showMessage("Hatırlatıcı buluta kaydedilemedi ancak cihazda güncellendi.")
            }
        }
    }

    fun deleteAccountAndCloudData(
        activityContext: Context,
        credentialManager: CredentialManager,
        onCompleted: () -> Unit
    ) {
        viewModelScope.launch {
            if (!hasActiveNetwork(activityContext)) {
                showMessage("Hesap silme işlemi için aktif internet bağlantısı gerekli. Bağlantını kontrol edip tekrar dene.")
                return@launch
            }

            _shellState.update { it.copy(isBusyAction = true) }
            try {
                val user = Firebase.auth.currentUser
                    ?: run {
                        showMessage("Aktif oturum bulunamadı.")
                        return@launch
                    }

                // Step 1: Re-authenticate and confirm matching UID/email before deleting anything
                val reauthResult = reauthenticateWithGoogle(activityContext, credentialManager)
                if (reauthResult.isFailure) {
                    val err = reauthResult.exceptionOrNull()
                    val msg = when {
                        err is ReauthMismatchException -> err.message ?: "Farklı hesap seçildi."
                        err is GetCredentialCancellationException -> "Silme işlemi iptal edildi."
                        err != null && isLikelyOfflineError(err) ->
                            "Hesap silme işlemi için aktif internet bağlantısı gerekli. Bağlantını kontrol edip tekrar dene."
                        else ->
                            "Güvenlik nedeniyle yeniden Google doğrulaması tamamlanmadan hesap silinemedi."
                    }
                    showMessage(msg)
                    return@launch
                }

                // Step 2: Fetch all notes from SERVER, delete in chunked batches, then delete users/{uid}
                val docDeleteResult = repository.deleteAllUserData(user.uid)
                if (docDeleteResult.isFailure) {
                    val err = docDeleteResult.exceptionOrNull()
                    val msg = if (err != null && isLikelyOfflineError(err)) {
                        "Bulut verilerine ulaşılamadı. İnternet bağlantını kontrol edip tekrar dene."
                    } else {
                        "Bulut verileri silinemedi. Lütfen biraz sonra tekrar dene."
                    }
                    showMessage(msg)
                    return@launch
                }

                // Step 3: Delete FirebaseUser so the same email can re-register fresh later
                try {
                    user.delete().await()
                } catch (_: FirebaseAuthRecentLoginRequiredException) {
                    showMessage("Yeniden doğrulama gerekli. Lütfen tekrar dene.")
                    return@launch
                }

                // Step 4: Cancel local reminder & sign out (key(uid) unmounts listeners cleanly)
                ReminderScheduler.cancelReminder(appContext)
                signOutUser(credentialManager)
                onCompleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = if (isLikelyOfflineError(e)) {
                    "Çevrimdışıyken hesap silinemez. İnternete bağlanıp tekrar dene."
                } else {
                    "Hesap silme sırasında bir hata oluştu. Lütfen tekrar dene."
                }
                showMessage(msg)
            } finally {
                _shellState.update { it.copy(isBusyAction = false) }
            }
        }
    }

    fun peakUrgeWindow(progress: UserProgress): PeakUrgeWindow? {
        return PeakHourAnalyzer.analyze(progress.urgeTimestamps, ZoneId.systemDefault())
    }

    fun dismissBadgeCelebration() {
        _shellState.update { it.copy(newlyUnlockedBadges = emptyList()) }
    }

    fun showMessage(message: String) {
        _shellState.update { it.copy(snackbar = SnackbarPayload(message = message)) }
    }

    fun clearSnackbar() {
        _shellState.update { it.copy(snackbar = null) }
    }
}
