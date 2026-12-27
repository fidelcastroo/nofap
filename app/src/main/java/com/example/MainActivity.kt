package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FilizRepository
import com.example.data.attemptSilentAutoSignIn
import com.example.data.signOutUser
import com.example.domain.NoteItem
import com.example.domain.UserProgress
import com.example.reminders.ReminderScheduler
import com.example.ui.AppTab
import com.example.ui.FilizViewModel
import com.example.ui.ProgressUiState
import com.example.ui.components.BadgeCelebrationDialog
import com.example.ui.components.BadgesAndPhasesModal
import com.example.ui.components.BedtimeReminderDialog
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.FilizBottomBar
import com.example.ui.components.GoalDaysDialog
import com.example.ui.components.IntentionEditorDialog
import com.example.ui.components.NoteDeleteConfirmDialog
import com.example.ui.components.NoteEditorBottomSheet
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.SetStartDayBottomSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotesSubTab
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.CreamText
import com.example.ui.theme.FilizTheme
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyCard
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.WarmGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ReminderScheduler.ensureNotificationChannel(applicationContext)

        setContent {
            FilizTheme {
                FilizAppRoot()
            }
        }
    }
}

@Composable
private fun FilizAppRoot() {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Offline-safe startup: check locally cached FirebaseAuth.currentUser immediately
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var attemptedSilent by remember { mutableStateOf(currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!attemptedSilent && currentUser == null) {
            attemptedSilent = true
            val ok = attemptSilentAutoSignIn(context, credentialManager)
            if (ok) {
                currentUser = Firebase.auth.currentUser
            }
        }
    }

    val activeUser = currentUser
    if (activeUser == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(activeUser.uid) {
            AuthenticatedMainShell(
                userId = activeUser.uid,
                userEmail = activeUser.email,
                credentialManager = credentialManager
            )
        }
    }
}

@Composable
private fun AuthenticatedMainShell(
    userId: String,
    userEmail: String?,
    credentialManager: CredentialManager
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: FilizViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                FilizViewModel(
                    userId = userId,
                    repository = FilizRepository(appContext),
                    appContext = appContext
                )
            }
        }
    )

    val shellState by vm.shellState.collectAsStateWithLifecycle()
    val progressState by vm.progressState.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()

    // Hoisted per-tab scroll & UI state so switching tabs is instantaneous and keeps position
    val todayScrollState = rememberScrollState()
    val progressScrollState = rememberScrollState()
    val supportScrollState = rememberScrollState()
    val notesListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    var notesSubTab by remember { mutableStateOf(NotesSubTab.NOTES) }
    var progressDisplayedMonth by remember { mutableStateOf(YearMonth.from(shellState.today)) }

    // Lifecycle observer: sync clock/calendar on ON_RESUME & pause live timers/animations on ON_STOP
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppResumed = true
                    vm.onAppResume()
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Dialog & bottom sheet states
    var showIntentionDialog by remember { mutableStateOf(false) }
    var showSetStartDaySheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetIncludesNote by remember { mutableStateOf(false) }
    var showBadgesModal by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var notePendingDelete by remember { mutableStateOf<NoteItem?>(null) }

    // Android 13+ POST_NOTIFICATIONS runtime flow when enabling bedtime reminder
    var pendingReminderTime by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderTime
        pendingReminderTime = null
        if (pending != null) {
            vm.updateBedtimeReminder(pending)
            if (!granted) {
                vm.showMessage("Bildirim izni verilmedi; hatırlatıcıyı Ayarlar'dan etkinleştirebilirsin.")
            }
        }
    }

    val requestAndSaveReminder: (String) -> Unit = { hhMm ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                vm.updateBedtimeReminder(hhMm)
            } else {
                pendingReminderTime = hhMm
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            vm.updateBedtimeReminder(hhMm)
        }
    }

    // Keep local AlarmManager synced with cloud bedtimeReminderTime
    val loadedProgress = (progressState as? ProgressUiState.Success)?.progress
    LaunchedEffect(loadedProgress?.bedtimeReminderTime) {
        val reminder = loadedProgress?.bedtimeReminderTime
        if (reminder != null) {
            ReminderScheduler.scheduleDailyReminder(appContext, reminder)
        }
    }

    // Snackbar handler
    LaunchedEffect(shellState.snackbar?.id) {
        val payload = shellState.snackbar ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = payload.message,
            duration = SnackbarDuration.Short
        )
        vm.clearSnackbar()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyBackground),
        containerColor = NavyBackground,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = NavyCard,
                    contentColor = CreamText,
                    actionColor = WarmGold,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        bottomBar = {
            FilizBottomBar(
                selectedTab = shellState.selectedTab,
                onSelectTab = vm::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NavyBackground)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (val state = progressState) {
                is ProgressUiState.Loading -> {
                    CircularProgressIndicator(
                        color = WarmGold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is ProgressUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateMuted,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 32.dp)
                    )
                }

                is ProgressUiState.Success -> {
                    val progress: UserProgress = state.progress
                    val peakWindow = remember(progress.urgeTimestamps) {
                        vm.peakUrgeWindow(progress)
                    }

                    Crossfade(
                        targetState = shellState.selectedTab,
                        animationSpec = tween(durationMillis = 120),
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.TODAY -> TodayScreen(
                                progress = progress,
                                streakStartAt = state.streakStartAt,
                                elapsedDays = state.elapsedDays,
                                today = shellState.today,
                                currentHour = shellState.currentHour,
                                isTimerActive = isAppResumed && shellState.selectedTab == AppTab.TODAY,
                                scrollState = todayScrollState,
                                onElapsedDaysChanged = vm::onDayRollover,
                                onEditDayClick = { showSetStartDaySheet = true },
                                onResetClick = {
                                    resetIncludesNote = false
                                    showResetDialog = true
                                },
                                onEditIntentionClick = { showIntentionDialog = true },
                                onOpenBadgesModal = { showBadgesModal = true },
                                onToggleFavoriteTip = vm::toggleFavoriteTip,
                                onUrgeClick = vm::logUrgeAndOpenSupport
                            )

                            AppTab.PROGRESS -> ProgressScreen(
                                progress = progress,
                                today = shellState.today,
                                userEmail = userEmail,
                                peakWindow = peakWindow,
                                displayedMonth = progressDisplayedMonth,
                                onDisplayedMonthChange = { progressDisplayedMonth = it },
                                onOpenReminderDialog = { showReminderDialog = true },
                                onDisableReminder = { vm.updateBedtimeReminder(null) },
                                onOpenGoalDialog = { showGoalDialog = true },
                                onOpenRelapseDialog = {
                                    resetIncludesNote = true
                                    showResetDialog = true
                                },
                                onOpenBadgesModal = { showBadgesModal = true },
                                onSignOutClick = {
                                    scope.launch {
                                        ReminderScheduler.cancelReminder(appContext)
                                        signOutUser(credentialManager)
                                    }
                                },
                                onOpenDeleteAccountDialog = { showDeleteAccountDialog = true },
                                scrollState = progressScrollState
                            )

                            AppTab.NOTES -> NotesScreen(
                                notesState = notesState,
                                favoriteTipIds = progress.favoriteTipIds,
                                selectedSubTab = notesSubTab,
                                onSelectSubTab = { notesSubTab = it },
                                onToggleFavoriteTip = vm::toggleFavoriteTip,
                                onAddNoteClick = {
                                    editingNote = null
                                    showNoteEditor = true
                                },
                                onNoteClick = { note ->
                                    editingNote = note
                                    showNoteEditor = true
                                },
                                notesListState = notesListState,
                                favoritesListState = favoritesListState
                            )

                            AppTab.SUPPORT -> SupportScreen(
                                isBreathingActive = isAppResumed && shellState.selectedTab == AppTab.SUPPORT,
                                breathingAutoStartToken = shellState.breathingAutoStartToken,
                                onBreathingCycleCompleted = vm::onBreathingCycleCompleted,
                                onOpenDeleteAccountDialog = { showDeleteAccountDialog = true },
                                onShowMessage = vm::showMessage,
                                scrollState = supportScrollState
                            )
                        }
                    }

                    if (shellState.isBusyAction) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NavyBackground.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = WarmGold)
                        }
                    }

                    if (showSetStartDaySheet) {
                        SetStartDayBottomSheet(
                            initialDays = state.elapsedDays,
                            today = shellState.today,
                            onConfirmDays = vm::setManualStartDay,
                            onDismiss = { showSetStartDaySheet = false }
                        )
                    }

                    if (showResetDialog) {
                        ResetConfirmDialog(
                            currentStreak = state.elapsedDays,
                            includeOptionalNote = resetIncludesNote,
                            onConfirm = { note -> vm.resetStreakToday(note) },
                            onDismiss = { showResetDialog = false }
                        )
                    }

                    if (showIntentionDialog) {
                        val initial = if (progress.intentionDate == shellState.today.toString()) {
                            progress.dailyIntention
                        } else {
                            ""
                        }
                        IntentionEditorDialog(
                            initialText = initial,
                            onSave = vm::saveIntention,
                            onDismiss = { showIntentionDialog = false }
                        )
                    }

                    if (showNoteEditor) {
                        NoteEditorBottomSheet(
                            editingNote = editingNote,
                            onSave = vm::saveNote,
                            onRequestDelete = { note ->
                                showNoteEditor = false
                                notePendingDelete = note
                            },
                            onDismiss = { showNoteEditor = false }
                        )
                    }

                    notePendingDelete?.let { pending ->
                        NoteDeleteConfirmDialog(
                            onConfirm = { vm.deleteNote(pending.id) },
                            onDismiss = { notePendingDelete = null }
                        )
                    }

                    if (showBadgesModal) {
                        BadgesAndPhasesModal(
                            progress = progress,
                            onDismiss = { showBadgesModal = false }
                        )
                    }

                    if (showReminderDialog) {
                        BedtimeReminderDialog(
                            currentReminder = progress.bedtimeReminderTime,
                            peakWindow = peakWindow,
                            onSave = requestAndSaveReminder,
                            onDisable = { vm.updateBedtimeReminder(null) },
                            onDismiss = { showReminderDialog = false }
                        )
                    }

                    if (showGoalDialog) {
                        GoalDaysDialog(
                            currentGoal = progress.goalDays,
                            onSave = vm::updateGoalDays,
                            onDismiss = { showGoalDialog = false }
                        )
                    }

                    if (showDeleteAccountDialog) {
                        DeleteAccountConfirmDialog(
                            onConfirm = {
                                vm.deleteAccountAndCloudData(
                                    activityContext = context,
                                    credentialManager = credentialManager,
                                    onCompleted = {}
                                )
                            },
                            onDismiss = { showDeleteAccountDialog = false }
                        )
                    }

                    if (shellState.newlyUnlockedBadges.isNotEmpty()) {
                        BadgeCelebrationDialog(
                            badges = shellState.newlyUnlockedBadges,
                            onDismiss = vm::dismissBadgeCelebration
                        )
                    }
                }
            }
        }
    }
}
