package com.example.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.QuizSoundEngine
import com.example.data.firebase.AiQuestionEngine
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.AppSettings
import com.example.data.local.DifficultyLevelEntity
import com.example.data.local.DownloadedPackEntity
import com.example.data.local.LocalHistoryEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionValidator
import com.example.data.local.QuizDatabase
import com.example.data.local.QuizLocalRepository
import com.example.data.local.SavedSessionEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.TopicWithTranslations
import com.example.data.model.AnswerRecord
import com.example.data.model.CompetitionHistoryDoc
import com.example.data.model.DifficultyLevel
import com.example.data.model.KbcRewardLadder
import com.example.data.model.LeaderboardEntryDoc
import com.example.data.model.LifelineType
import com.example.data.model.ManagedCompetitionDoc
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionOrigin
import com.example.data.model.QuizConfig
import com.example.data.model.QuizMode
import com.example.data.model.QuizResultSummary
import com.example.data.model.TopicItem
import com.example.data.model.UserProfileDoc
import com.example.data.model.UserRole
import com.example.data.model.VerificationStatus
import com.example.domain.quiz.CompetitionCountdownTimer
import com.example.domain.quiz.LifelineActivationResult
import com.example.domain.quiz.LifelineEffect
import com.example.domain.quiz.LifelineEngine
import com.example.domain.quiz.LifelineRejectionReason
import com.example.domain.quiz.LifelineUsageState
import com.example.domain.quiz.TimerCallbacks
import com.example.domain.quiz.TimerExpirationAction
import com.example.domain.quiz.TimerSnapshot
import com.example.domain.quiz.TimeoutPolicy
import com.example.export.ExportManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "QuizArenaViewModel"

class QuizArenaViewModel(
    private val appContext: Context,
    private val userId: String,
    private val displayName: String
) : ViewModel() {

    private val db = QuizDatabase.getInstance(appContext)
    private val localRepo = QuizLocalRepository(db)
    private val questionDao = db.questionDao()
    private val savedSessionDao = db.savedSessionDao()
    private val localHistoryDao = db.localHistoryDao()
    private val downloadedPackDao = db.downloadedPackDao()

    private val settingsStore = SettingsDataStore(appContext)
    private val firestoreRepo = FirestoreRepository(appContext)
    private val aiEngine = AiQuestionEngine()
    private val lifelineEngine = LifelineEngine()
    private val countdownTimer = CompetitionCountdownTimer(scope = viewModelScope)
    val soundEngine = QuizSoundEngine()

    // --- NAVIGATION STACK ---
    private val _screenStack = MutableStateFlow(listOf(AppScreen.HOME))
    val currentScreen: StateFlow<AppScreen> = _screenStack
        .map { it.lastOrNull() ?: AppScreen.HOME }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppScreen.HOME)

    fun navigateTo(screen: AppScreen, clearStack: Boolean = false) {
        _screenStack.update { stack ->
            if (clearStack) listOf(screen)
            else if (stack.lastOrNull() == screen) stack
            else stack + screen
        }
    }

    fun navigateBack(): Boolean {
        val current = _screenStack.value
        if (current.size <= 1) return false
        if (current.last() == AppScreen.QUIZ_ARENA) {
            stopTimer()
            soundEngine.setAmbientMusicActive(false)
        }
        _screenStack.value = current.dropLast(1)
        return true
    }

    // --- SETTINGS ---
    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    // --- LOCAL ROOM FLOWS ---
    val localQuestions: StateFlow<List<QuestionItem>> = localRepo.allQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomTopics: StateFlow<List<TopicWithTranslations>> = localRepo.topicsWithTranslations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomDifficultyLevels: StateFlow<List<DifficultyLevelEntity>> = localRepo.difficultyLevels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedSession: StateFlow<SavedSessionEntity?> = localRepo.activeSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val localHistory: StateFlow<List<LocalHistoryEntity>> = localRepo.localHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloadedPacks: StateFlow<List<DownloadedPackEntity>> = localRepo.downloadedPacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- FIRESTORE REALTIME FLOWS (Two-tier CancellationException unwrapping) ---
    val userProfileState: StateFlow<CloudUiState<UserProfileDoc?>> = firestoreRepo.observeProfile()
        .map<UserProfileDoc?, CloudUiState<UserProfileDoc?>> { CloudUiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(CloudUiState.Error((fsErr ?: error).message ?: "Unable to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val cloudHistoryState: StateFlow<CloudUiState<List<CompetitionHistoryDoc>>> = firestoreRepo.observeHistory()
        .map<List<CompetitionHistoryDoc>, CloudUiState<List<CompetitionHistoryDoc>>> { CloudUiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(CloudUiState.Error((fsErr ?: error).message ?: "Unable to sync history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val managedCompetitionsState: StateFlow<CloudUiState<List<ManagedCompetitionDoc>>> =
        firestoreRepo.observeManagedCompetitions()
            .map<List<ManagedCompetitionDoc>, CloudUiState<List<ManagedCompetitionDoc>>> { CloudUiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(CloudUiState.Error((fsErr ?: error).message ?: "Unable to sync competitions"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val leaderboardState: StateFlow<CloudUiState<List<LeaderboardEntryDoc>>> =
        firestoreRepo.observeLeaderboard()
            .map<List<LeaderboardEntryDoc>, CloudUiState<List<LeaderboardEntryDoc>>> { CloudUiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(CloudUiState.Error((fsErr ?: error).message ?: "Unable to load leaderboard"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    // --- QUIZ CONFIG, GENERATION, LIVE ARENA & RESULTS ---
    private val _draftConfig = MutableStateFlow(QuizConfig())
    val draftConfig: StateFlow<QuizConfig> = _draftConfig.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private val _liveQuiz = MutableStateFlow(LiveQuizState())
    val liveQuiz: StateFlow<LiveQuizState> = _liveQuiz.asStateFlow()

    private val _latestResult = MutableStateFlow<QuizResultSummary?>(null)
    val latestResult: StateFlow<QuizResultSummary?> = _latestResult.asStateFlow()

    private val _bannerMessage = MutableStateFlow<QuizArenaBannerMessage?>(null)
    val bannerMessage: StateFlow<QuizArenaBannerMessage?> = _bannerMessage.asStateFlow()

    private val _duplicateQuestionIds = MutableStateFlow<Set<String>>(emptySet())
    val duplicateQuestionIds: StateFlow<Set<String>> = _duplicateQuestionIds.asStateFlow()

    private val _lifelineUsageState = MutableStateFlow(LifelineUsageState())
    val lifelineUsageState: StateFlow<LifelineUsageState> = _lifelineUsageState.asStateFlow()

    val timerSnapshot: StateFlow<TimerSnapshot> = countdownTimer.state

    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            seedBuiltInBankIfNeeded()
            syncInitialUserProfile()
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.sfxEnabled = s.sfxEnabled
                if (!s.bgMusicEnabled) {
                    soundEngine.setAmbientMusicActive(false)
                }
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    private suspend fun seedBuiltInBankIfNeeded() = withContext(Dispatchers.IO) {
        localRepo.seedInitialDataIfNeeded()
    }

    private suspend fun syncInitialUserProfile() {
        val currentSettings = settings.value
        val resolvedName = displayName.ifBlank {
            Firebase.auth.currentUser?.displayName ?: "Competitor"
        }
        firestoreRepo.ensureUserProfile(
            displayName = resolvedName,
            role = currentSettings.role.name,
            uiLanguage = currentSettings.uiLanguage,
            questionLanguage = currentSettings.questionLanguage
        )
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(text: String, isError: Boolean = false) {
        _bannerMessage.value = QuizArenaBannerMessage(text, isError)
    }

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // --- SETTINGS UPDATES ---
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { settingsStore.setDarkTheme(enabled) }
    fun setSfxEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setSfxEnabled(enabled) }
    fun setBgMusicEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setBgMusicEnabled(enabled)
        if (_screenStack.value.lastOrNull() == AppScreen.QUIZ_ARENA) {
            soundEngine.setAmbientMusicActive(enabled)
        }
    }
    fun setAutoCloudSync(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoCloudSync(enabled) }

    fun setUiLanguage(code: String) = viewModelScope.launch {
        settingsStore.setUiLanguage(code)
        firestoreRepo.ensureUserProfile(displayName, settings.value.role.name, code, settings.value.questionLanguage)
    }

    fun setQuestionLanguage(code: String) = viewModelScope.launch {
        settingsStore.setQuestionLanguage(code)
        _draftConfig.update { it.copy(questionLanguage = code) }
        firestoreRepo.ensureUserProfile(displayName, settings.value.role.name, settings.value.uiLanguage, code)
    }

    fun setUserRole(role: UserRole) = viewModelScope.launch {
        settingsStore.setRole(role)
        firestoreRepo.ensureUserProfile(displayName, role.name, settings.value.uiLanguage, settings.value.questionLanguage)
    }

    // --- TOPIC & CONFIG SELECTION ---
    fun selectTopicForConfig(topic: TopicItem) {
        _draftConfig.update {
            it.copy(
                topic = topic.nameEn,
                category = topic.categoryNameEn,
                competitionName = "${topic.nameEn} Championship",
                questionLanguage = settings.value.questionLanguage
            )
        }
        _generationState.value = GenerationState.Idle
        navigateTo(AppScreen.QUIZ_CONFIG)
    }

    fun selectCustomTopicForConfig(customTopic: String) {
        val clean = customTopic.trim()
        if (clean.isEmpty()) return
        val lang = settings.value.questionLanguage
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.addCustomTopic(name = clean, languageCode = lang)
        }
        _draftConfig.update {
            it.copy(
                topic = clean,
                category = "Custom Topics",
                competitionName = "$clean Championship",
                questionLanguage = lang
            )
        }
        _generationState.value = GenerationState.Idle
        navigateTo(AppScreen.QUIZ_CONFIG)
    }

    fun selectModeQuickLaunch(mode: QuizMode) {
        val defaultTime = when (mode) {
            QuizMode.RAPID_FIRE -> 12
            QuizMode.PRACTICE -> 60
            else -> 30
        }
        val defaultParticipants = when (mode) {
            QuizMode.TEAM_COMPETITION -> listOf("Team Alpha", "Team Beta", "Team Gamma")
            QuizMode.MULTIPLAYER -> listOf("Player 1", "Player 2")
            QuizMode.HOST_MODE -> listOf("Team 1", "Team 2")
            else -> listOf(displayName.ifBlank { "Player 1" })
        }
        _draftConfig.update {
            it.copy(
                mode = mode,
                timePerQuestionSec = defaultTime,
                participants = defaultParticipants,
                buzzerEnabled = mode in listOf(QuizMode.HOST_MODE, QuizMode.TEAM_COMPETITION, QuizMode.MULTIPLAYER),
                lifelinesEnabled = mode != QuizMode.RAPID_FIRE,
                questionLanguage = settings.value.questionLanguage
            )
        }
        navigateTo(AppScreen.QUIZ_CONFIG)
    }

    fun updateDraftConfig(transform: (QuizConfig) -> QuizConfig) {
        _draftConfig.update(transform)
    }

    fun resetGenerationState() {
        generationJob?.cancel()
        _generationState.value = GenerationState.Idle
    }

    // --- DOWNLOAD OFFLINE PACK FOR ANY TOPIC (60+ VERIFIED QUESTIONS) ---
    fun downloadOfflineTopicPack(topicName: String, categoryName: String, targetCount: Int = 60) {
        val lang = settings.value.questionLanguage
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            try {
                val existing = withContext(Dispatchers.IO) {
                    questionDao.getByTopicAndLanguage(topicName, lang).map { it.toDomain() }
                }
                val needed = (targetCount - existing.size).coerceAtLeast(0)
                if (needed == 0) {
                    savePackMetadata(topicName, categoryName, lang, existing.size)
                    showMessage("Offline pack for \"$topicName\" is already ready (${existing.size} verified questions).")
                    return@launch
                }
                if (!isOnline()) {
                    _generationState.value = GenerationState.Error(
                        "Internet connection is required to generate and download a new 60-question pack for \"$topicName\"."
                    )
                    return@launch
                }
                _generationState.value = GenerationState.Generating(topicName, existing.size, targetCount, "Connecting to QuizArena AI Engine...")
                val generated = aiEngine.generateQuestionsForTopic(
                    topic = topicName,
                    category = categoryName,
                    difficulty = DifficultyLevel.MIXED,
                    languageCode = lang,
                    neededCount = needed,
                    existingStems = existing.map { it.questionText }
                ) { done, _, status ->
                    _generationState.value = GenerationState.Generating(topicName, existing.size + done, targetCount, status)
                }
                persistQuestionsLocally(generated)
                val finalTotal = withContext(Dispatchers.IO) {
                    questionDao.getByTopicAndLanguage(topicName, lang).size
                }
                savePackMetadata(topicName, categoryName, lang, finalTotal)
                _generationState.value = GenerationState.Idle
                showMessage("Saved $finalTotal verified offline questions for \"$topicName\"!")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pack download timed out", e)
                _generationState.value = GenerationState.Error("AI generation timed out. Partial verified questions were saved locally.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pack download failed", e)
                _generationState.value = GenerationState.Error(e.localizedMessage ?: "Failed to generate offline pack.")
            }
        }
    }

    // --- LAUNCH COMPETITION (AUTO-RETRIEVE OR AI-GENERATE 60+ VERIFIED QUESTIONS) ---
    fun launchConfiguredQuiz(allowPartialOffline: Boolean = false) {
        val config = _draftConfig.value
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            try {
                val target = config.questionCount.coerceIn(10, 200)
                val localPool = withContext(Dispatchers.IO) {
                    if (config.useCustomBankOnly || config.mode == QuizMode.CUSTOM_QUIZ) {
                        val custom = questionDao.getByOrigin(QuestionOrigin.CUSTOM.name) +
                            questionDao.getByOrigin(QuestionOrigin.IMPORTED.name)
                        if (custom.isNotEmpty()) custom.map { it.toDomain() }
                        else questionDao.getByTopicAndLanguage(config.topic, config.questionLanguage).map { it.toDomain() }
                    } else {
                        questionDao.getByTopicAndLanguage(config.topic, config.questionLanguage).map { it.toDomain() }
                    }
                }

                var combined = localPool.toMutableList()
                val shortfall = target - combined.size

                if (shortfall > 0 && !allowPartialOffline && !config.useCustomBankOnly) {
                    if (!isOnline()) {
                        _generationState.value = GenerationState.InsufficientOffline(
                            topic = config.topic,
                            availableCount = combined.size,
                            requestedCount = target,
                            reason = "You are offline. Only ${combined.size} verified questions exist locally for \"${config.topic}\" (${config.questionLanguage.uppercase()})."
                        )
                        return@launch
                    }

                    _generationState.value = GenerationState.Generating(
                        topic = config.topic,
                        generatedSoFar = combined.size,
                        targetCount = target,
                        statusText = "Preparing verified ${config.topic} competition set..."
                    )

                    val generated = aiEngine.generateQuestionsForTopic(
                        topic = config.topic,
                        category = config.category,
                        difficulty = config.difficulty,
                        languageCode = config.questionLanguage,
                        neededCount = shortfall,
                        existingStems = combined.map { it.questionText }
                    ) { done, _, status ->
                        _generationState.value = GenerationState.Generating(
                            topic = config.topic,
                            generatedSoFar = (combined.size + done).coerceAtMost(target),
                            targetCount = target,
                            statusText = status
                        )
                    }

                    persistQuestionsLocally(generated)
                    combined.addAll(generated)
                    savePackMetadata(config.topic, config.category, config.questionLanguage, combined.size)
                }

                val validatedSet = QuestionValidator.prepareCompetitionSet(
                    candidates = combined,
                    difficulty = config.difficulty,
                    targetCount = target
                )

                if (validatedSet.isEmpty()) {
                    _generationState.value = GenerationState.InsufficientOffline(
                        topic = config.topic,
                        availableCount = 0,
                        requestedCount = target,
                        reason = "No verified questions are available locally for \"${config.topic}\". Connect to the internet to generate a verified 60+ question set."
                    )
                    return@launch
                }

                if (validatedSet.size < target && !allowPartialOffline) {
                    _generationState.value = GenerationState.InsufficientOffline(
                        topic = config.topic,
                        availableCount = validatedSet.size,
                        requestedCount = target,
                        reason = "Verified ${validatedSet.size} unique questions out of $target requested. You can launch with these verified questions or retry generation."
                    )
                    return@launch
                }

                _generationState.value = GenerationState.Idle
                startLiveCompetition(config.copy(questionCount = validatedSet.size), validatedSet)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI quiz generation timed out", e)
                _generationState.value = GenerationState.Error(
                    "Question generation timed out before completing all questions. Any verified questions already received were saved locally—tap Retry to finish."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch quiz", e)
                _generationState.value = GenerationState.Error(
                    e.localizedMessage ?: "Unable to prepare verified question set."
                )
            }
        }
    }

    private suspend fun persistQuestionsLocally(items: List<QuestionItem>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val entities = items.map { q ->
            QuestionEntity(
                id = q.id,
                topic = q.topic,
                subtopic = q.subtopic,
                category = q.category,
                language = q.language,
                difficulty = q.difficulty.code,
                questionText = q.questionText,
                optionA = q.optionA,
                optionB = q.optionB,
                optionC = q.optionC,
                optionD = q.optionD,
                correctIndex = q.correctIndex,
                explanation = q.explanation,
                sourceReference = q.sourceReference,
                verificationStatus = q.verificationStatus.name,
                origin = q.origin.name,
                normalizedHash = QuestionValidator.computeHash(q.questionText, q.language),
                createdAtMillis = q.createdAtMillis
            )
        }
        localRepo.insertQuestions(entities)
    }

    private suspend fun savePackMetadata(topic: String, category: String, lang: String, count: Int) =
        withContext(Dispatchers.IO) {
            downloadedPackDao.upsert(
                DownloadedPackEntity(
                    packKey = "${topic.lowercase()}|${lang.lowercase()}",
                    topic = topic,
                    category = category,
                    language = lang,
                    questionCount = count,
                    downloadedAtMillis = System.currentTimeMillis()
                )
            )
        }

    // --- LIVE COMPETITION STATE MACHINE ---

    private fun startLiveCompetition(config: QuizConfig, questions: List<QuestionItem>) {
        val roster = config.participants.ifEmpty { listOf(displayName.ifBlank { "Player 1" }) }
        val initialLifelines = lifelineEngine.createInitialState(
            enabled = config.lifelinesEnabled,
            configuredLimits = config.lifelineLimits
        )
        _lifelineUsageState.value = initialLifelines
        _liveQuiz.value = LiveQuizState(
            config = config.copy(participants = roster),
            questions = questions,
            currentIndex = 0,
            remainingLifelines = initialLifelines.remainingCounts,
            timeRemainingSec = config.timePerQuestionSec,
            participantScores = roster.associateWith { 0 },
            hostAnswerHidden = config.mode == QuizMode.HOST_MODE
        )
        navigateTo(AppScreen.QUIZ_ARENA)
        soundEngine.setAmbientMusicActive(settings.value.bgMusicEnabled)
        startTimer(resetDuration = true)
        persistActiveSessionAsync()
    }

    fun selectOption(optionIdx: Int) {
        val state = _liveQuiz.value
        if (state.answerRevealed || state.lockedOption != null) return
        if (optionIdx in state.eliminatedOptions || optionIdx == state.wrongFirstAttemptOption) return
        soundEngine.playOptionSelect()
        _liveQuiz.update { it.copy(selectedOption = optionIdx) }
    }

    fun lockSelectedAnswer() {
        val state = _liveQuiz.value
        val chosen = state.selectedOption ?: return
        val question = state.currentQuestion ?: return
        if (state.answerRevealed || state.lockedOption != null) return

        soundEngine.playLockAnswer()

        // Double Chance lifeline evaluation via LifelineEngine
        val dcResolution = lifelineEngine.evaluateDoubleChanceOnLock(
            state = _lifelineUsageState.value,
            chosenOption = chosen,
            correctIndex = question.correctIndex
        )
        _lifelineUsageState.value = dcResolution.updatedState
        if (dcResolution.recoveredSecondAttempt) {
            soundEngine.playIncorrect()
            _liveQuiz.update {
                it.copy(
                    selectedOption = null,
                    wrongFirstAttemptOption = dcResolution.updatedState.wrongFirstAttemptOption,
                    doubleChanceArmed = false
                )
            }
            showMessage("Double Chance used! That option was wrong—pick your second choice.")
            return
        }

        // In Host Mode with hidden reveal, lock without immediately exposing answer until Quizmaster reveals
        if (state.config.mode == QuizMode.HOST_MODE && state.hostAnswerHidden) {
            stopTimer()
            _liveQuiz.update { it.copy(lockedOption = chosen) }
            return
        }

        finalizeLockedAnswer(chosen)
    }

    fun hostRevealLockedAnswer() {
        val state = _liveQuiz.value
        if (state.answerRevealed) return
        val chosen = state.lockedOption ?: state.selectedOption
        if (chosen != null) {
            finalizeLockedAnswer(chosen)
        } else {
            // Host reveals correct answer without a chosen option (treated as skipped)
            stopTimer()
            val q = state.currentQuestion ?: return
            val record = AnswerRecord(
                questionIndex = state.currentIndex,
                question = q,
                selectedOption = null,
                isCorrect = false,
                isSkipped = true,
                pointsDelta = 0,
                timeSpentSec = (state.config.timePerQuestionSec - state.timeRemainingSec).coerceAtLeast(1),
                answeredByParticipant = state.activeParticipantName
            )
            _liveQuiz.update {
                it.copy(
                    answerRevealed = true,
                    records = it.records + record
                )
            }
            persistActiveSessionAsync()
        }
    }

    private fun finalizeLockedAnswer(chosen: Int) {
        stopTimer()
        val state = _liveQuiz.value
        val question = state.currentQuestion ?: return
        val isCorrect = chosen == question.correctIndex
        val delta = when {
            isCorrect -> state.config.marksCorrect
            state.config.negativeMarkingEnabled -> -state.config.marksIncorrect
            else -> 0
        }
        val activePlayer = state.buzzerWinner ?: state.activeParticipantName
        val updatedRosterScores = state.participantScores.toMutableMap().apply {
            this[activePlayer] = (this[activePlayer] ?: 0) + delta
        }
        val spent = (state.config.timePerQuestionSec - state.timeRemainingSec).coerceAtLeast(1)
        val record = AnswerRecord(
            questionIndex = state.currentIndex,
            question = question,
            selectedOption = chosen,
            isCorrect = isCorrect,
            isSkipped = false,
            pointsDelta = delta,
            timeSpentSec = spent,
            answeredByParticipant = activePlayer
        )

        if (isCorrect) soundEngine.playCorrect() else soundEngine.playIncorrect()

        _liveQuiz.update {
            it.copy(
                lockedOption = chosen,
                answerRevealed = true,
                score = it.score + delta,
                participantScores = updatedRosterScores,
                totalTimeSpentSec = it.totalTimeSpentSec + spent,
                records = it.records + record
            )
        }
        persistActiveSessionAsync()
    }

    fun nextQuestion() {
        val state = _liveQuiz.value
        if (!state.answerRevealed && state.lockedOption == null && state.config.mode != QuizMode.PRACTICE) return

        val nextIdx = state.currentIndex + 1
        if (nextIdx >= state.questions.size) {
            finishCompetition()
            return
        }

        val nextParticipant = if (state.config.participants.size > 1) {
            (state.activeParticipantIndex + 1) % state.config.participants.size
        } else 0

        _lifelineUsageState.update { it.resetForNextQuestion() }
        _liveQuiz.update {
            it.copy(
                currentIndex = nextIdx,
                selectedOption = null,
                lockedOption = null,
                answerRevealed = false,
                eliminatedOptions = emptySet(),
                wrongFirstAttemptOption = null,
                doubleChanceArmed = false,
                timeRemainingSec = it.config.timePerQuestionSec,
                timerPaused = false,
                activeParticipantIndex = nextParticipant,
                buzzerWinner = null,
                audiencePoll = AudiencePollSession(),
                askExpert = AskExpertSession(),
                hostAnswerHidden = it.config.mode == QuizMode.HOST_MODE
            )
        }
        startTimer(resetDuration = true)
        persistActiveSessionAsync()
    }

    // --- LIFELINES (ALL 7 MANAGED BY LifelineEngine WITH USAGE LIMITS) ---

    fun useLifeline(type: LifelineType) {
        val state = _liveQuiz.value
        val q = state.currentQuestion
        val result = lifelineEngine.activate(
            state = _lifelineUsageState.value,
            type = type,
            currentQuestion = q,
            isLockedOrRevealed = state.answerRevealed || state.lockedOption != null
        )

        when (result) {
            is LifelineActivationResult.Rejected -> {
                val msg = when (result.reason) {
                    LifelineRejectionReason.USAGE_LIMIT_EXHAUSTED -> "${type.title} limit exhausted for this competition."
                    LifelineRejectionReason.ALREADY_USED_ON_QUESTION -> "${type.title} has already been used on this question."
                    LifelineRejectionReason.LIFELINES_DISABLED -> "Lifelines are disabled for this mode."
                    else -> null
                }
                if (msg != null) showMessage(msg, isError = true)
            }

            is LifelineActivationResult.Activated -> {
                soundEngine.playLifeline()
                val nextLifelineState = result.updatedState
                _lifelineUsageState.value = nextLifelineState

                when (val effect = result.effect) {
                    is LifelineEffect.EliminateOptions -> {
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                eliminatedOptions = nextLifelineState.eliminatedOptions,
                                selectedOption = if (it.selectedOption in nextLifelineState.eliminatedOptions) null else it.selectedOption
                            )
                        }
                    }

                    is LifelineEffect.OpenAudiencePoll -> {
                        countdownTimer.pause()
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                timerPaused = true,
                                audiencePoll = nextLifelineState.audiencePoll
                            )
                        }
                    }

                    is LifelineEffect.OpenAskExpert -> {
                        countdownTimer.pause()
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                timerPaused = true,
                                askExpert = nextLifelineState.askExpert
                            )
                        }
                    }

                    is LifelineEffect.SkipCurrentQuestion -> {
                        countdownTimer.stop()
                        val question = q ?: return
                        val record = AnswerRecord(
                            questionIndex = state.currentIndex,
                            question = question,
                            selectedOption = null,
                            isCorrect = false,
                            isSkipped = true,
                            pointsDelta = 0,
                            timeSpentSec = (state.config.timePerQuestionSec - state.timeRemainingSec).coerceAtLeast(1),
                            answeredByParticipant = state.activeParticipantName
                        )
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                records = it.records + record,
                                answerRevealed = true
                            )
                        }
                        nextQuestion()
                    }

                    is LifelineEffect.RequestQuestionReplacement -> {
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                replacingQuestion = true
                            )
                        }
                        replaceCurrentQuestion()
                    }

                    is LifelineEffect.AddExtraTime -> {
                        countdownTimer.addBonusSeconds(effect.bonusSeconds)
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                timeRemainingSec = it.timeRemainingSec + effect.bonusSeconds
                            )
                        }
                        showMessage("+${effect.bonusSeconds} seconds added to countdown timer!")
                    }

                    is LifelineEffect.ArmDoubleChance -> {
                        _liveQuiz.update {
                            it.copy(
                                remainingLifelines = nextLifelineState.remainingCounts,
                                doubleChanceArmed = true
                            )
                        }
                        showMessage("Double Chance armed! You get a second try if your first lock is wrong.")
                    }
                }
            }
        }
    }

    fun recordAudienceVote(optionIdx: Int) {
        val updated = lifelineEngine.recordAudienceVote(_lifelineUsageState.value, optionIdx)
        _lifelineUsageState.value = updated
        _liveQuiz.update { it.copy(audiencePoll = updated.audiencePoll) }
    }

    fun closeAudiencePoll() {
        val updated = lifelineEngine.finalizeAudiencePoll(_lifelineUsageState.value)
        _lifelineUsageState.value = updated
        _liveQuiz.update {
            it.copy(
                audiencePoll = updated.audiencePoll,
                timerPaused = false
            )
        }
        startTimer(resetDuration = false)
    }

    fun submitExpertInput(expertName: String, optionIdx: Int?, note: String) {
        val updated = lifelineEngine.submitExpertAdvice(_lifelineUsageState.value, expertName, optionIdx, note)
        _lifelineUsageState.value = updated
        _liveQuiz.update {
            it.copy(
                askExpert = updated.askExpert,
                timerPaused = false
            )
        }
        startTimer(resetDuration = false)
    }

    private fun replaceCurrentQuestion() {
        viewModelScope.launch {
            val state = _liveQuiz.value
            val usedIds = state.questions.map { it.id }.toSet()
            val usedStems = state.questions.map { it.questionText }
            val localAlt = withContext(Dispatchers.IO) {
                questionDao.getByTopicAndLanguage(state.config.topic, state.config.questionLanguage)
                    .map { it.toDomain() }
                    .firstOrNull { it.id !in usedIds }
            }
            val replacement = localAlt ?: if (isOnline()) {
                try {
                    aiEngine.generateReplacementQuestion(
                        topic = state.config.topic,
                        category = state.config.category,
                        difficulty = state.currentQuestion?.difficulty ?: DifficultyLevel.MEDIUM,
                        languageCode = state.config.questionLanguage,
                        existingStems = usedStems
                    )?.also { persistQuestionsLocally(listOf(it)) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Replacement question failed", e)
                    null
                }
            } else null

            if (replacement != null) {
                val updatedList = state.questions.toMutableList()
                updatedList[state.currentIndex] = QuestionValidator.shuffleOptions(replacement)
                val resetLifelineState = _lifelineUsageState.value.resetForNextQuestion()
                _lifelineUsageState.value = resetLifelineState
                _liveQuiz.update {
                    it.copy(
                        questions = updatedList,
                        selectedOption = null,
                        eliminatedOptions = emptySet(),
                        wrongFirstAttemptOption = null,
                        doubleChanceArmed = false,
                        timeRemainingSec = it.config.timePerQuestionSec,
                        replacingQuestion = false
                    )
                }
                startTimer(resetDuration = true)
                showMessage("Question replaced with a fresh verified MCQ!")
            } else {
                // Refund Replace Question lifeline if no unused replacement exists offline
                val refunded = lifelineEngine.refundUsage(_lifelineUsageState.value, LifelineType.REPLACE_QUESTION)
                _lifelineUsageState.value = refunded
                _liveQuiz.update {
                    it.copy(
                        remainingLifelines = refunded.remainingCounts,
                        replacingQuestion = false
                    )
                }
                showMessage("No unused replacement question available offline. Lifeline refunded.", isError = true)
            }
        }
    }

    // --- TIMER (CompetitionCountdownTimer WITH CALLBACKS), BUZZER, TIE-BREAKER, HOST & FULLSCREEN ---

    private fun startTimer(resetDuration: Boolean = false) {
        val state = _liveQuiz.value
        if (state.config.mode == QuizMode.PRACTICE || state.timerPaused || state.answerRevealed) return

        val callbacks = TimerCallbacks(
            onTick = { remaining, isWarning, isUrgent ->
                if (isUrgent) soundEngine.playTimerTick(urgent = true)
                else if (isWarning) soundEngine.playTimerTick(urgent = false)
                _liveQuiz.update { it.copy(timeRemainingSec = remaining) }
            },
            onExpire = { action ->
                _liveQuiz.update { it.copy(timeRemainingSec = 0) }
                handleTimerExpiration(action)
            }
        )

        val expirationProvider = {
            val cur = _liveQuiz.value
            TimeoutPolicy.resolveExpirationAction(
                selectedOption = cur.selectedOption,
                negativeMarkingEnabled = cur.config.negativeMarkingEnabled,
                penaltyMarks = cur.config.marksIncorrect
            )
        }

        val duration = if (resetDuration) state.config.timePerQuestionSec else state.timeRemainingSec.coerceAtLeast(1)
        countdownTimer.start(
            durationSeconds = duration,
            callbacks = callbacks,
            expirationActionProvider = expirationProvider
        )
    }

    private fun stopTimer() {
        countdownTimer.stop()
    }

    private fun handleTimerExpiration(action: TimerExpirationAction) {
        val state = _liveQuiz.value
        if (state.answerRevealed) return

        when (action) {
            is TimerExpirationAction.AutoSubmitSelected -> {
                showMessage("Time expired — auto-submitting your selected answer!")
                finalizeLockedAnswer(action.selectedOptionIndex)
            }

            is TimerExpirationAction.ApplyTimeoutPenalty -> {
                soundEngine.playIncorrect()
                val q = state.currentQuestion ?: return
                val penaltyDelta = -action.penaltyPoints
                val activePlayer = state.buzzerWinner ?: state.activeParticipantName
                val updatedRosterScores = state.participantScores.toMutableMap().apply {
                    this[activePlayer] = (this[activePlayer] ?: 0) + penaltyDelta
                }
                val record = AnswerRecord(
                    questionIndex = state.currentIndex,
                    question = q,
                    selectedOption = null,
                    isCorrect = false,
                    isSkipped = true,
                    pointsDelta = penaltyDelta,
                    timeSpentSec = state.config.timePerQuestionSec,
                    answeredByParticipant = activePlayer
                )
                _liveQuiz.update {
                    it.copy(
                        answerRevealed = true,
                        score = it.score + penaltyDelta,
                        participantScores = updatedRosterScores,
                        totalTimeSpentSec = it.totalTimeSpentSec + it.config.timePerQuestionSec,
                        records = it.records + record
                    )
                }
                showMessage("Time's up! Timeout penalty of $penaltyDelta applied.", isError = true)
                persistActiveSessionAsync()
            }

            is TimerExpirationAction.MarkTimedOutSkipped -> {
                soundEngine.playIncorrect()
                val q = state.currentQuestion ?: return
                val record = AnswerRecord(
                    questionIndex = state.currentIndex,
                    question = q,
                    selectedOption = null,
                    isCorrect = false,
                    isSkipped = true,
                    pointsDelta = 0,
                    timeSpentSec = state.config.timePerQuestionSec,
                    answeredByParticipant = state.activeParticipantName
                )
                _liveQuiz.update {
                    it.copy(
                        answerRevealed = true,
                        totalTimeSpentSec = it.totalTimeSpentSec + it.config.timePerQuestionSec,
                        records = it.records + record
                    )
                }
                showMessage("Time's up! Question marked as timed out.")
                persistActiveSessionAsync()
            }
        }
    }

    fun toggleTimerPause() {
        val paused = !_liveQuiz.value.timerPaused
        _liveQuiz.update { it.copy(timerPaused = paused) }
        if (paused) countdownTimer.pause() else startTimer(resetDuration = false)
    }

    fun toggleFullScreenMode() {
        _liveQuiz.update { it.copy(fullScreenMode = !it.fullScreenMode) }
    }

    fun triggerBuzzer(participantName: String) {
        soundEngine.playOptionSelect()
        _liveQuiz.update { it.copy(buzzerWinner = participantName) }
    }

    fun adjustParticipantScore(participantName: String, delta: Int) {
        _liveQuiz.update { st ->
            val map = st.participantScores.toMutableMap()
            map[participantName] = (map[participantName] ?: 0) + delta
            st.copy(participantScores = map)
        }
    }

    fun toggleTieBreakerMode() {
        _liveQuiz.update { it.copy(tieBreakerActive = !it.tieBreakerActive) }
        if (_liveQuiz.value.tieBreakerActive) {
            showMessage("Tie-Breaker Sudden Death active! First correct buzz takes the lead.")
        }
    }

    // --- FINISH COMPETITION & SAVE LOCAL + CLOUD ---

    fun finishCompetition() {
        stopTimer()
        soundEngine.setAmbientMusicActive(false)
        soundEngine.playCelebration()

        val state = _liveQuiz.value
        val total = state.questions.size.coerceAtLeast(1)
        val correct = state.correctCount
        val incorrect = state.incorrectCount
        val skipped = (total - correct - incorrect).coerceAtLeast(0)
        val attempted = correct + incorrect
        val accuracy = if (attempted > 0) (correct * 100.0) / attempted else 0.0
        val rank = KbcRewardLadder.rankForAccuracy(accuracy, state.score)
        val attemptId = "att_${System.currentTimeMillis()}"

        val summary = QuizResultSummary(
            attemptId = attemptId,
            competitionName = state.config.competitionName,
            topic = state.config.topic,
            mode = state.config.mode,
            difficulty = state.config.difficulty,
            language = state.config.questionLanguage,
            totalQuestions = total,
            attemptedCount = attempted,
            correctCount = correct,
            incorrectCount = incorrect,
            skippedCount = skipped,
            score = state.score,
            accuracyPercent = accuracy,
            timeTakenSeconds = state.totalTimeSpentSec,
            rankLabel = rank,
            participantScores = state.participantScores,
            records = state.records
        )

        _latestResult.value = summary
        _liveQuiz.update { it.copy(finished = true) }
        navigateTo(AppScreen.RESULTS)

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                savedSessionDao.clearActiveSession()
                localHistoryDao.upsert(
                    LocalHistoryEntity(
                        attemptId = attemptId,
                        competitionName = summary.competitionName,
                        topic = summary.topic,
                        mode = summary.mode.name,
                        difficulty = summary.difficulty.code,
                        language = summary.language,
                        totalQuestions = summary.totalQuestions,
                        attemptedCount = summary.attemptedCount,
                        correctCount = summary.correctCount,
                        incorrectCount = summary.incorrectCount,
                        skippedCount = summary.skippedCount,
                        score = summary.score,
                        accuracyPercent = summary.accuracyPercent,
                        timeTakenSeconds = summary.timeTakenSeconds,
                        rankLabel = summary.rankLabel,
                        detailsJson = "",
                        syncedToCloud = false,
                        createdAtMillis = summary.timestampMillis
                    )
                )
            }
            if (settings.value.autoCloudSync) {
                val res = firestoreRepo.saveHistory(summary)
                if (res.isSuccess) {
                    withContext(Dispatchers.IO) { localHistoryDao.markSynced(attemptId) }
                }
                firestoreRepo.updateProfileStats(scoreDelta = summary.score, newScore = summary.score)
                firestoreRepo.publishLeaderboardScore(
                    displayName = displayName.ifBlank { "Competitor" },
                    summary = summary
                )
            }
        }
    }

    // --- AUTO-SAVE & RESUME INTERRUPTED QUIZ ---

    private fun persistActiveSessionAsync() {
        val st = _liveQuiz.value
        if (st.questions.isEmpty() || st.finished) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = JSONObject().apply {
                    put("competitionName", st.config.competitionName)
                    put("topic", st.config.topic)
                    put("category", st.config.category)
                    put("mode", st.config.mode.name)
                    put("difficulty", st.config.difficulty.code)
                    put("language", st.config.questionLanguage)
                    put("timePerQuestionSec", st.config.timePerQuestionSec)
                    put("marksCorrect", st.config.marksCorrect)
                    put("marksIncorrect", st.config.marksIncorrect)
                    put("negativeMarkingEnabled", st.config.negativeMarkingEnabled)
                    put("lifelinesEnabled", st.config.lifelinesEnabled)
                    put("currentIndex", st.currentIndex)
                    put("score", st.score)
                    put("totalTimeSpentSec", st.totalTimeSpentSec)
                    put("questionIds", JSONArray(st.questions.map { it.id }))
                }
                savedSessionDao.saveSession(
                    SavedSessionEntity(
                        sessionId = "active_session",
                        competitionName = st.config.competitionName,
                        topic = st.config.topic,
                        mode = st.config.mode.name,
                        currentIndex = st.currentIndex,
                        totalQuestions = st.questions.size,
                        score = st.score,
                        payloadJson = json.toString(),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to auto-save quiz session: ${e.message}")
            }
        }
    }

    fun resumeInterruptedQuiz() {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { savedSessionDao.getActiveSession() } ?: return@launch
            try {
                val obj = JSONObject(saved.payloadJson)
                val idsArr = obj.optJSONArray("questionIds") ?: return@launch
                val ids = (0 until idsArr.length()).map { idsArr.getString(it) }
                val allMap = withContext(Dispatchers.IO) {
                    questionDao.getAllSnapshot().associate { it.id to it.toDomain() }
                }
                val restoredQuestions = ids.mapNotNull { allMap[it] }
                if (restoredQuestions.isEmpty()) {
                    showMessage("Saved quiz questions were removed from local bank.", isError = true)
                    return@launch
                }
                val restoredConfig = QuizConfig(
                    competitionName = obj.optString("competitionName", saved.competitionName),
                    topic = obj.optString("topic", saved.topic),
                    category = obj.optString("category", "General Knowledge"),
                    mode = QuizMode.fromName(obj.optString("mode")),
                    difficulty = DifficultyLevel.fromCode(obj.optString("difficulty")),
                    questionCount = restoredQuestions.size,
                    timePerQuestionSec = obj.optInt("timePerQuestionSec", 30),
                    marksCorrect = obj.optInt("marksCorrect", 10),
                    marksIncorrect = obj.optInt("marksIncorrect", 2),
                    negativeMarkingEnabled = obj.optBoolean("negativeMarkingEnabled", false),
                    questionLanguage = obj.optString("language", "en"),
                    lifelinesEnabled = obj.optBoolean("lifelinesEnabled", true),
                    participants = listOf(displayName.ifBlank { "Player 1" })
                )
                val resumeIdx = obj.optInt("currentIndex", 0).coerceIn(0, restoredQuestions.lastIndex)
                val restoredLifelines = lifelineEngine.createInitialState(
                    enabled = restoredConfig.lifelinesEnabled,
                    configuredLimits = restoredConfig.lifelineLimits
                )
                _lifelineUsageState.value = restoredLifelines
                _liveQuiz.value = LiveQuizState(
                    config = restoredConfig,
                    questions = restoredQuestions,
                    currentIndex = resumeIdx,
                    score = obj.optInt("score", 0),
                    totalTimeSpentSec = obj.optInt("totalTimeSpentSec", 0),
                    timeRemainingSec = restoredConfig.timePerQuestionSec,
                    remainingLifelines = restoredLifelines.remainingCounts,
                    participantScores = mapOf(displayName.ifBlank { "Player 1" } to obj.optInt("score", 0))
                )
                navigateTo(AppScreen.QUIZ_ARENA)
                soundEngine.setAmbientMusicActive(settings.value.bgMusicEnabled)
                startTimer(resetDuration = true)
            } catch (e: Exception) {
                showMessage("Could not resume interrupted quiz: ${e.message}", isError = true)
            }
        }
    }

    fun discardInterruptedQuiz() {
        viewModelScope.launch(Dispatchers.IO) { savedSessionDao.clearActiveSession() }
    }

    // --- QUESTION BANK MANAGEMENT ---

    fun upsertQuestion(q: QuestionItem) {
        viewModelScope.launch {
            val clean = if (q.id.isBlank()) q.copy(id = "custom_${UUID.randomUUID().toString().replace("-", "").take(14)}") else q
            withContext(Dispatchers.IO) {
                localRepo.upsertQuestion(
                    QuestionEntity(
                        id = clean.id,
                        topic = clean.topic,
                        subtopic = clean.subtopic,
                        category = clean.category,
                        language = clean.language,
                        difficulty = clean.difficulty.code,
                        questionText = clean.questionText,
                        optionA = clean.optionA,
                        optionB = clean.optionB,
                        optionC = clean.optionC,
                        optionD = clean.optionD,
                        correctIndex = clean.correctIndex.coerceIn(0, 3),
                        explanation = clean.explanation,
                        sourceReference = clean.sourceReference,
                        verificationStatus = clean.verificationStatus.name,
                        origin = clean.origin.name,
                        normalizedHash = QuestionValidator.computeHash(clean.questionText, clean.language),
                        createdAtMillis = clean.createdAtMillis
                    )
                )
            }
            if (settings.value.autoCloudSync) {
                firestoreRepo.saveCloudQuestion(clean)
            }
            showMessage("Question saved to Question Bank.")
        }
    }

    fun deleteQuestion(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { questionDao.deleteById(id) }
            if (settings.value.autoCloudSync) {
                firestoreRepo.deleteCloudQuestion(id)
            }
            showMessage("Question deleted.")
        }
    }

    fun updateQuestionStatus(id: String, status: VerificationStatus) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { questionDao.updateStatus(id, status.name) }
            localQuestions.value.firstOrNull { it.id == id }?.let { q ->
                if (settings.value.autoCloudSync) {
                    firestoreRepo.saveCloudQuestion(q.copy(verificationStatus = status))
                }
            }
            showMessage("Question marked as ${status.label}.")
        }
    }

    fun scanForDuplicates() {
        val dupIds = QuestionValidator.findDuplicateIds(localQuestions.value)
        _duplicateQuestionIds.value = dupIds
        if (dupIds.isEmpty()) {
            showMessage("No duplicate or semantically overlapping questions detected!")
        } else {
            showMessage("Detected ${dupIds.size} potential duplicate question(s) highlighted below.", isError = true)
        }
    }

    fun importQuestionsFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = withContext(Dispatchers.IO) {
                    ExportManager.importQuestionsFromUri(appContext, uri)
                }
                if (imported.isEmpty()) {
                    showMessage("No valid MCQs found in the selected file.", isError = true)
                    return@launch
                }
                persistQuestionsLocally(imported)
                if (settings.value.autoCloudSync) {
                    imported.take(30).forEach { firestoreRepo.saveCloudQuestion(it) }
                }
                showMessage("Imported ${imported.size} questions into Question Bank!")
            } catch (e: Exception) {
                showMessage("Import failed: ${e.localizedMessage ?: "Unsupported file"}", isError = true)
            }
        }
    }

    // --- QUIZMASTER COMPETITIONS ---

    fun saveManagedCompetition(doc: ManagedCompetitionDoc) {
        viewModelScope.launch {
            val res = firestoreRepo.saveManagedCompetition(doc)
            if (res.isSuccess) showMessage("Competition \"${doc.name}\" saved.")
            else showMessage(res.exceptionOrNull()?.localizedMessage ?: "Failed to save competition.", isError = true)
        }
    }

    fun deleteManagedCompetition(compId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteManagedCompetition(compId)
            if (res.isSuccess) showMessage("Competition deleted.")
            else showMessage("Could not delete competition.", isError = true)
        }
    }

    fun launchManagedCompetition(comp: ManagedCompetitionDoc) {
        _draftConfig.value = QuizConfig(
            competitionName = comp.name,
            topic = comp.topic,
            category = "Quizmaster Competition",
            mode = QuizMode.fromName(comp.mode),
            difficulty = DifficultyLevel.fromCode(comp.difficulty),
            questionCount = comp.questionCount.toInt().coerceIn(10, 200),
            timePerQuestionSec = comp.timePerQuestionSec.toInt().coerceIn(5, 300),
            marksCorrect = comp.marksCorrect.toInt().coerceAtLeast(1),
            marksIncorrect = comp.marksIncorrect.toInt().coerceAtLeast(0),
            negativeMarkingEnabled = comp.negativeMarkingEnabled,
            questionLanguage = comp.language,
            lifelinesEnabled = comp.lifelinesEnabled,
            participants = comp.participantNames.ifEmpty { listOf("Team Alpha", "Team Beta") },
            buzzerEnabled = true
        )
        launchConfiguredQuiz()
    }

    // --- CLOUD BACKUP & RESTORE ---

    fun syncBackupToCloud() {
        viewModelScope.launch {
            try {
                val customQuestions = localQuestions.value.filter { it.origin != QuestionOrigin.BUILTIN }
                var syncedQ = 0
                for (q in customQuestions.take(100)) {
                    if (firestoreRepo.saveCloudQuestion(q).isSuccess) syncedQ++
                }
                val unsyncedHist = withContext(Dispatchers.IO) {
                    localHistoryDao.getAllSnapshot().filter { !it.syncedToCloud }
                }
                var syncedH = 0
                for (h in unsyncedHist) {
                    val summary = QuizResultSummary(
                        attemptId = h.attemptId,
                        competitionName = h.competitionName,
                        topic = h.topic,
                        mode = QuizMode.fromName(h.mode),
                        difficulty = DifficultyLevel.fromCode(h.difficulty),
                        language = h.language,
                        totalQuestions = h.totalQuestions,
                        attemptedCount = h.attemptedCount,
                        correctCount = h.correctCount,
                        incorrectCount = h.incorrectCount,
                        skippedCount = h.skippedCount,
                        score = h.score,
                        accuracyPercent = h.accuracyPercent,
                        timeTakenSeconds = h.timeTakenSeconds,
                        rankLabel = h.rankLabel,
                        participantScores = emptyMap(),
                        records = emptyList(),
                        timestampMillis = h.createdAtMillis
                    )
                    if (firestoreRepo.saveHistory(summary).isSuccess) {
                        withContext(Dispatchers.IO) { localHistoryDao.markSynced(h.attemptId) }
                        syncedH++
                    }
                }
                showMessage("Cloud backup complete: synced $syncedQ questions & $syncedH history records.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("Cloud sync failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    fun restoreFromCloud() {
        viewModelScope.launch {
            try {
                firestoreRepo.observeCloudQuestions().collect { cloudList ->
                    val mapped = cloudList.map { c ->
                        QuestionItem(
                            id = c.id.ifBlank { "cloud_${UUID.randomUUID().toString().take(12)}" },
                            topic = c.topic,
                            subtopic = c.subtopic,
                            category = c.category,
                            language = c.language,
                            difficulty = DifficultyLevel.fromCode(c.difficulty),
                            questionText = c.questionText,
                            optionA = c.optionA,
                            optionB = c.optionB,
                            optionC = c.optionC,
                            optionD = c.optionD,
                            correctIndex = c.correctIndex.toInt().coerceIn(0, 3),
                            explanation = c.explanation,
                            sourceReference = c.sourceReference,
                            verificationStatus = VerificationStatus.fromName(c.verificationStatus),
                            origin = QuestionOrigin.fromName(c.origin),
                            createdAtMillis = (c.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) * 1000L
                        )
                    }
                    persistQuestionsLocally(mapped)
                    showMessage("Restored ${mapped.size} cloud questions to local offline database.")
                    throw CancellationException("Single restore snapshot completed")
                }
            } catch (_: CancellationException) {
                // Intentional completion after first snapshot
            } catch (e: Exception) {
                showMessage("Restore failed: ${e.localizedMessage}", isError = true)
            }
        }
    }

    // --- EXPORTS ---
    private fun notifyExportOutcome(outcome: com.example.export.ExportOutcome) {
        val loc = if (outcome.savedToDownloads) "Saved to Downloads/GyanKosh: ${outcome.displayName}" else "Export ready: ${outcome.displayName}"
        showMessage(loc)
    }

    fun exportLatestResultPdf() = _latestResult.value?.let {
        try { notifyExportOutcome(ExportManager.exportResultPdf(appContext, it, displayName.ifBlank { "Competitor" })) }
        catch (e: Exception) { showMessage("PDF export failed: ${e.message}", isError = true) }
    }

    fun exportLatestCertificatePdf() = _latestResult.value?.let {
        try { notifyExportOutcome(ExportManager.exportCertificatePdf(appContext, it, displayName.ifBlank { "Competitor" })) }
        catch (e: Exception) { showMessage("Certificate export failed: ${e.message}", isError = true) }
    }

    fun exportLatestResultCsv() = _latestResult.value?.let {
        try { notifyExportOutcome(ExportManager.exportResultCsv(appContext, it)) }
        catch (e: Exception) { showMessage("CSV export failed: ${e.message}", isError = true) }
    }

    fun exportLatestResultExcel() = _latestResult.value?.let {
        try { notifyExportOutcome(ExportManager.exportResultExcel(appContext, it)) }
        catch (e: Exception) { showMessage("Excel export failed: ${e.message}", isError = true) }
    }

    fun exportBankPdf(items: List<QuestionItem>) {
        if (items.isEmpty()) {
            showMessage("No questions available to export.", isError = true)
            return
        }
        try { notifyExportOutcome(ExportManager.exportQuestionBankPdf(appContext, items)) }
        catch (e: Exception) { showMessage("PDF export failed: ${e.message}", isError = true) }
    }

    fun exportBankJson(items: List<QuestionItem>) {
        try { notifyExportOutcome(ExportManager.exportQuestionBankJson(appContext, items)) }
        catch (e: Exception) { showMessage("JSON export failed: ${e.message}", isError = true) }
    }

    fun exportBankCsv(items: List<QuestionItem>) {
        try { notifyExportOutcome(ExportManager.exportQuestionBankCsv(appContext, items)) }
        catch (e: Exception) { showMessage("CSV export failed: ${e.message}", isError = true) }
    }

    fun exportBankExcel(items: List<QuestionItem>) {
        try { notifyExportOutcome(ExportManager.exportQuestionBankExcel(appContext, items)) }
        catch (e: Exception) { showMessage("Excel export failed: ${e.message}", isError = true) }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        generationJob?.cancel()
        soundEngine.release()
    }
}
