package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.Assessment
import com.example.data.model.CatalogConfig
import com.example.data.model.CatalogHierarchy
import com.example.data.model.Chapter
import com.example.data.model.CoAdminAccount
import com.example.data.model.CoAdminSession
import com.example.data.model.CoachingCatalog
import com.example.data.model.CurriculumCatalog
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LiveClass
import com.example.data.model.PersonalNote
import com.example.data.model.QuestionItem
import com.example.data.model.QuizAttempt
import com.example.data.model.ReadingProgress
import com.example.data.model.SavedMaterial
import com.example.data.model.StudyMaterial
import com.example.data.model.StudyTask
import com.example.data.model.Textbook
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.TextbookRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: TextbookRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?
) : ViewModel() {

    val isMainAdmin: Boolean = repository.isCurrentUserBootstrappedAdmin()
    val currentAdminEmail: String = initialEmail?.trim().orEmpty().ifBlank { "Main Admin" }

    private val _coAdminBlocked = MutableStateFlow(false)
    val isCoAdminBlocked: StateFlow<Boolean> = _coAdminBlocked.asStateFlow()

    private val _verifiedCoAdminSession = MutableStateFlow<CoAdminSession?>(null)
    val verifiedCoAdminSession: StateFlow<CoAdminSession?> = _verifiedCoAdminSession.asStateFlow()

    val isEducatorOrAdmin: Boolean get() = isMainAdmin || ((coAdminSession.value ?: _verifiedCoAdminSession.value) != null && isCoAdminAccountActive.value != false && !_coAdminBlocked.value)

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedBookIdForChapters = MutableStateFlow<String?>(null)
    private val _selectedAssessmentIdForLeaderboard = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists(initialDisplayName, initialEmail)
            repository.ensureDefaultCoAdminSeeded()
        }
    }

    private fun <T> Flow<T>.toSafeUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val catalogConfig: StateFlow<CatalogConfig> =
        repository.observeCatalogConfig(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Catalog config error", error)
                emit(CatalogConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CatalogConfig())

    val courseSubjectsMap: StateFlow<Map<String, List<String>>> = catalogConfig
        .map { cfg -> CatalogHierarchy.buildCourseSubjectsMap(cfg) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            CatalogHierarchy.buildCourseSubjectsMap(CatalogConfig())
        )

    val unassignedSubjects: StateFlow<List<String>> = catalogConfig
        .map { cfg -> CatalogHierarchy.unassignedSubjects(cfg) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeSubjects: StateFlow<List<String>> = catalogConfig
        .map { cfg ->
            val fromCourses = CatalogHierarchy.buildCourseSubjectsMap(cfg).values.flatten()
            (fromCourses + cfg.subjects).map { it.trim() }.filter { it.length >= 2 }.distinct()
                .ifEmpty { CurriculumCatalog.allSubjects }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CurriculumCatalog.allSubjects)

    val activeCategories: StateFlow<List<String>> = catalogConfig
        .map { cfg ->
            val fromMap = CatalogHierarchy.buildCourseSubjectsMap(cfg).keys.toList()
            fromMap.ifEmpty { CurriculumCatalog.categories.filterNot { it == "All" } }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            CurriculumCatalog.categories.filterNot { it == "All" }
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toSafeUiState("profile")

    val textbooksState: StateFlow<UiState<List<Textbook>>> = combine(
        repository.observePublishedTextbooks(currentUserId),
        catalogConfig
    ) { books, cfg ->
        val hidden = cfg.hiddenItemIds.toSet()
        books.filterNot { it.id in hidden }
    }.toSafeUiState("textbooks")

    val activeBookChapters: StateFlow<List<Chapter>> = _selectedBookIdForChapters
        .flatMapLatest { bookId ->
            if (bookId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observePublishedChapters(currentUserId, bookId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Chapter stream fallback for $bookId", error)
                        emit(CurriculumCatalog.starterChaptersByBook[bookId].orEmpty())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val readingProgressList: StateFlow<List<ReadingProgress>> =
        repository.observeReadingProgress(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Reading progress error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val personalNotes: StateFlow<List<PersonalNote>> =
        repository.observePersonalNotes(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Personal notes error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val studyTasks: StateFlow<List<StudyTask>> =
        repository.observeStudyTasks(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Study tasks error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val quizAttempts: StateFlow<List<QuizAttempt>> =
        repository.observeQuizAttempts(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Quiz attempts error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val studyMaterials: StateFlow<List<StudyMaterial>> = combine(
        repository.observePublishedStudyMaterials(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                emit(CurriculumCatalog.starterStudyMaterials)
            },
        catalogConfig
    ) { list, cfg ->
        val hidden = cfg.hiddenItemIds.toSet()
        val existingIds = list.map { it.id }.toSet()
        val merged = list + CoachingCatalog.starterYoutubeLectures.filterNot { it.id in existingIds }
        merged.filterNot { it.id in hidden }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        CoachingCatalog.starterYoutubeLectures + CurriculumCatalog.starterStudyMaterials
    )

    val assessments: StateFlow<List<Assessment>> = combine(
        repository.observePublishedAssessments(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                emit(CurriculumCatalog.starterAssessments)
            },
        catalogConfig
    ) { list, cfg ->
        val hidden = cfg.hiddenItemIds.toSet()
        val existingIds = list.map { it.id }.toSet()
        val merged = CoachingCatalog.starterCoachingAssessments.filterNot { it.id in existingIds } + list
        merged.filterNot { it.id in hidden }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        CoachingCatalog.starterCoachingAssessments + CurriculumCatalog.starterAssessments
    )

    val announcements: StateFlow<List<Announcement>> = combine(
        repository.observePublishedAnnouncements(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                emit(CurriculumCatalog.starterAnnouncements)
            },
        catalogConfig
    ) { list, cfg ->
        val hidden = cfg.hiddenItemIds.toSet()
        list.filterNot { it.id in hidden }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        CurriculumCatalog.starterAnnouncements
    )

    val savedMaterials: StateFlow<List<SavedMaterial>> =
        repository.observeSavedMaterials(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val liveClasses: StateFlow<List<LiveClass>> =
        repository.observePublishedLiveClasses(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                Log.w(TAG, "Live classes stream error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val coAdminSession: StateFlow<CoAdminSession?> = combine(
        repository.observeCoAdminSession(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                emit(null)
            }
            .onStart { emit(null) },
        _verifiedCoAdminSession,
        _coAdminBlocked
    ) { remoteSession, localSession, blocked ->
        if (blocked) null else (remoteSession ?: localSession)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val isCoAdminAccountActive: StateFlow<Boolean?> = coAdminSession
        .flatMapLatest { session ->
            if (session == null || session.coAdminId.isBlank()) {
                flowOf<Boolean?>(null)
            } else {
                repository.observeCoAdminAccountActive(currentUserId, session.coAdminId)
                    .map<Boolean, Boolean?> { it }
                    .catch { error ->
                        if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                        emit(false)
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    init {
        // Real-time live revocation watcher: declared AFTER coAdminSession so it is safely initialized
        if (!isMainAdmin) {
            viewModelScope.launch {
                coAdminSession.collectLatest { session ->
                    if (session != null && session.coAdminId.isNotBlank()) {
                        repository.observeCoAdminAccountActive(currentUserId, session.coAdminId)
                            .catch { error ->
                                if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                                emit(false)
                            }
                            .collect { isActive ->
                                if (!isActive) {
                                    _verifiedCoAdminSession.value = null
                                    _coAdminBlocked.value = true
                                    _statusBanner.value = "Your admin access has been blocked."
                                    repository.lockCoAdminSession()
                                }
                            }
                    }
                }
            }
        }
    }

    val coAdmins: StateFlow<List<CoAdminAccount>> =
        if (isMainAdmin) {
            repository.observeCoAdmins(currentUserId)
                .catch { error ->
                    if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                    Log.w(TAG, "Co-Admins stream error", error)
                    emit(emptyList())
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
        } else {
            flowOf(emptyList<CoAdminAccount>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
        }

    val activeLeaderboard: StateFlow<List<LeaderboardEntry>> = _selectedAssessmentIdForLeaderboard
        .flatMapLatest { assessmentId ->
            if (assessmentId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeTestLeaderboard(currentUserId, assessmentId)
                    .catch { error ->
                        if (error is CancellationException && error.cause !is FirebaseFirestoreException) throw error
                        Log.w(TAG, "Leaderboard stream error for $assessmentId", error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun selectBookForChapters(bookId: String) {
        _selectedBookIdForChapters.value = bookId
    }

    fun selectAssessmentForLeaderboard(assessmentId: String) {
        _selectedAssessmentIdForLeaderboard.value = assessmentId
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearBlockedNotice() {
        _coAdminBlocked.value = false
    }

    fun saveAcademicPreferences(
        displayName: String,
        board: String,
        classLevel: String,
        medium: String,
        academicSession: String,
        subjects: List<String>,
        phoneNumber: String = "",
        address: String = "",
        city: String = "",
        state: String = "",
        pincode: String = "",
        guardianPhone: String = "",
        dateOfBirth: String = "",
        onError: (String) -> Unit = {},
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateAcademicPreferences(
                displayName = displayName,
                board = board,
                classLevel = classLevel,
                medium = medium,
                academicSession = academicSession,
                subjects = subjects,
                onboardingDone = true,
                phoneNumber = phoneNumber,
                address = address,
                city = city,
                state = state,
                pincode = pincode,
                guardianPhone = guardianPhone,
                dateOfBirth = dateOfBirth
            )
            if (res.isSuccess) {
                _statusBanner.value = "Student details saved successfully"
                onSaved()
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Could not save details"
                _statusBanner.value = msg
                onError(msg)
            }
        }
    }

    fun selectSubscriptionPlan(tierId: String) {
        viewModelScope.launch {
            val res = repository.updatePlanTier(tierId)
            _statusBanner.value = if (res.isSuccess) {
                "Plan updated to $tierId (Prototype Mode)"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update plan"
            }
        }
    }

    fun saveReadingState(
        book: Textbook,
        chapter: Chapter,
        pageIndex: Int,
        completedChapters: List<String>,
        bookmarkedPages: List<String>,
        highlightedParagraphs: List<String>,
        totalChaptersInBook: Int
    ) {
        viewModelScope.launch {
            repository.saveReadingProgress(
                book = book,
                chapter = chapter,
                pageIndex = pageIndex,
                completedChapters = completedChapters,
                bookmarkedPages = bookmarkedPages,
                highlightedParagraphs = highlightedParagraphs,
                totalChaptersInBook = totalChaptersInBook
            )
        }
    }

    fun recordReadingSessionMinutes(minutes: Long = 5L) {
        viewModelScope.launch {
            repository.incrementStudyStats(addMinutes = minutes)
        }
    }

    fun addNote(
        bookId: String,
        bookTitle: String,
        chapterId: String,
        chapterTitle: String,
        content: String,
        excerpt: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.addPersonalNote(bookId, bookTitle, chapterId, chapterTitle, content, excerpt)
            _statusBanner.value = if (res.isSuccess) "Personal note saved" else "Could not save note"
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deletePersonalNote(noteId)
        }
    }

    fun addStudyTask(title: String, subject: String, dueDate: String, targetMinutes: Int) {
        viewModelScope.launch {
            val res = repository.addStudyTask(title, subject, dueDate, targetMinutes)
            _statusBanner.value = if (res.isSuccess) "Study goal added to planner" else "Could not add task"
        }
    }

    fun toggleStudyTask(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleStudyTask(taskId, completed)
            if (completed) {
                repository.incrementStudyStats(addMinutes = 15L)
            }
        }
    }

    fun deleteStudyTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteStudyTask(taskId)
        }
    }

    fun submitQuizAttempt(
        assessment: Assessment,
        correctCount: Int,
        incorrectCount: Int,
        unattemptedCount: Int,
        obtainedMarks: Int,
        maxMarks: Int,
        scorePercent: Int,
        durationSeconds: Int,
        weakTopics: List<String>
    ) {
        _selectedAssessmentIdForLeaderboard.value = assessment.id
        viewModelScope.launch {
            val res = repository.recordQuizAttempt(
                assessment, correctCount, incorrectCount, unattemptedCount,
                scorePercent, durationSeconds, weakTopics
            )
            val profile = (userProfileState.value as? UiState.Success)?.data
            val displayName = profile?.displayName?.ifBlank { "Aspirant" } ?: "Aspirant"
            val examGoal = profile?.board?.ifBlank { "SSC" } ?: "SSC"
            repository.submitLeaderboardScore(
                assessmentId = assessment.id,
                displayName = displayName,
                examGoal = examGoal,
                scoreMarks = obtainedMarks,
                maxMarks = maxMarks.coerceAtLeast(1),
                scorePercent = scorePercent,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                totalQuestions = assessment.questions.size.coerceAtLeast(1),
                durationSeconds = durationSeconds
            )
            if (res.isFailure) {
                _statusBanner.value = "Result saved locally; cloud sync pending"
            }
        }
    }

    fun toggleSavedMaterial(materialId: String, itemType: String, title: String, subject: String) {
        val currentlySaved = savedMaterials.value.any { it.materialId == materialId }
        viewModelScope.launch {
            val res = repository.toggleSaveMaterial(materialId, itemType, title, subject, currentlySaved)
            if (res.isSuccess) {
                _statusBanner.value = if (currentlySaved) "Removed from bookmarks" else "Saved to your profile"
            }
        }
    }

    // --- Educator / Admin Cloud Publishing ---

    fun publishTextbook(
        title: String,
        subject: String,
        classLevel: String,
        category: String,
        board: String,
        medium: String,
        description: String,
        premiumOnly: Boolean,
        firstChapterTitle: String,
        firstChapterBody: String,
        coverImageUrl: String = "",
        bookPdfUrl: String = "",
        allowDownload: Boolean = true,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishTextbookWithChapter(
                title, subject, classLevel, category, board, medium,
                description, premiumOnly, firstChapterTitle, firstChapterBody,
                coverImageUrl, bookPdfUrl, allowDownload
            )
            if (res.isSuccess) {
                _statusBanner.value = "Textbook published live to Firestore!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Requires Teacher or Admin permission to publish."
            }
        }
    }

    fun saveCourseCatalog(
        courseSubjects: Map<String, List<String>>,
        extraSubjects: List<String> = emptyList(),
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.saveCourseCatalog(courseSubjects, extraSubjects)
            if (res.isSuccess) {
                _statusBanner.value = "Courses & subjects updated across the entire app!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update courses & subjects"
            }
        }
    }

    fun saveCatalogSubjects(subjects: List<String>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveCatalogSubjects(subjects)
            if (res.isSuccess) {
                _statusBanner.value = "Subjects updated across the entire app!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update subjects"
            }
        }
    }

    fun saveCatalogCategories(categories: List<String>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveCatalogCategories(categories)
            if (res.isSuccess) {
                _statusBanner.value = "Categories updated across the entire app!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update categories"
            }
        }
    }

    fun updateTextbook(
        existing: Textbook,
        title: String,
        subject: String,
        classLevel: String,
        category: String,
        board: String,
        medium: String,
        description: String,
        premiumOnly: Boolean,
        coverImageUrl: String,
        bookPdfUrl: String = existing.bookPdfUrl,
        allowDownload: Boolean = existing.allowDownload,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.upsertTextbook(
                existing, title, subject, classLevel, category, board, medium,
                description, premiumOnly, coverImageUrl, bookPdfUrl, allowDownload
            )
            if (res.isSuccess) {
                _statusBanner.value = "Textbook updated live!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update textbook"
            }
        }
    }

    fun deleteTextbook(bookId: String) {
        viewModelScope.launch {
            val res = repository.deleteTextbook(bookId)
            _statusBanner.value = if (res.isSuccess) "Textbook removed from catalog" else "Could not remove textbook"
        }
    }

    fun publishStudyMaterial(
        title: String,
        category: String,
        subject: String,
        classLevel: String,
        chapterTitle: String,
        description: String,
        contentBody: String,
        videoUrl: String = "",
        videoDurationMinutes: Int,
        premiumOnly: Boolean,
        allowDownload: Boolean = true,
        thumbnailUrl: String = "",
        showOnHome: Boolean = false,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishStudyMaterial(
                title, category, subject, classLevel, chapterTitle,
                description, contentBody, videoUrl, videoDurationMinutes, premiumOnly, allowDownload, thumbnailUrl, showOnHome
            )
            if (res.isSuccess) {
                _statusBanner.value = if (showOnHome) "$category published & pinned to Home Page!" else "$category published to students!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Admin permission required. Your access may have been blocked."
            }
        }
    }

    fun updateStudyMaterial(
        existing: StudyMaterial,
        title: String,
        category: String,
        subject: String,
        classLevel: String,
        chapterTitle: String,
        description: String,
        contentBody: String,
        videoUrl: String,
        videoDurationMinutes: Int,
        allowDownload: Boolean,
        thumbnailUrl: String,
        showOnHome: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.upsertStudyMaterial(
                existing, title, category, subject, classLevel, chapterTitle, description,
                contentBody, videoUrl, videoDurationMinutes, allowDownload, thumbnailUrl, showOnHome
            )
            if (res.isSuccess) {
                _statusBanner.value = "$category updated live!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update item"
            }
        }
    }

    fun toggleStudyMaterialShowOnHome(item: StudyMaterial, showOnHome: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleStudyMaterialShowOnHome(item, showOnHome)
            if (res.isSuccess) {
                _statusBanner.value = if (showOnHome) "Pinned to Home Featured Lectures!" else "Removed from Home Page"
            }
        }
    }

    fun deleteStudyMaterial(materialId: String) {
        viewModelScope.launch {
            val res = repository.deleteStudyMaterial(materialId)
            _statusBanner.value = if (res.isSuccess) "Material removed" else "Could not remove material"
        }
    }

    fun publishLiveClass(
        title: String,
        subject: String,
        classLevel: String,
        teacherName: String,
        scheduleLabel: String,
        zoomLink: String,
        meetingId: String,
        passcode: String,
        isLiveNow: Boolean,
        thumbnailUrl: String = "",
        showOnHome: Boolean = false,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishLiveClass(
                title, subject, classLevel, teacherName, scheduleLabel,
                zoomLink, meetingId, passcode, isLiveNow, thumbnailUrl, showOnHome
            )
            if (res.isSuccess) {
                _statusBanner.value = if (showOnHome) "Zoom Live Class published & pinned to Home Page!" else if (isLiveNow) "Zoom Live Class is LIVE now!" else "Zoom Live Class scheduled!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Could not publish live class."
            }
        }
    }

    fun updateLiveClass(
        liveId: String,
        title: String,
        subject: String,
        classLevel: String,
        teacherName: String,
        scheduleLabel: String,
        zoomLink: String,
        meetingId: String,
        passcode: String,
        isLiveNow: Boolean,
        thumbnailUrl: String,
        showOnHome: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateLiveClass(
                liveId, title, subject, classLevel, teacherName, scheduleLabel,
                zoomLink, meetingId, passcode, isLiveNow, thumbnailUrl, showOnHome
            )
            if (res.isSuccess) {
                _statusBanner.value = "Live class updated!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update live class."
            }
        }
    }

    fun toggleLiveClassStatus(liveId: String, isLiveNow: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleLiveClassStatus(liveId, isLiveNow)
            if (res.isSuccess) {
                _statusBanner.value = if (isLiveNow) "Class marked LIVE NOW" else "Class marked Upcoming"
            }
        }
    }

    fun toggleLiveClassShowOnHome(liveId: String, showOnHome: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleLiveClassShowOnHome(liveId, showOnHome)
            if (res.isSuccess) {
                _statusBanner.value = if (showOnHome) "Pinned to Home Page Live Carousel!" else "Removed from Home Page"
            }
        }
    }

    fun deleteLiveClass(liveId: String) {
        viewModelScope.launch {
            val res = repository.deleteLiveClass(liveId)
            _statusBanner.value = if (res.isSuccess) "Live class removed" else "Could not remove live class"
        }
    }

    fun updateAssessmentMeta(
        existing: Assessment,
        title: String,
        subject: String,
        classLevel: String,
        durationMinutes: Int,
        instructions: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.upsertAssessmentMeta(existing, title, subject, classLevel, durationMinutes, instructions)
            if (res.isSuccess) {
                _statusBanner.value = "Quiz / Test updated!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not update quiz"
            }
        }
    }

    fun createCoAdmin(name: String, password: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val res = repository.createCoAdmin(name, password)
            if (res.isSuccess) {
                _statusBanner.value = "Co-Admin \"$name\" created! They can now unlock Admin Panel."
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Only Main Admins can create Co-Admins."
            }
        }
    }

    fun deleteCoAdmin(coAdminId: String) {
        viewModelScope.launch {
            val res = repository.deleteCoAdmin(coAdminId)
            _statusBanner.value = if (res.isSuccess) {
                "Co-Admin access revoked immediately."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to remove Co-Admin."
            }
        }
    }

    fun loginAsCoAdmin(
        name: String,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.verifyAndActivateCoAdmin(name, password)
            val session = res.getOrNull()
            if (res.isSuccess && session != null) {
                _coAdminBlocked.value = false
                _verifiedCoAdminSession.value = session
                _statusBanner.value = "Welcome, Admin ${session.coAdminName}!"
                onSuccess()
            } else {
                onError(res.exceptionOrNull()?.localizedMessage ?: "Invalid admin name or password.")
            }
        }
    }

    fun lockCoAdminSession(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _verifiedCoAdminSession.value = null
            _coAdminBlocked.value = false
            repository.lockCoAdminSession()
            _statusBanner.value = "Admin Panel locked. Switched to User Panel."
            onComplete()
        }
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        category: String,
        targetAudience: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishAnnouncement(title, body, category, targetAudience)
            if (res.isSuccess) {
                _statusBanner.value = "Announcement sent to $targetAudience!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Admin permission required. Your access may have been blocked."
            }
        }
    }

    fun publishQuickAssessment(
        title: String,
        subject: String,
        classLevel: String,
        mode: String,
        durationMinutes: Int,
        questionPrompt: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishQuickAssessment(
                title, subject, classLevel, mode, durationMinutes,
                questionPrompt, options, correctIndex, explanation
            )
            if (res.isSuccess) {
                _statusBanner.value = "${if (mode == "EXAM") "Exam" else "Quiz"} published!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Admin permission required. Your access may have been blocked."
            }
        }
    }

    fun publishFullAssessment(
        title: String,
        subject: String,
        classLevel: String,
        mode: String,
        category: String,
        durationMinutes: Int,
        instructions: String,
        questions: List<QuestionItem>,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.publishFullAssessment(
                title = title,
                subject = subject,
                classLevel = classLevel,
                mode = mode,
                category = category,
                durationMinutes = durationMinutes,
                instructions = instructions,
                questions = questions
            )
            if (res.isSuccess) {
                _statusBanner.value = "${if (mode == "EXAM") "All-India Mock Test" else "Daily Quiz"} (${questions.size} Qs) published live!"
                onComplete()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Could not publish test. Check Admin permission."
            }
        }
    }

    fun deleteAssessment(assessmentId: String) {
        viewModelScope.launch {
            val res = repository.deleteAssessment(assessmentId)
            _statusBanner.value = if (res.isSuccess) "Test removed from catalog" else "Could not delete test"
        }
    }

    fun syncStarterCurriculumToCloud() {
        viewModelScope.launch {
            val res = repository.syncStarterCurriculumToCloud()
            _statusBanner.value = if (res.isSuccess) {
                val added = res.getOrNull() ?: 0
                if (added > 0) "Synced $added starter textbooks & chapters to Firestore!"
                else "All starter textbooks are already synced with Firestore!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Admin privileges required to sync catalog."
            }
        }
    }
}
