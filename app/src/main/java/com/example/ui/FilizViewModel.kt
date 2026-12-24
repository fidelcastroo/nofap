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
import com.example.domain.UndoCheckInSnapshot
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
    data class Success(val progress: UserProgress) : ProgressUiState
    data class Error(val message: String) : ProgressUiState
}

sealed interface NotesUiState {
    data object Loading : NotesUiState
    data class Success(val notes: List<NoteItem>) : NotesUiState
    data class Error(val message: String) : NotesUiState
}

data class SnackbarPayload(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val actionLabel: String? = null,
    val isUndoCheckIn: Boolean = false
)

data class ShellUiState(
    val selectedTab: AppTab = AppTab.TODAY,
    val today: LocalDate = StreakEngine.today(),
    val currentHour: Int = LocalTime.now(ZoneId.systemDefault()).hour,
    val breathingAutoStartToken: Long = 0L,
    val undoSnapshot: UndoCheckInSnapshot? = null,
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

    private var lastBreathingCycleMs: Long = 0L

    val progressState: StateFlow<ProgressUiState> = combine(
        repository.observeProgress(userId),
        _shellState.map { it.today }
    ) { raw, today ->
        val zone = ZoneId.systemDefault()
        val computedCurrent = StreakEngine.calculateCurrentStreak(
            cleanDates = raw.cleanDates,
            relapseDates = raw.relapseDates,
            streakResetAt = raw.streakResetAt,
            today = today,
            zoneId = zone
        )
        val computedLongest = StreakEngine.calculateLongestStreak(
            cleanDates = raw.cleanDates,
            relapseDates = raw.relapseDates,
            existingLongest = raw.longestStreak,
            streakResetAt = raw.streakResetAt,
            today = today,
            zoneId = zone
        )
        ProgressUiState.Success(
            raw.copy(
                currentStreak = computedCurrent,
                longestStreak = computedLongest
            )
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
        }
    }

    fun selectTab(tab: AppTab) {
        _shellState.update { it.copy(selectedTab = tab) }
    }

    fun refreshLocalClockIfNeeded() {
        val zone = ZoneId.systemDefault()
        val nowDate = LocalDate.now(zone)
        val nowHour = LocalTime.now(zone).hour
        _shellState.update { state ->
            if (state.today != nowDate || state.currentHour != nowHour) {
                state.copy(today = nowDate, currentHour = nowHour)
            } else {
                state
            }
        }
    }

    fun currentProgressOrDefault(): UserProgress {
        return (progressState.value as? ProgressUiState.Success)?.progress ?: UserProgress()
    }

    fun checkInToday() {
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val zone = ZoneId.systemDefault()

        if (StreakEngine.isRelapsedOnDate(today, current.relapseDates, current.streakResetAt, zone)) {
            showMessage("Bugün için sıfırlama kaydı bulunuyor. Yeni seri yarın başlayacak.")
            return
        }
        if (today.toString() in current.cleanDates) {
            showMessage("Bugün zaten temiz olarak kaydedildi.")
            return
        }

        val updatedCleanDates = (current.cleanDates + today.toString()).distinct().sorted()
        val newCurrentStreak = StreakEngine.calculateCurrentStreak(
            cleanDates = updatedCleanDates,
            relapseDates = current.relapseDates,
            streakResetAt = current.streakResetAt,
            today = today,
            zoneId = zone
        )
        val newLongestStreak = maxOf(
            current.longestStreak,
            StreakEngine.calculateLongestStreak(
                cleanDates = updatedCleanDates,
                relapseDates = current.relapseDates,
                existingLongest = current.longestStreak,
                streakResetAt = current.streakResetAt,
                today = today,
                zoneId = zone
            )
        )

        val (updatedBadges, newlyUnlocked) = BadgesAndPhases.evaluateNewBadges(
            currentStreak = newCurrentStreak,
            urgesOvercomeCount = current.urgesOvercomeCount,
            existingUnlocked = current.unlockedBadges,
            todayIso = today.toString()
        )

        val snapshot = UndoCheckInSnapshot(
            addedDate = today.toString(),
            previousLongestStreak = current.longestStreak,
            previousCurrentStreak = current.currentStreak,
            newlyUnlockedBadgeIds = newlyUnlocked.map { it.id }.toSet()
        )

        val nextProgress = current.copy(
            cleanDates = updatedCleanDates,
            currentStreak = newCurrentStreak,
            longestStreak = newLongestStreak,
            unlockedBadges = updatedBadges
        )

        viewModelScope.launch {
            val result = repository.saveProgress(nextProgress)
            if (result.isSuccess) {
                _shellState.update {
                    it.copy(
                        undoSnapshot = snapshot,
                        newlyUnlockedBadges = newlyUnlocked,
                        snackbar = SnackbarPayload(
                            message = "Bugün temiz olarak kaydedildi.",
                            actionLabel = "Geri al",
                            isUndoCheckIn = true
                        )
                    )
                }
            } else {
                showMessage("Kayıt kaydedilemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun undoLastCheckIn() {
        val snapshot = _shellState.value.undoSnapshot ?: return
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val zone = ZoneId.systemDefault()

        val revertedDates = current.cleanDates.filterNot { it == snapshot.addedDate }
        val revertedStreak = StreakEngine.calculateCurrentStreak(
            cleanDates = revertedDates,
            relapseDates = current.relapseDates,
            streakResetAt = current.streakResetAt,
            today = today,
            zoneId = zone
        )
        val revertedBadges = current.unlockedBadges.filterKeys { it !in snapshot.newlyUnlockedBadgeIds }

        val reverted = current.copy(
            cleanDates = revertedDates,
            currentStreak = revertedStreak,
            longestStreak = snapshot.previousLongestStreak,
            unlockedBadges = revertedBadges
        )

        viewModelScope.launch {
            val result = repository.saveProgress(reverted)
            if (result.isSuccess) {
                _shellState.update {
                    it.copy(
                        undoSnapshot = null,
                        newlyUnlockedBadges = emptyList(),
                        snackbar = SnackbarPayload(message = "Bugünkü kayıt geri alındı.")
                    )
                }
            } else {
                showMessage("Geri alma tamamlanamadı. Lütfen tekrar dene.")
            }
        }
    }

    fun resetStreakToday(note: String = "") {
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val next = StreakEngine.applyReset(
            progress = current,
            note = note,
            today = today,
            nowMs = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val result = repository.saveProgress(next)
            if (result.isSuccess) {
                _shellState.update {
                    it.copy(
                        undoSnapshot = null,
                        snackbar = SnackbarPayload(
                            message = "Seri sıfırlandı. Geçmişin ve rozetlerin korundu."
                        )
                    )
                }
            } else {
                showMessage("Sıfırlama kaydedilemedi. Lütfen tekrar dene.")
            }
        }
    }

    fun setManualStartDay(selectedDays: Int) {
        val current = currentProgressOrDefault()
        val today = _shellState.value.today
        val zone = ZoneId.systemDefault()
        val resultData = StreakEngine.applyManualStartDay(
            progress = current,
            selectedDays = selectedDays,
            today = today,
            zoneId = zone
        )

        viewModelScope.launch {
            val result = repository.saveProgress(resultData.progress)
            if (result.isSuccess) {
                val safeDays = selectedDays.coerceIn(0, UserProgress.MAX_MANUAL_DAYS)
                _shellState.update {
                    it.copy(
                        undoSnapshot = null,
                        newlyUnlockedBadges = resultData.newlyUnlockedBadges,
                        snackbar = SnackbarPayload(
                            message = "Sayaç $safeDays. günden başlatıldı."
                        )
                    )
                }
            } else {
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
