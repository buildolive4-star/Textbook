package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutUser
import com.example.data.model.CurriculumCatalog
import com.example.data.model.UiState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.outlined.Article
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.example.data.repository.AiTeacherRepository
import com.example.data.repository.CoachingRepository
import com.example.data.repository.TextbookRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePickerSheet
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiTeacherScreen
import com.example.ui.screens.BlogScreen
import com.example.ui.screens.CoAdminLoginDialog
import com.example.ui.screens.ConnectHubScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.KewalLoginScreen
import com.example.ui.screens.KewalWelcomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndManagementScreen
import com.example.ui.screens.QuizAndExamScreen
import com.example.ui.screens.StudyMaterialAndVideosScreen
import com.example.ui.screens.StudyPlannerAndProgressScreen
import com.example.ui.screens.TextbookDetailScreen
import com.example.ui.screens.TextbookReaderScreen
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.FinzoCharcoal
import com.example.ui.theme.FinzoYellow
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.AiTeacherViewModel
import com.example.ui.viewmodel.CoachingViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.util.OfflineStatusBanner
import com.example.util.rememberIsOnline
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val AI_TEACHER = "ai_teacher"
    const val PRACTICE = "practice"
    const val BLOG = "blog"
    const val CONNECT = "connect"
    const val PROFILE = "profile"
    const val BOOK_DETAIL = "book_detail/{bookId}"
    const val READER = "reader/{bookId}/{chapterId}"
    const val NOTES_VIDEOS = "notes_videos/{initialTab}"
    const val PLANNER_PROGRESS = "planner_progress"
    const val EDIT_PREFERENCES = "edit_preferences"
    const val ADMIN_PANEL = "admin_panel"

    fun bookDetail(bookId: String) = "book_detail/$bookId"
    fun reader(bookId: String, chapterId: String) = "reader/$bookId/$chapterId"
    fun notesVideos(initialTab: Int) = "notes_videos/$initialTab"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelRoutes = listOf(
    Routes.HOME,
    Routes.LIBRARY,
    Routes.PRACTICE,
    Routes.BLOG,
    Routes.PROFILE
)

@Composable
fun TextbookApp(
    isDarkMode: Boolean,
    currentLanguage: AppLanguage,
    initialDeepLinkUri: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showLanguagePicker by remember { mutableStateOf(false) }

    val welcomeSeen by ThemePreferences.observeWelcomeSeen(context.applicationContext)
        .collectAsStateWithLifecycle(initialValue = false)
    var welcomeDismissedInSession by rememberSaveable { mutableStateOf(false) }
    var showLoginScreen by rememberSaveable { mutableStateOf(false) }
    var openRegistrationOnEntry by rememberSaveable { mutableStateOf(false) }
    var openAdminLoginOnEntry by rememberSaveable { mutableStateOf(false) }
    var isWelcomeSigningIn by remember { mutableStateOf(false) }
    var welcomeError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val updated = auth.currentUser
            currentUser = updated
            if (updated == null) {
                welcomeDismissedInSession = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val shouldShowWelcomeOrLogin = user == null || (!welcomeSeen && !welcomeDismissedInSession) || showLoginScreen

    if (shouldShowWelcomeOrLogin) {
        if (showLoginScreen) {
            KewalLoginScreen(
                isAlreadySignedIn = user != null,
                signedInEmail = user?.email,
                onBackToWelcome = { showLoginScreen = false },
                onContinueToHome = {
                    showLoginScreen = false
                    openRegistrationOnEntry = false
                    welcomeDismissedInSession = true
                    scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                },
                onOpenAdminLogin = if (user != null) {
                    {
                        showLoginScreen = false
                        openRegistrationOnEntry = false
                        openAdminLoginOnEntry = true
                        welcomeDismissedInSession = true
                        scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                    }
                } else null,
                onAuthSuccess = { signedInUser ->
                    currentUser = signedInUser ?: Firebase.auth.currentUser
                    showLoginScreen = false
                    openRegistrationOnEntry = false
                    welcomeDismissedInSession = true
                    scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                }
            )
        } else {
            KewalWelcomeScreen(
                isBusy = isWelcomeSigningIn,
                errorMessage = welcomeError,
                onSkipToHome = {
                    welcomeError = null
                    if (user != null) {
                        openRegistrationOnEntry = false
                        welcomeDismissedInSession = true
                        scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                    } else {
                        isWelcomeSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { signedInUser ->
                                isWelcomeSigningIn = false
                                welcomeError = null
                                currentUser = signedInUser ?: Firebase.auth.currentUser
                                openRegistrationOnEntry = false
                                welcomeDismissedInSession = true
                                scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                            },
                            onAuthError = { msg ->
                                isWelcomeSigningIn = false
                                welcomeError = msg
                            },
                            scope = scope,
                            onAuthCancelled = { reason ->
                                isWelcomeSigningIn = false
                                welcomeError = if (!reason.isNullOrBlank()) {
                                    "Google Sign-In did not complete ($reason). Please select your account again or use Login."
                                } else {
                                    "Sign-in was cancelled. Tap Skip or Login to choose your Google account."
                                }
                            }
                        )
                    }
                },
                onGetStarted = {
                    welcomeError = null
                    if (user != null) {
                        openRegistrationOnEntry = true
                        welcomeDismissedInSession = true
                        scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                    } else {
                        isWelcomeSigningIn = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { signedInUser ->
                                isWelcomeSigningIn = false
                                welcomeError = null
                                currentUser = signedInUser ?: Firebase.auth.currentUser
                                openRegistrationOnEntry = true
                                welcomeDismissedInSession = true
                                scope.launch { ThemePreferences.setWelcomeSeen(context.applicationContext, true) }
                            },
                            onAuthError = { msg ->
                                isWelcomeSigningIn = false
                                welcomeError = msg
                            },
                            scope = scope,
                            onAuthCancelled = { reason ->
                                isWelcomeSigningIn = false
                                welcomeError = if (!reason.isNullOrBlank()) {
                                    "Google Sign-In did not complete ($reason). Please select your account again or use Login."
                                } else {
                                    "Sign-in was cancelled. Tap Get Started or Login to choose your Google account."
                                }
                            }
                        )
                    }
                },
                onLoginClick = {
                    welcomeError = null
                    showLoginScreen = true
                }
            )
        }
    } else {
        // Key composition and ViewModels by uid so signing out or switching accounts disposes old listeners cleanly
        key(user.uid) {
            AuthenticatedTextbookShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Student",
                email = user.email,
                isDarkMode = isDarkMode,
                currentLanguage = currentLanguage,
                initialDeepLinkUri = initialDeepLinkUri,
                openRegistrationOnEntry = openRegistrationOnEntry,
                onRegistrationConsumed = { openRegistrationOnEntry = false },
                openAdminLoginOnEntry = openAdminLoginOnEntry,
                onAdminLoginConsumed = { openAdminLoginOnEntry = false },
                onDeepLinkConsumed = onDeepLinkConsumed,
                onOpenLanguagePicker = { showLanguagePicker = true },
                onToggleDarkMode = onToggleDarkMode
            )
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            currentLanguage = currentLanguage,
            title = strings.chooseLanguageTitle,
            subtitle = strings.chooseLanguageSubtitle,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedTextbookShell(
    currentUserId: String,
    displayName: String,
    email: String?,
    isDarkMode: Boolean,
    currentLanguage: AppLanguage,
    initialDeepLinkUri: String?,
    openRegistrationOnEntry: Boolean,
    onRegistrationConsumed: () -> Unit,
    openAdminLoginOnEntry: Boolean,
    onAdminLoginConsumed: () -> Unit,
    onDeepLinkConsumed: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = TextbookRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val aiViewModel: AiTeacherViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AiTeacherViewModel(
                    textbookRepository = TextbookRepository(db),
                    aiRepository = AiTeacherRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val coachingViewModel: CoachingViewModel = viewModel(
        key = "coaching_${currentUserId}_${mainViewModel.isMainAdmin}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CoachingViewModel(
                    repository = CoachingRepository(db),
                    currentUserId = currentUserId,
                    isMainAdmin = mainViewModel.isMainAdmin
                )
            }
        }
    )

    val profileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val textbooksState by mainViewModel.textbooksState.collectAsStateWithLifecycle()
    val activeChapters by mainViewModel.activeBookChapters.collectAsStateWithLifecycle()
    val readingProgressList by mainViewModel.readingProgressList.collectAsStateWithLifecycle()
    val personalNotes by mainViewModel.personalNotes.collectAsStateWithLifecycle()
    val studyTasks by mainViewModel.studyTasks.collectAsStateWithLifecycle()
    val quizAttempts by mainViewModel.quizAttempts.collectAsStateWithLifecycle()
    val studyMaterials by mainViewModel.studyMaterials.collectAsStateWithLifecycle()
    val assessments by mainViewModel.assessments.collectAsStateWithLifecycle()
    val announcements by mainViewModel.announcements.collectAsStateWithLifecycle()
    val savedMaterials by mainViewModel.savedMaterials.collectAsStateWithLifecycle()
    val liveClasses by mainViewModel.liveClasses.collectAsStateWithLifecycle()
    val coAdminSession by mainViewModel.coAdminSession.collectAsStateWithLifecycle()
    val verifiedCoAdminSession by mainViewModel.verifiedCoAdminSession.collectAsStateWithLifecycle()
    val isCoAdminAccountActive by mainViewModel.isCoAdminAccountActive.collectAsStateWithLifecycle()
    val isCoAdminBlocked by mainViewModel.isCoAdminBlocked.collectAsStateWithLifecycle()
    val coAdmins by mainViewModel.coAdmins.collectAsStateWithLifecycle()
    val activeLeaderboard by mainViewModel.activeLeaderboard.collectAsStateWithLifecycle()
    val activeSubjects by mainViewModel.activeSubjects.collectAsStateWithLifecycle()
    val activeCategories by mainViewModel.activeCategories.collectAsStateWithLifecycle()
    val courseSubjectsMap by mainViewModel.courseSubjectsMap.collectAsStateWithLifecycle()
    val unassignedSubjects by mainViewModel.unassignedSubjects.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()

    val blogs by coachingViewModel.blogs.collectAsStateWithLifecycle()
    val selectedBlogId by coachingViewModel.selectedBlogId.collectAsStateWithLifecycle()
    val selectedBlogComments by coachingViewModel.selectedBlogComments.collectAsStateWithLifecycle()
    val selectedBlogLikes by coachingViewModel.selectedBlogLikes.collectAsStateWithLifecycle()
    val orders by coachingViewModel.orders.collectAsStateWithLifecycle()
    val allStudents by coachingViewModel.allStudents.collectAsStateWithLifecycle()
    val adminAlerts by coachingViewModel.adminAlerts.collectAsStateWithLifecycle()
    val coachingNotice by coachingViewModel.actionNotice.collectAsStateWithLifecycle()

    val isOnline by rememberIsOnline()
    val notificationsEnabled by ThemePreferences.observeNotificationsEnabled(context.applicationContext)
        .collectAsStateWithLifecycle(initialValue = true)

    val effectiveCoAdminSession = if (isCoAdminBlocked || isCoAdminAccountActive == false) {
        null
    } else {
        coAdminSession ?: verifiedCoAdminSession
    }

    val hasAdminAccess = mainViewModel.isMainAdmin || effectiveCoAdminSession != null

    val snackbarHostState = remember { SnackbarHostState() }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showCoAdminLoginDialog by remember { mutableStateOf(false) }
    var openSubscriptionsSignal by remember { mutableIntStateOf(0) }

    // Keep AI Teacher language synced when user changes app language
    LaunchedEffect(currentLanguage.englishName) {
        aiViewModel.setLanguage(currentLanguage.englishName)
    }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner!!)
            mainViewModel.clearBanner()
        }
    }

    LaunchedEffect(coachingNotice) {
        if (!coachingNotice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(coachingNotice!!)
            coachingViewModel.clearNotice()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val isPaidUser = (profile?.planTier ?: "FREE") != "FREE"
    val textbooks = (textbooksState as? UiState.Success)?.data ?: CurriculumCatalog.starterTextbooks

    var onboardingDismissedInSession by rememberSaveable(currentUserId) { mutableStateOf(false) }
    var isSavingOnboarding by remember { mutableStateOf(false) }
    var onboardingError by remember { mutableStateOf<String?>(null) }

    // Branded Finzo Yellow Splash Screen while loading profile
    if (profileState is UiState.Loading && !onboardingDismissedInSession) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FinzoCharcoal),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon_finzo),
                    contentDescription = "Finzo Logo",
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Text(
                    text = "FINZO",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinzoYellow
                )
                Text(
                    text = "Loading your courses, tests & progress...",
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f)
                )
                CircularProgressIndicator(color = FinzoYellow)
            }
        }
        return
    }

    val hasCompleteStudentInfo = profile != null &&
        profile.onboardingDone &&
        profile.displayName.trim().length >= 2 &&
        profile.phoneNumber.filter { it.isDigit() }.length >= 10 &&
        profile.address.trim().length >= 5 &&
        profile.city.trim().length >= 2

    val requiresMandatoryRegistration = !hasAdminAccess &&
        (profileState is UiState.Success) &&
        !hasCompleteStudentInfo

    val needsOnboarding = requiresMandatoryRegistration || (!onboardingDismissedInSession && openRegistrationOnEntry)

    if (needsOnboarding) {
        OnboardingScreen(
            existingProfile = profile,
            googleEmail = email,
            isEditingFromProfile = openRegistrationOnEntry && hasCompleteStudentInfo,
            isMandatoryRegistration = requiresMandatoryRegistration,
            courseOptions = activeCategories,
            subjectOptions = activeSubjects,
            isSaving = isSavingOnboarding,
            errorMessage = onboardingError,
            onOpenLanguagePicker = onOpenLanguagePicker,
            onSkipOnboarding = if (!requiresMandatoryRegistration) {
                {
                    onboardingError = null
                    onboardingDismissedInSession = true
                    onRegistrationConsumed()
                }
            } else null,
            onSignOut = if (requiresMandatoryRegistration) {
                { signOutUser(credentialManager, scope) }
            } else null,
            onSave = { name, board, cls, med, session, subjects, phone, address, city, state, pincode, guardianPhone, dob ->
                onboardingError = null
                isSavingOnboarding = true
                mainViewModel.saveAcademicPreferences(
                    displayName = name,
                    board = board,
                    classLevel = cls,
                    medium = med,
                    academicSession = session,
                    subjects = subjects,
                    phoneNumber = phone,
                    address = address,
                    city = city,
                    state = state,
                    pincode = pincode,
                    guardianPhone = guardianPhone,
                    dateOfBirth = dob,
                    onError = { err ->
                        isSavingOnboarding = false
                        onboardingError = err
                    },
                    onSaved = {
                        isSavingOnboarding = false
                        onboardingDismissedInSession = true
                        onRegistrationConsumed()
                        if (!hasAdminAccess) {
                            coachingViewModel.logStudentActivityEvent(
                                studentName = name,
                                studentEmail = profile?.email ?: email.orEmpty(),
                                eventType = "NEW_STUDENT",
                                summary = "$name completed registration ($phone • $city) — $cls, $board"
                            )
                        }
                    }
                )
            }
        )
        return
    }

    val topLevelDestinations = remember(strings) {
        listOf(
            NavDestination(Routes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavDestination(Routes.LIBRARY, "Courses", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_library"),
            NavDestination(Routes.PRACTICE, "Tests", Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_practice"),
            NavDestination(Routes.BLOG, "Blog", Icons.Filled.Article, Icons.Outlined.Article, "nav_blog"),
            NavDestination(Routes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in topLevelRoutes

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSubscriptions: () -> Unit = {
        openSubscriptionsSignal += 1
        navigateTopLevel(Routes.PROFILE)
    }

    LaunchedEffect(openAdminLoginOnEntry, hasAdminAccess) {
        if (openAdminLoginOnEntry) {
            onAdminLoginConsumed()
            if (hasAdminAccess) {
                navController.navigate(Routes.ADMIN_PANEL) { launchSingleTop = true }
            } else {
                showCoAdminLoginDialog = true
            }
        }
    }

    // Handle shared app deep links (textbook://open/book/{id}, /pdf/{id}, /video/{id}, /live/{id}, /test/{id})
    LaunchedEffect(initialDeepLinkUri) {
        val raw = initialDeepLinkUri ?: return@LaunchedEffect
        val parsed = android.net.Uri.parse(raw)
        val segments = parsed.pathSegments.orEmpty().let { segs ->
            if (segs.firstOrNull() == "open") segs.drop(1) else segs
        }
        val kind = segments.getOrNull(0)
        val targetId = segments.getOrNull(1)
        when (kind) {
            "book" -> {
                if (!targetId.isNullOrBlank()) {
                    mainViewModel.selectBookForChapters(targetId)
                    navController.navigate(Routes.bookDetail(targetId))
                } else {
                    navigateTopLevel(Routes.LIBRARY)
                }
            }
            "live" -> navController.navigate(Routes.notesVideos(0))
            "video" -> navController.navigate(Routes.notesVideos(1))
            "pdf", "note" -> navController.navigate(Routes.notesVideos(2))
            "test", "quiz" -> {
                if (!targetId.isNullOrBlank()) {
                    mainViewModel.selectAssessmentForLeaderboard(targetId)
                }
                navigateTopLevel(Routes.PRACTICE)
            }
            "blog", "article" -> {
                if (!targetId.isNullOrBlank()) {
                    coachingViewModel.selectBlog(targetId)
                }
                navigateTopLevel(Routes.BLOG)
            }
        }
        onDeepLinkConsumed()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp && showChrome

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(modifier = Modifier.height(12.dp))
                    topLevelDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = { Icon(if (selected) dest.selectedIcon else dest.unselectedIcon, contentDescription = dest.label) },
                            label = { Text(dest.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useNavRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = FinzoCharcoal,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = FinzoYellow,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    OfflineStatusBanner(isOnline = isOnline)
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        composable(Routes.HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                textbooks = textbooks,
                                liveClasses = liveClasses,
                                studyMaterials = studyMaterials,
                                readingProgressList = readingProgressList,
                                quizAttempts = quizAttempts,
                                announcements = if (notificationsEnabled) announcements else emptyList(),
                                blogs = blogs,
                                isDarkMode = isDarkMode,
                                onOpenLanguagePicker = onOpenLanguagePicker,
                                onToggleDarkMode = onToggleDarkMode,
                                onSecretAdminTrigger = {
                                    if (hasAdminAccess) {
                                        navController.navigate(Routes.ADMIN_PANEL) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        showCoAdminLoginDialog = true
                                    }
                                },
                                onOpenNotifications = { showNotificationsSheet = true },
                                onOpenBook = { bookId ->
                                    mainViewModel.selectBookForChapters(bookId)
                                    navController.navigate(Routes.bookDetail(bookId))
                                },
                                onContinueReading = { bookId, chapterId ->
                                    mainViewModel.selectBookForChapters(bookId)
                                    navController.navigate(Routes.reader(bookId, chapterId))
                                },
                                onOpenLibrary = { navigateTopLevel(Routes.LIBRARY) },
                                onOpenAiTeacher = { navController.navigate(Routes.AI_TEACHER) { launchSingleTop = true } },
                                onOpenPractice = { navigateTopLevel(Routes.PRACTICE) },
                                onOpenNotesAndVideos = { tab -> navController.navigate(Routes.notesVideos(tab)) },
                                onOpenPlannerAndProgress = { navController.navigate(Routes.PLANNER_PROGRESS) },
                                onOpenBlog = { blogId ->
                                    coachingViewModel.selectBlog(blogId)
                                    navigateTopLevel(Routes.BLOG)
                                },
                                onOpenConnectHub = { navController.navigate(Routes.CONNECT) { launchSingleTop = true } },
                                onOpenSubscriptions = openSubscriptions
                            )
                        }

                        composable(Routes.LIBRARY) {
                            val savedCourseIds = remember(savedMaterials) {
                                savedMaterials.filter { it.itemType == "COURSE" }.map { it.materialId }.toSet()
                            }
                            LibraryScreen(
                                textbooks = textbooks,
                                readingProgressList = readingProgressList,
                                activeCategories = activeCategories,
                                activeSubjects = activeSubjects,
                                courseSubjects = courseSubjectsMap,
                                savedCourseIds = savedCourseIds,
                                onToggleSaveCourse = { course ->
                                    mainViewModel.toggleSavedMaterial(course.id, "COURSE", course.title, course.shortCode)
                                },
                                onOpenPractice = { navigateTopLevel(Routes.PRACTICE) },
                                onOpenNotesAndVideos = { tab -> navController.navigate(Routes.notesVideos(tab)) },
                                onOpenBook = { bookId ->
                                    mainViewModel.selectBookForChapters(bookId)
                                    navController.navigate(Routes.bookDetail(bookId))
                                }
                            )
                        }

                        composable(Routes.AI_TEACHER) {
                            AiTeacherScreen(
                                viewModel = aiViewModel,
                                profile = profile,
                                onOpenLanguagePicker = onOpenLanguagePicker
                            )
                        }

                        composable(Routes.PRACTICE) {
                            QuizAndExamScreen(
                                assessments = assessments,
                                attempts = quizAttempts,
                                leaderboardEntries = activeLeaderboard,
                                courseSubjects = courseSubjectsMap,
                                activeCategories = activeCategories,
                                currentUserId = currentUserId,
                                studentName = profile?.displayName ?: displayName,
                                isPaidUser = isPaidUser,
                                onSelectAssessmentForLeaderboard = { assessmentId ->
                                    mainViewModel.selectAssessmentForLeaderboard(assessmentId)
                                },
                                onOpenSubscriptions = openSubscriptions,
                                onRecordAttempt = { assessment, correct, incorrect, skipped, obtainedMarks, maxMarks, pct, secs, weak ->
                                    mainViewModel.submitQuizAttempt(
                                        assessment = assessment,
                                        correctCount = correct,
                                        incorrectCount = incorrect,
                                        unattemptedCount = skipped,
                                        obtainedMarks = obtainedMarks,
                                        maxMarks = maxMarks,
                                        scorePercent = pct,
                                        durationSeconds = secs,
                                        weakTopics = weak
                                    )
                                    val sName = profile?.displayName ?: displayName
                                    coachingViewModel.logStudentActivityEvent(
                                        studentName = sName,
                                        studentEmail = profile?.email ?: email.orEmpty(),
                                        eventType = "EXAM_SUBMITTED",
                                        summary = "$sName scored $pct% ($correct/${assessment.questions.size}) in ${assessment.title}"
                                    )
                                }
                            )
                        }

                        composable(Routes.BLOG) {
                            val savedBlogIds = remember(savedMaterials) {
                                savedMaterials.filter { it.itemType == "BLOG" }.map { it.materialId }.toSet()
                            }
                            BlogScreen(
                                blogs = blogs,
                                selectedBlogId = selectedBlogId,
                                comments = selectedBlogComments,
                                likesPair = selectedBlogLikes,
                                savedBlogIds = savedBlogIds,
                                currentUserId = currentUserId,
                                currentUserName = profile?.displayName ?: displayName,
                                onSelectBlog = { id -> coachingViewModel.selectBlog(id) },
                                onToggleLike = { id, liked -> coachingViewModel.toggleBlogLike(id, liked) },
                                onAddComment = { id, name, text -> coachingViewModel.addBlogComment(id, name, text) },
                                onDeleteComment = { id, cmtId -> coachingViewModel.deleteBlogComment(id, cmtId) },
                                onToggleBookmark = { art ->
                                    mainViewModel.toggleSavedMaterial(art.id, "BLOG", art.title, art.category)
                                }
                            )
                        }

                        composable(Routes.CONNECT) {
                            ConnectHubScreen(
                                studentName = profile?.displayName ?: displayName,
                                onBack = { navController.popBackStack() },
                                onSubmitSupport = { subj, msg, onDone ->
                                    coachingViewModel.submitSupportOrFeedback(
                                        userName = profile?.displayName ?: displayName,
                                        category = "SUPPORT",
                                        rating = 5,
                                        subject = subj,
                                        message = msg,
                                        onComplete = onDone
                                    )
                                }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileAndManagementScreen(
                                profile = profile,
                                personalNotes = personalNotes,
                                savedMaterials = savedMaterials,
                                quizAttempts = quizAttempts,
                                orders = orders,
                                isDarkMode = isDarkMode,
                                notificationsEnabled = notificationsEnabled,
                                hasAdminAccess = hasAdminAccess,
                                isMainAdmin = mainViewModel.isMainAdmin,
                                onOpenLanguagePicker = onOpenLanguagePicker,
                                onOpenAdminPanel = {
                                    navController.navigate(Routes.ADMIN_PANEL) {
                                        launchSingleTop = true
                                    }
                                },
                                onToggleDarkMode = onToggleDarkMode,
                                onToggleNotifications = { enabled ->
                                    scope.launch {
                                        ThemePreferences.setNotificationsEnabled(context.applicationContext, enabled)
                                    }
                                },
                                onEditPreferences = { navController.navigate(Routes.EDIT_PREFERENCES) },
                                onOpenPlannerAndProgress = { navController.navigate(Routes.PLANNER_PROGRESS) },
                                onOpenMockTests = { navigateTopLevel(Routes.PRACTICE) },
                                onOpenConnectHub = { navController.navigate(Routes.CONNECT) { launchSingleTop = true } },
                                onOpenNotifications = { showNotificationsSheet = true },
                                onSelectPlan = { tier ->
                                    mainViewModel.selectSubscriptionPlan(tier)
                                    val planLabels = mapOf(
                                        "MONTHLY" to "Finzo Study Pass (Monthly Preview)",
                                        "QUARTERLY" to "Finzo Study Pass (Quarterly Preview)",
                                        "HALF_YEARLY" to "Finzo Study Pass (Half-Yearly Preview)",
                                        "YEARLY" to "Finzo Study Pass (Annual Preview)"
                                    )
                                    planLabels[tier]?.let { planLabel ->
                                        coachingViewModel.recordOrderReceipt(
                                            planTier = tier,
                                            planName = planLabel,
                                            amountInr = 0,
                                            paymentMethod = "Academic Preview"
                                        )
                                    }
                                },
                                onUpdateProfileDetails = { updatedName, updatedPhoto ->
                                    coachingViewModel.updateProfileDetails(updatedName, updatedPhoto)
                                },
                                onSubmitFeedback = { rating, comment ->
                                    coachingViewModel.submitSupportOrFeedback(
                                        userName = profile?.displayName ?: displayName,
                                        category = "RATING",
                                        rating = rating,
                                        subject = "App Rating ($rating★)",
                                        message = comment
                                    )
                                },
                                onDeleteAccount = {
                                    coachingViewModel.deleteAccountProfile {
                                        Firebase.auth.currentUser?.delete()
                                        signOutUser(credentialManager, scope)
                                    }
                                },
                                onDeleteNote = { noteId -> mainViewModel.deleteNote(noteId) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                                openSubscriptionsSignal = openSubscriptionsSignal
                            )
                        }

                    composable(Routes.ADMIN_PANEL) {
                        val isBlockedNow = !mainViewModel.isMainAdmin &&
                            (isCoAdminBlocked || isCoAdminAccountActive == false || effectiveCoAdminSession == null)
                        AdminPanelScreen(
                            isMainAdmin = mainViewModel.isMainAdmin,
                            mainAdminEmail = mainViewModel.currentAdminEmail,
                            isAccessBlocked = isBlockedNow,
                            coAdminSession = effectiveCoAdminSession,
                            coAdmins = coAdmins,
                            liveClasses = liveClasses,
                            videoLectures = studyMaterials.filter { it.category == "Video Lecture" },
                            allStudyMaterials = studyMaterials,
                            textbooks = textbooks,
                            assessments = assessments,
                            students = allStudents,
                            adminAlerts = adminAlerts,
                            blogs = blogs,
                            activeSubjects = activeSubjects,
                            activeCategories = activeCategories,
                            courseSubjects = courseSubjectsMap,
                            unassignedSubjects = unassignedSubjects,
                            onBackToUserPanel = {
                                mainViewModel.clearBlockedNotice()
                                navController.popBackStack()
                            },
                            onLockCoAdminSession = {
                                mainViewModel.lockCoAdminSession {
                                    navController.popBackStack()
                                }
                            },
                            onCreateCoAdmin = { name, pass, done ->
                                mainViewModel.createCoAdmin(name, pass, done)
                            },
                            onDeleteCoAdmin = { id -> mainViewModel.deleteCoAdmin(id) },
                            onPublishLiveClass = { t, s, cls, tch, sch, zoom, mid, pc, liveNow, thumbUrl, showHome, done ->
                                mainViewModel.publishLiveClass(t, s, cls, tch, sch, zoom, mid, pc, liveNow, thumbUrl, showHome, done)
                            },
                            onUpdateLiveClass = { id, t, s, cls, tch, sch, zoom, mid, pc, liveNow, thumbUrl, showHome, done ->
                                mainViewModel.updateLiveClass(id, t, s, cls, tch, sch, zoom, mid, pc, liveNow, thumbUrl, showHome, done)
                            },
                            onToggleLiveClassStatus = { id, liveNow ->
                                mainViewModel.toggleLiveClassStatus(id, liveNow)
                            },
                            onToggleLiveClassShowOnHome = { id, showHome ->
                                mainViewModel.toggleLiveClassShowOnHome(id, showHome)
                            },
                            onDeleteLiveClass = { id -> mainViewModel.deleteLiveClass(id) },
                            onPublishStudyMaterial = { t, cat, s, cls, ch, d, b, url, mins, prem, allowDl, thumbUrl, showHome, done ->
                                mainViewModel.publishStudyMaterial(t, cat, s, cls, ch, d, b, url, mins, prem, allowDl, thumbUrl, showHome, done)
                            },
                            onUpdateStudyMaterial = { mat, t, cat, s, cls, ch, d, b, url, mins, allowDl, thumbUrl, showHome, done ->
                                mainViewModel.updateStudyMaterial(mat, t, cat, s, cls, ch, d, b, url, mins, allowDl, thumbUrl, showHome, done)
                            },
                            onToggleStudyMaterialShowOnHome = { mat, showHome ->
                                mainViewModel.toggleStudyMaterialShowOnHome(mat, showHome)
                            },
                            onDeleteStudyMaterial = { id -> mainViewModel.deleteStudyMaterial(id) },
                            onPublishTextbook = { title, subj, cls, cat, brd, med, desc, prem, chT, chB, coverUrl, pdfUrl, allowDl, done ->
                                mainViewModel.publishTextbook(title, subj, cls, cat, brd, med, desc, prem, chT, chB, coverUrl, pdfUrl, allowDl, done)
                            },
                            onUpdateTextbook = { book, title, subj, cls, cat, brd, med, desc, prem, coverUrl, pdfUrl, allowDl, done ->
                                mainViewModel.updateTextbook(book, title, subj, cls, cat, brd, med, desc, prem, coverUrl, pdfUrl, allowDl, done)
                            },
                            onDeleteTextbook = { id -> mainViewModel.deleteTextbook(id) },
                            onPublishAssessment = { t, s, cls, m, dur, p, opts, ci, exp, done ->
                                mainViewModel.publishQuickAssessment(t, s, cls, m, dur, p, opts, ci, exp, done)
                            },
                            onUpdateAssessment = { quiz, t, s, cls, dur, instr, done ->
                                mainViewModel.updateAssessmentMeta(quiz, t, s, cls, dur, instr, done)
                            },
                            onDeleteAssessment = { id -> mainViewModel.deleteAssessment(id) },
                            onPublishAnnouncement = { t, b, cat, aud, done ->
                                mainViewModel.publishAnnouncement(t, b, cat, aud, done)
                            },
                            onPublishFullAssessment = { t, s, cls, m, cat, dur, instr, qs, done ->
                                mainViewModel.publishFullAssessment(t, s, cls, m, cat, dur, instr, qs, done)
                            },
                            onPublishBlog = { t, cat, sum, body, authName, mins, done ->
                                coachingViewModel.publishBlogArticle(t, cat, sum, body, authName, mins, done)
                            },
                            onUpdateBlog = { id, t, cat, sum, body, authName, mins, done ->
                                coachingViewModel.updateBlogArticle(id, t, cat, sum, body, authName, mins, done)
                            },
                            onDeleteBlog = { id -> coachingViewModel.deleteBlogArticle(id) },
                            onMarkAlertRead = { id -> coachingViewModel.markAdminAlertRead(id) },
                            onMarkAllAlertsRead = { coachingViewModel.markAllAdminAlertsRead(adminAlerts) },
                            onSaveCourseCatalog = { map, extra -> mainViewModel.saveCourseCatalog(map, extra) },
                            onSaveSubjects = { list -> mainViewModel.saveCatalogSubjects(list) },
                            onSaveCategories = { list -> mainViewModel.saveCatalogCategories(list) },
                            onSyncCatalogToCloud = { mainViewModel.syncStarterCurriculumToCloud() }
                        )
                    }

                    composable(
                        route = Routes.BOOK_DETAIL,
                        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                    ) { entry ->
                        val bookId = entry.arguments?.getString("bookId").orEmpty()
                        LaunchedEffect(bookId) { mainViewModel.selectBookForChapters(bookId) }
                        val book = textbooks.firstOrNull { it.id == bookId } ?: textbooks.first()
                        val chapters = activeChapters.ifEmpty {
                            CurriculumCatalog.starterChaptersByBook[book.id].orEmpty()
                        }
                        val bookProgress = readingProgressList.firstOrNull { it.bookId == book.id }
                        val isSaved = savedMaterials.any { it.materialId == book.id }

                        TextbookDetailScreen(
                            book = book,
                            chapters = chapters,
                            progress = bookProgress,
                            isSaved = isSaved,
                            onBack = { navController.popBackStack() },
                            onToggleSaveBook = {
                                mainViewModel.toggleSavedMaterial(book.id, "BOOK", book.title, book.subject)
                            },
                            onOpenChapter = { chapterId ->
                                navController.navigate(Routes.reader(book.id, chapterId))
                            }
                        )
                    }

                    composable(
                        route = Routes.READER,
                        arguments = listOf(
                            navArgument("bookId") { type = NavType.StringType },
                            navArgument("chapterId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val bookId = entry.arguments?.getString("bookId").orEmpty()
                        val chapterId = entry.arguments?.getString("chapterId").orEmpty()
                        LaunchedEffect(bookId) {
                            mainViewModel.selectBookForChapters(bookId)
                            mainViewModel.recordReadingSessionMinutes(3L)
                        }
                        val book = textbooks.firstOrNull { it.id == bookId } ?: textbooks.first()
                        val chapters = activeChapters.ifEmpty {
                            CurriculumCatalog.starterChaptersByBook[book.id].orEmpty()
                        }
                        val bookProgress = readingProgressList.firstOrNull { it.bookId == book.id }
                        val bookNotes = personalNotes.filter { it.bookId == book.id }

                        TextbookReaderScreen(
                            book = book,
                            chapters = chapters,
                            initialChapterId = chapterId,
                            progress = bookProgress,
                            chapterNotes = bookNotes,
                            onBack = { navController.popBackStack() },
                            onSaveProgress = { ch, pageIdx, completed, bookmarks, highlights ->
                                mainViewModel.saveReadingState(
                                    book = book,
                                    chapter = ch,
                                    pageIndex = pageIdx,
                                    completedChapters = completed,
                                    bookmarkedPages = bookmarks,
                                    highlightedParagraphs = highlights,
                                    totalChaptersInBook = chapters.size.coerceAtLeast(1)
                                )
                            },
                            onAddPersonalNote = { ch, content, excerpt ->
                                mainViewModel.addNote(
                                    bookId = book.id,
                                    bookTitle = book.title,
                                    chapterId = ch.id,
                                    chapterTitle = ch.title,
                                    content = content,
                                    excerpt = excerpt
                                )
                            },
                            onDeleteNote = { noteId -> mainViewModel.deleteNote(noteId) },
                            onExplainParagraph = { subject, paragraph ->
                                aiViewModel.attachParagraphContext(subject, paragraph)
                                navigateTopLevel(Routes.AI_TEACHER)
                            }
                        )
                    }

                    composable(
                        route = Routes.NOTES_VIDEOS,
                        arguments = listOf(navArgument("initialTab") { type = NavType.IntType })
                    ) { entry ->
                        val tab = entry.arguments?.getInt("initialTab") ?: 0
                        StudyMaterialAndVideosScreen(
                            liveClasses = liveClasses,
                            materials = studyMaterials,
                            savedMaterials = savedMaterials,
                            courseSubjects = courseSubjectsMap,
                            activeCategories = activeCategories,
                            initialTab = tab,
                            isPaidUser = isPaidUser,
                            studentName = profile?.displayName ?: displayName,
                            onBack = { navController.popBackStack() },
                            onToggleSave = { mat ->
                                val itemType = if (mat.category == "Video Lecture") "VIDEO" else "NOTE"
                                mainViewModel.toggleSavedMaterial(mat.id, itemType, mat.title, mat.subject)
                            },
                            onOpenPractice = { navigateTopLevel(Routes.PRACTICE) },
                            onOpenSubscriptions = openSubscriptions
                        )
                    }

                    composable(Routes.PLANNER_PROGRESS) {
                        StudyPlannerAndProgressScreen(
                            profile = profile,
                            studyTasks = studyTasks,
                            textbooks = textbooks,
                            readingProgressList = readingProgressList,
                            quizAttempts = quizAttempts,
                            onBack = { navController.popBackStack() },
                            onAddTask = { title, subj, due, mins ->
                                mainViewModel.addStudyTask(title, subj, due, mins)
                            },
                            onToggleTask = { id, done -> mainViewModel.toggleStudyTask(id, done) },
                            onDeleteTask = { id -> mainViewModel.deleteStudyTask(id) }
                        )
                    }

                    composable(Routes.EDIT_PREFERENCES) {
                        var isSavingEdit by remember { mutableStateOf(false) }
                        var editError by remember { mutableStateOf<String?>(null) }
                        OnboardingScreen(
                            existingProfile = profile,
                            googleEmail = email,
                            isEditingFromProfile = true,
                            isMandatoryRegistration = false,
                            courseOptions = activeCategories,
                            subjectOptions = activeSubjects,
                            isSaving = isSavingEdit,
                            errorMessage = editError,
                            onOpenLanguagePicker = onOpenLanguagePicker,
                            onBack = { navController.popBackStack() },
                            onSave = { name, board, cls, med, session, subjects, phone, address, city, state, pincode, guardianPhone, dob ->
                                editError = null
                                isSavingEdit = true
                                mainViewModel.saveAcademicPreferences(
                                    displayName = name,
                                    board = board,
                                    classLevel = cls,
                                    medium = med,
                                    academicSession = session,
                                    subjects = subjects,
                                    phoneNumber = phone,
                                    address = address,
                                    city = city,
                                    state = state,
                                    pincode = pincode,
                                    guardianPhone = guardianPhone,
                                    dateOfBirth = dob,
                                    onError = { err ->
                                        isSavingEdit = false
                                        editError = err
                                    },
                                    onSaved = {
                                        isSavingEdit = false
                                        navController.popBackStack()
                                    }
                                )
                            }
                        )
                    }
                    }
                }
            }
        }
    }

    // Co-Admin Name & Password Login Dialog (triggered by 5 taps on Home Textbook icon)
    if (showCoAdminLoginDialog) {
        CoAdminLoginDialog(
            onDismiss = { showCoAdminLoginDialog = false },
            onSubmit = { name, password, onError ->
                mainViewModel.loginAsCoAdmin(
                    name = name,
                    password = password,
                    onSuccess = {
                        showCoAdminLoginDialog = false
                        navController.navigate(Routes.ADMIN_PANEL) {
                            launchSingleTop = true
                        }
                    },
                    onError = onError
                )
            }
        )
    }

    // Notifications & Announcements Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = AmberAccent)
                    Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge)
                }
                announcements.forEach { ann ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ann.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = ann.targetAudience,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(ann.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(ann.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
