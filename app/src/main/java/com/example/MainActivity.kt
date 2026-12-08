package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AuthHelper
import com.example.data.firebase.configureAppCheck
import com.example.data.model.UiStrings
import com.example.ui.components.ArenaStageBackground
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategorySelectionScreen
import com.example.ui.screens.CompetitionHistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HowToUseScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LiveScoreboardScreen
import com.example.ui.screens.ProfileHubScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.QuizCompetitionScreen
import com.example.ui.screens.QuizConfigScreen
import com.example.ui.screens.QuizmasterDashboardScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TopicSearchScreen
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaPurpleRoyal
import com.example.ui.theme.GyanNavBarBg
import com.example.ui.theme.QuizArenaTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.QuizArenaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            QuizArenaRoot()
        }
    }
}

@Composable
private fun QuizArenaRoot() {
    var splashDone by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (!splashDone) {
        QuizArenaTheme(darkTheme = true) {
            SplashScreen(onFinished = { splashDone = true })
        }
    } else if (currentUser == null) {
        QuizArenaTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser!!.displayName?.takeIf { it.isNotBlank() } ?: "Champion"
        val email = currentUser!!.email
        key(uid) {
            AuthenticatedQuizArenaApp(
                currentUserId = uid,
                displayName = displayName,
                userEmail = email
            )
        }
    }
}

@Composable
private fun AuthenticatedQuizArenaApp(
    currentUserId: String,
    displayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: QuizArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                QuizArenaViewModel(
                    appContext = context.applicationContext,
                    userId = currentUserId,
                    displayName = displayName
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val localQuestions by viewModel.localQuestions.collectAsStateWithLifecycle()
    val roomTopics by viewModel.roomTopics.collectAsStateWithLifecycle()
    val savedSession by viewModel.savedSession.collectAsStateWithLifecycle()
    val localHistory by viewModel.localHistory.collectAsStateWithLifecycle()
    val downloadedPacks by viewModel.downloadedPacks.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val cloudHistoryState by viewModel.cloudHistoryState.collectAsStateWithLifecycle()
    val competitionsState by viewModel.managedCompetitionsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val draftConfig by viewModel.draftConfig.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val liveQuiz by viewModel.liveQuiz.collectAsStateWithLifecycle()
    val latestResult by viewModel.latestResult.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val duplicateIds by viewModel.duplicateQuestionIds.collectAsStateWithLifecycle()

    val uiCopy = remember(settings.uiLanguage) { UiStrings.forLanguage(settings.uiLanguage) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            viewModel.clearBanner()
        }
    }

    val navDestinations = listOf(
        Triple(AppScreen.HOME, uiCopy.home, Icons.Default.Home),
        Triple(AppScreen.LEADERBOARD, uiCopy.leaderboard, Icons.Default.EmojiEvents),
        Triple(AppScreen.QUIZ_CONFIG, "Custom Quiz", Icons.Default.Extension),
        Triple(AppScreen.PROFILE, "Profile", Icons.Default.AccountCircle)
    )
    val showChrome = currentScreen != AppScreen.QUIZ_ARENA

    QuizArenaTheme(darkTheme = settings.darkTheme) {
        ArenaStageBackground(darkTheme = settings.darkTheme, modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp
                val navBg = if (settings.darkTheme) GyanNavBarBg else MaterialTheme.colorScheme.surface
                val navSelected = if (settings.darkTheme) ArenaGoldPrimary else MaterialTheme.colorScheme.primary
                val navUnselected = if (settings.darkTheme) Color(0xFF9FB2D6) else MaterialTheme.colorScheme.onSurfaceVariant

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showChrome && !useNavRail) {
                            NavigationBar(
                                containerColor = navBg,
                                tonalElevation = 8.dp
                            ) {
                                navDestinations.forEach { (screen, label, icon) ->
                                    val selected = currentScreen == screen
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(screen, clearStack = screen == AppScreen.HOME) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = navSelected,
                                            selectedTextColor = navSelected,
                                            indicatorColor = ArenaPurpleRoyal.copy(alpha = if (settings.darkTheme) 0.55f else 0.14f),
                                            unselectedIconColor = navUnselected,
                                            unselectedTextColor = navUnselected
                                        )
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
                        if (showChrome && useNavRail) {
                            NavigationRail(
                                containerColor = navBg,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                navDestinations.forEach { (screen, label, icon) ->
                                    val selected = currentScreen == screen
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(screen, clearStack = screen == AppScreen.HOME) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = navSelected,
                                            selectedTextColor = navSelected,
                                            indicatorColor = ArenaPurpleRoyal.copy(alpha = if (settings.darkTheme) 0.55f else 0.14f),
                                            unselectedIconColor = navUnselected,
                                            unselectedTextColor = navUnselected
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentScreen) {
                                AppScreen.HOME -> HomeDashboardScreen(
                                    uiCopy = uiCopy,
                                    displayName = displayName,
                                    profile = (profileState as? CloudUiState.Success)?.data,
                                    localQuestionCount = localQuestions.size,
                                    roomTopicCount = roomTopics.size,
                                    downloadedPacks = downloadedPacks,
                                    savedSession = savedSession,
                                    onNavigate = { viewModel.navigateTo(it) },
                                    onQuickMode = { viewModel.selectModeQuickLaunch(it) },
                                    onResumeQuiz = { viewModel.resumeInterruptedQuiz() },
                                    onDiscardSaved = { viewModel.discardInterruptedQuiz() },
                                    onSelectTopic = { viewModel.selectTopicForConfig(it) },
                                    onSelectCustomTopic = { viewModel.selectCustomTopicForConfig(it) }
                                )

                                AppScreen.TOPIC_SEARCH -> TopicSearchScreen(
                                    uiCopy = uiCopy,
                                    localQuestions = localQuestions,
                                    generationState = generationState,
                                    onBack = { viewModel.navigateBack() },
                                    onSelectTopic = { viewModel.selectTopicForConfig(it) },
                                    onSelectCustomTopic = { viewModel.selectCustomTopicForConfig(it) },
                                    onDownloadPack = { t, c -> viewModel.downloadOfflineTopicPack(t, c) },
                                    onDismissGeneration = { viewModel.resetGenerationState() }
                                )

                                AppScreen.CATEGORIES -> CategorySelectionScreen(
                                    localQuestions = localQuestions,
                                    onBack = { viewModel.navigateBack() },
                                    onSelectTopic = { viewModel.selectTopicForConfig(it) },
                                    onDownloadPack = { t, c -> viewModel.downloadOfflineTopicPack(t, c) }
                                )

                                AppScreen.QUIZ_CONFIG -> QuizConfigScreen(
                                    config = draftConfig,
                                    generationState = generationState,
                                    onBack = { viewModel.navigateBack() },
                                    onUpdateConfig = { viewModel.updateDraftConfig(it) },
                                    onLaunch = { partial -> viewModel.launchConfiguredQuiz(partial) },
                                    onCancelGeneration = { viewModel.resetGenerationState() }
                                )

                                AppScreen.QUIZ_ARENA -> QuizCompetitionScreen(
                                    uiCopy = uiCopy,
                                    state = liveQuiz,
                                    sfxEnabled = settings.sfxEnabled,
                                    bgMusicEnabled = settings.bgMusicEnabled,
                                    onExit = { viewModel.navigateBack() },
                                    onSelectOption = { viewModel.selectOption(it) },
                                    onLockAnswer = { viewModel.lockSelectedAnswer() },
                                    onHostReveal = { viewModel.hostRevealLockedAnswer() },
                                    onNextQuestion = { viewModel.nextQuestion() },
                                    onUseLifeline = { viewModel.useLifeline(it) },
                                    onRecordAudienceVote = { viewModel.recordAudienceVote(it) },
                                    onCloseAudiencePoll = { viewModel.closeAudiencePoll() },
                                    onSubmitExpert = { n, o, note -> viewModel.submitExpertInput(n, o, note) },
                                    onTogglePause = { viewModel.toggleTimerPause() },
                                    onToggleFullScreen = { viewModel.toggleFullScreenMode() },
                                    onToggleSfx = { viewModel.setSfxEnabled(!settings.sfxEnabled) },
                                    onToggleMusic = { viewModel.setBgMusicEnabled(!settings.bgMusicEnabled) },
                                    onTriggerBuzzer = { viewModel.triggerBuzzer(it) },
                                    onOpenScoreboard = { viewModel.navigateTo(AppScreen.LIVE_SCOREBOARD) },
                                    onFinishEarly = { viewModel.finishCompetition() }
                                )

                                AppScreen.QUIZMASTER -> QuizmasterDashboardScreen(
                                    competitionsState = competitionsState,
                                    defaultLanguage = settings.questionLanguage,
                                    onBack = { viewModel.navigateBack() },
                                    onCreateOrUpdate = { viewModel.saveManagedCompetition(it) },
                                    onDelete = { viewModel.deleteManagedCompetition(it) },
                                    onLaunch = { viewModel.launchManagedCompetition(it) },
                                    onOpenScoreboard = { viewModel.navigateTo(AppScreen.LIVE_SCOREBOARD) }
                                )

                                AppScreen.LIVE_SCOREBOARD -> LiveScoreboardScreen(
                                    liveState = liveQuiz,
                                    onBack = { viewModel.navigateBack() },
                                    onAdjustScore = { name, delta -> viewModel.adjustParticipantScore(name, delta) },
                                    onToggleTieBreaker = { viewModel.toggleTieBreakerMode() }
                                )

                                AppScreen.QUESTION_BANK -> QuestionBankScreen(
                                    questions = localQuestions,
                                    duplicateIds = duplicateIds,
                                    defaultLanguage = settings.questionLanguage,
                                    onBack = { viewModel.navigateBack() },
                                    onUpsertQuestion = { viewModel.upsertQuestion(it) },
                                    onDeleteQuestion = { viewModel.deleteQuestion(it) },
                                    onUpdateStatus = { id, st -> viewModel.updateQuestionStatus(id, st) },
                                    onScanDuplicates = { viewModel.scanForDuplicates() },
                                    onImportUri = { viewModel.importQuestionsFromUri(it) },
                                    onExportPdf = { viewModel.exportBankPdf(it) },
                                    onExportJson = { viewModel.exportBankJson(it) },
                                    onExportCsv = { viewModel.exportBankCsv(it) },
                                    onExportExcel = { viewModel.exportBankExcel(it) },
                                    onSyncCloud = { viewModel.syncBackupToCloud() }
                                )

                                AppScreen.RESULTS -> ResultsScreen(
                                    summary = latestResult,
                                    onBackHome = { viewModel.navigateTo(AppScreen.HOME, clearStack = true) },
                                    onExportPdf = { viewModel.exportLatestResultPdf() },
                                    onExportCertificate = { viewModel.exportLatestCertificatePdf() },
                                    onExportExcel = { viewModel.exportLatestResultExcel() },
                                    onExportCsv = { viewModel.exportLatestResultCsv() }
                                )

                                AppScreen.LEADERBOARD -> LeaderboardScreen(
                                    leaderboardState = leaderboardState,
                                    onBack = { viewModel.navigateBack() }
                                )

                                AppScreen.HISTORY -> CompetitionHistoryScreen(
                                    localHistory = localHistory,
                                    cloudHistoryState = cloudHistoryState,
                                    onBack = { viewModel.navigateBack() }
                                )

                                AppScreen.PROFILE -> ProfileHubScreen(
                                    displayName = displayName,
                                    userEmail = userEmail.orEmpty(),
                                    profile = (profileState as? CloudUiState.Success)?.data,
                                    settings = settings,
                                    localQuestionCount = localQuestions.size,
                                    roomTopicCount = roomTopics.size,
                                    downloadedPacksCount = downloadedPacks.size,
                                    onBack = { viewModel.navigateBack() },
                                    onNavigate = { viewModel.navigateTo(it) }
                                )

                                AppScreen.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    userEmail = userEmail,
                                    displayName = displayName,
                                    downloadedPacks = downloadedPacks,
                                    onBack = { viewModel.navigateBack() },
                                    onSetDarkTheme = { viewModel.setDarkTheme(it) },
                                    onSetUiLanguage = { viewModel.setUiLanguage(it) },
                                    onSetQuestionLanguage = { viewModel.setQuestionLanguage(it) },
                                    onSetSfx = { viewModel.setSfxEnabled(it) },
                                    onSetMusic = { viewModel.setBgMusicEnabled(it) },
                                    onSetRole = { viewModel.setUserRole(it) },
                                    onSetAutoSync = { viewModel.setAutoCloudSync(it) },
                                    onBackupCloud = { viewModel.syncBackupToCloud() },
                                    onRestoreCloud = { viewModel.restoreFromCloud() },
                                    onOpenHowToUse = { viewModel.navigateTo(AppScreen.HOW_TO_USE) },
                                    onOpenAbout = { viewModel.navigateTo(AppScreen.ABOUT) },
                                    onSignOut = {
                                        viewModel.soundEngine.setAmbientMusicActive(false)
                                        AuthHelper.signOut(credentialManager, scope)
                                    }
                                )

                                AppScreen.HOW_TO_USE -> HowToUseScreen(onBack = { viewModel.navigateBack() })

                                AppScreen.ABOUT -> AboutAppScreen(onBack = { viewModel.navigateBack() })
                            }
                        }
                    }
                }
            }
        }
    }
}
