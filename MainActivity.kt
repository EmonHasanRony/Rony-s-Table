package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.FocusDatabase
import com.example.data.local.LocalFocusRepository
import com.example.data.model.CustomSubject
import com.example.data.model.DailyTodo
import com.example.data.model.StudyChapter
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.data.model.UiState
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.remote.FocusRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.AddOrEditNameDialog
import com.example.ui.components.AddOrEditTodoDialog
import com.example.ui.components.EditOrAddSessionDialog
import com.example.ui.components.EditStopwatchTimeDialog
import com.example.ui.components.SettingsAndAccountDialog
import com.example.ui.screens.AnalyticsDashboardScreen
import com.example.ui.screens.FocusHomeScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SubjectsScreen
import com.example.ui.theme.FocusFlowTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.FocusViewModel
import com.example.ui.viewmodel.StopwatchUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class FocusTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FOCUS("Focus", Icons.Filled.EditNote, Icons.Outlined.EditNote),
    SUBJECTS("Subjects", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    ANALYTICS("Analytics", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    HISTORY("History", Icons.Filled.History, Icons.Outlined.History)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContext = applicationContext
            val prefsRepository = remember(appContext) { ThemePreferencesRepository(appContext) }
            val themePreference by prefsRepository.themePreference
                .collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
            val scope = rememberCoroutineScope()

            FocusFlowTheme(themePreference = themePreference) {
                AppNavigation(
                    themePreference = themePreference,
                    onSetTheme = { pref -> scope.launch { prefsRepository.setThemePreference(pref) } },
                    onCycleTheme = {
                        val next = when (themePreference) {
                            ThemePreference.SYSTEM -> ThemePreference.DARK
                            ThemePreference.DARK -> ThemePreference.LIGHT
                            ThemePreference.LIGHT -> ThemePreference.SYSTEM
                        }
                        scope.launch { prefsRepository.setThemePreference(next) }
                    }
                )
            }
        }
    }
}

@Composable
fun AppNavigation(
    themePreference: ThemePreference,
    onSetTheme: (ThemePreference) -> Unit,
    onCycleTheme: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // Quietly restore an existing Google session if available, without blocking guest access
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = auth.currentUser },
                onUnauthenticated = { /* Stay smoothly in local guest mode */ },
                scope = scope
            )
        }
    }

    val uid = currentUser?.uid
    val sessionKey = uid ?: "guest"
    key(sessionKey) {
        FocusMainShell(
            currentUserId = uid,
            userEmail = currentUser?.email,
            themePreference = themePreference,
            onSetTheme = onSetTheme,
            onCycleTheme = onCycleTheme
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusMainShell(
    currentUserId: String?,
    userEmail: String?,
    themePreference: ThemePreference,
    onSetTheme: (ThemePreference) -> Unit,
    onCycleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vmKey = currentUserId ?: "guest"

    val viewModel: FocusViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val prefsRepo = ThemePreferencesRepository(app.applicationContext)
                val localDb = FocusDatabase.getInstance(app.applicationContext)
                FocusViewModel(
                    cloudRepository = FocusRepository(db),
                    localRepository = LocalFocusRepository(localDb.localFocusDao(), prefsRepo),
                    prefsRepository = prefsRepo,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val notepadDraft by viewModel.notepadDraft.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val todayTodosState by viewModel.todayTodosState.collectAsStateWithLifecycle()
    val subjectsState by viewModel.subjectsState.collectAsStateWithLifecycle()
    val syllabusSummary by viewModel.syllabusSummaryState.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettingsState.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsState.collectAsStateWithLifecycle()

    val customSubjects = (subjectsState as? UiState.Success)?.data ?: emptyList()
    val customSubjectNames = remember(customSubjects) { customSubjects.map { it.name } }

    var selectedTab by remember { mutableStateOf(FocusTab.FOCUS) }
    var showEditStopwatchDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<StudySession?>(null) }
    var showAddManualSessionDialog by remember { mutableStateOf(false) }
    var showAddTodoDialog by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<DailyTodo?>(null) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<CustomSubject?>(null) }
    var addChapterForSubject by remember { mutableStateOf<CustomSubject?>(null) }
    var editingChapter by remember { mutableStateOf<StudyChapter?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.feedbackMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (selectedTab != FocusTab.FOCUS) {
        BackHandler { selectedTab = FocusTab.FOCUS }
    }

    val triggerGoogleSignIn: () -> Unit = {
        authErrorMessage = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                showSettingsDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Signed in! Your study data is backed up.")
                }
            },
            onAuthError = { msg ->
                isSigningIn = false
                authErrorMessage = msg
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EditNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.testTag("topbar_sync_status_button")
                            ) {
                                Icon(
                                    imageVector = if (currentUserId != null) {
                                        Icons.Outlined.CloudDone
                                    } else {
                                        Icons.Outlined.CloudOff
                                    },
                                    contentDescription = if (currentUserId != null) {
                                        "Cloud synced"
                                    } else {
                                        "Local mode — tap to sign in for cloud backup"
                                    },
                                    tint = if (currentUserId != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(
                                onClick = onCycleTheme,
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (themePreference == ThemePreference.DARK) {
                                        Icons.Outlined.LightMode
                                    } else {
                                        Icons.Outlined.DarkMode
                                    },
                                    contentDescription = "Toggle theme (${themePreference.label})"
                                )
                            }
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Preferences and cloud backup"
                                )
                            }
                        }
                    )

                    CompactStopwatchBar(
                        stopwatchState = stopwatchState,
                        onStartOrResume = viewModel::startOrResumeStopwatch,
                        onPause = viewModel::pauseStopwatch,
                        onOpenEdit = { showEditStopwatchDialog = true },
                        onSaveSession = { viewModel.saveStopwatchSession() },
                        onReset = viewModel::resetStopwatch,
                        onSubjectTap = { selectedTab = FocusTab.SUBJECTS }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        FocusTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        FocusTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        FocusTab.FOCUS -> {
                            FocusHomeScreen(
                                notepadText = notepadDraft,
                                activeSubject = stopwatchState.selectedSubject,
                                linkedTaskTitle = stopwatchState.linkedTaskTitle,
                                customSubjects = customSubjects,
                                analytics = analytics,
                                todayTodosState = todayTodosState,
                                sessionsState = sessionsState,
                                isSignedIn = currentUserId != null,
                                onOptionalSignInClick = triggerGoogleSignIn,
                                onNotepadChange = viewModel::onNotepadTextChanged,
                                onClearNotepad = viewModel::clearNotepad,
                                onSelectSubject = viewModel::setSelectedSubject,
                                onOpenAddSubjectDialog = { showAddSubjectDialog = true },
                                onClearLinkedTask = viewModel::clearLinkedTask,
                                onQuickAddTodo = { title ->
                                    viewModel.addTodayTodo(
                                        title = title,
                                        subject = stopwatchState.selectedSubject,
                                        targetMinutes = 0L
                                    )
                                },
                                onOpenAddTodoDialog = { showAddTodoDialog = true },
                                onToggleTodo = viewModel::toggleTodo,
                                onFocusTodo = viewModel::linkTodoToStopwatch,
                                onEditTodo = { editingTodo = it },
                                onDeleteTodo = { viewModel.deleteTodo(it.id) },
                                onEditSession = { editingSession = it }
                            )
                        }
                        FocusTab.SUBJECTS -> {
                            SubjectsScreen(
                                subjectsState = subjectsState,
                                syllabusSummary = syllabusSummary,
                                activeSubjectName = stopwatchState.selectedSubject,
                                onAddSubjectClick = { showAddSubjectDialog = true },
                                onEditSubjectClick = { editingSubject = it },
                                onDeleteSubjectClick = { viewModel.deleteSubject(it.id) },
                                onFocusSubject = { subj ->
                                    viewModel.setSelectedSubject(subj.name)
                                    selectedTab = FocusTab.FOCUS
                                },
                                onAddChapterClick = { addChapterForSubject = it },
                                onToggleChapter = viewModel::toggleChapter,
                                onEditChapterClick = { editingChapter = it },
                                onDeleteChapterClick = { viewModel.deleteChapter(it.id) }
                            )
                        }
                        FocusTab.ANALYTICS -> {
                            AnalyticsDashboardScreen(
                                analytics = analytics,
                                syllabusSummary = syllabusSummary,
                                onEditDailyGoal = { showSettingsDialog = true }
                            )
                        }
                        FocusTab.HISTORY -> {
                            HistoryScreen(
                                sessionsState = sessionsState,
                                onEditSession = { editingSession = it },
                                onAddManualSession = { showAddManualSessionDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditStopwatchDialog) {
        EditStopwatchTimeDialog(
            currentMinutes = (stopwatchState.elapsedSeconds / 60).coerceAtLeast(0),
            onDismiss = { showEditStopwatchDialog = false },
            onApplyMinutes = { mins ->
                viewModel.setStopwatchMinutes(mins)
                showEditStopwatchDialog = false
            },
            onSaveSessionWithMinutes = { mins ->
                viewModel.saveStopwatchSession(minutesOverride = mins.toLong())
                showEditStopwatchDialog = false
            }
        )
    }

    if (showAddSubjectDialog) {
        AddOrEditNameDialog(
            title = "Add Subject",
            fieldLabel = "Subject name (e.g. Organic Chemistry, History)",
            confirmLabel = "Add",
            onDismiss = { showAddSubjectDialog = false },
            onConfirm = { name ->
                viewModel.addSubject(name)
                showAddSubjectDialog = false
            }
        )
    }

    editingSubject?.let { subject ->
        AddOrEditNameDialog(
            title = "Rename Subject",
            fieldLabel = "Subject name",
            initialValue = subject.name,
            confirmLabel = "Save",
            onDismiss = { editingSubject = null },
            onConfirm = { name ->
                viewModel.updateSubject(subject.id, name)
                editingSubject = null
            }
        )
    }

    addChapterForSubject?.let { subject ->
        AddOrEditNameDialog(
            title = "Add Topic to ${subject.name}",
            fieldLabel = "Chapter or topic name",
            confirmLabel = "Add",
            onDismiss = { addChapterForSubject = null },
            onConfirm = { chapterTitle ->
                viewModel.addChapter(subject.id, chapterTitle)
                addChapterForSubject = null
            }
        )
    }

    editingChapter?.let { chapter ->
        AddOrEditNameDialog(
            title = "Edit Topic / Chapter",
            fieldLabel = "Chapter or topic name",
            initialValue = chapter.title,
            confirmLabel = "Save",
            onDismiss = { editingChapter = null },
            onConfirm = { chapterTitle ->
                viewModel.updateChapterTitle(chapter.id, chapterTitle)
                editingChapter = null
            }
        )
    }

    editingSession?.let { session ->
        EditOrAddSessionDialog(
            existingSession = session,
            customSubjectNames = customSubjectNames,
            onDismiss = { editingSession = null },
            onSave = { subject, note, durationMinutes, dateKey ->
                viewModel.updateStudySession(
                    sessionId = session.id,
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey,
                    linkedTaskTitle = session.linkedTaskTitle
                )
                editingSession = null
            },
            onDelete = {
                viewModel.deleteStudySession(session.id)
                editingSession = null
            }
        )
    }

    if (showAddManualSessionDialog) {
        EditOrAddSessionDialog(
            existingSession = null,
            customSubjectNames = customSubjectNames,
            defaultSubject = stopwatchState.selectedSubject,
            onDismiss = { showAddManualSessionDialog = false },
            onSave = { subject, note, durationMinutes, dateKey ->
                viewModel.addManualSession(
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey
                )
                showAddManualSessionDialog = false
            }
        )
    }

    if (showAddTodoDialog) {
        AddOrEditTodoDialog(
            existingTodo = null,
            customSubjectNames = customSubjectNames,
            onDismiss = { showAddTodoDialog = false },
            onSave = { title, subject, targetMinutes ->
                viewModel.addTodayTodo(title, subject, targetMinutes)
                showAddTodoDialog = false
            }
        )
    }

    editingTodo?.let { todo ->
        AddOrEditTodoDialog(
            existingTodo = todo,
            customSubjectNames = customSubjectNames,
            onDismiss = { editingTodo = null },
            onSave = { title, subject, targetMinutes ->
                viewModel.updateTodo(todo.id, title, subject, targetMinutes)
                editingTodo = null
            }
        )
    }

    if (showSettingsDialog) {
        SettingsAndAccountDialog(
            userEmail = userEmail,
            currentDailyGoalMinutes = userSettings.dailyGoalMinutes,
            currentTheme = themePreference,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            onThemeSelected = { pref ->
                onSetTheme(pref)
                viewModel.setThemePreference(pref)
            },
            onSaveDailyGoal = { goal -> viewModel.updateDailyGoal(goal) },
            onSignInWithGoogle = triggerGoogleSignIn,
            onSignOut = {
                showSettingsDialog = false
                signOutUser(credentialManager, scope)
            },
            onDismiss = {
                authErrorMessage = null
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun CompactStopwatchBar(
    stopwatchState: StopwatchUiState,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onOpenEdit: () -> Unit,
    onSaveSession: () -> Unit,
    onReset: () -> Unit,
    onSubjectTap: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = "Study stopwatch",
                    tint = if (stopwatchState.isRunning) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = StudyDateUtils.formatStopwatch(stopwatchState.elapsedSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("stopwatch_elapsed_text")
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onSubjectTap,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.testTag("stopwatch_subject_badge")
                ) {
                    Text(
                        text = stopwatchState.selectedSubject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenEdit,
                    modifier = Modifier.testTag("stopwatch_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit stopwatch time",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (stopwatchState.hasStarted) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("stopwatch_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset stopwatch",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onSaveSession,
                        modifier = Modifier.testTag("stopwatch_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Log stopwatch study session",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = if (stopwatchState.isRunning) onPause else onStartOrResume,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("stopwatch_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (stopwatchState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (stopwatchState.isRunning) "Pause stopwatch" else "Start stopwatch",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
