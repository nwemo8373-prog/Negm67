package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.UserRole
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.StoreAdminRepository
import com.example.data.repository.StoreCatalogRepository
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.NajmStarLogo
import com.example.ui.screens.AppDetailsScreen
import com.example.ui.screens.CinematicIntroScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.PublishAppScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.StoreHomeScreen
import com.example.ui.theme.MetallicBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NajmStoreTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalPurple
import com.example.ui.viewmodel.NajmStoreViewModel

object NajmRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val DOWNLOADS = "downloads"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val APP_DETAILS = "app/{appId}"
    const val OWNER_DASHBOARD = "owner_dashboard"
    const val PUBLISH_APP = "publish_app?appId={appId}"

    fun appDetails(appId: String) = "app/$appId"
    fun publishApp(appId: String? = null) =
        if (appId.isNullOrBlank()) "publish_app" else "publish_app?appId=$appId"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

class MainActivity : ComponentActivity() {

    private var pendingDeepLinkTarget by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        pendingDeepLinkTarget = extractDeepLinkTarget(intent)

        val appCtx = applicationContext
        FirebaseConfigHelper.ensureInitialized(appCtx)
        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = FirebaseConfigHelper.getFirestoreOrNull(appCtx)
                val auth = FirebaseConfigHelper.getAuthOrNull(appCtx)
                val storage = FirebaseConfigHelper.getStorageOrNull(appCtx)
                return NajmStoreViewModel(
                    appContext = appCtx,
                    prefsRepo = PreferencesRepository(appCtx),
                    catalogRepo = StoreCatalogRepository(db, auth),
                    adminRepo = StoreAdminRepository(db, auth, storage),
                    auth = auth
                ) as T
            }
        }

        setContent {
            val viewModel: NajmStoreViewModel = viewModel(factory = viewModelFactory)
            val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.attemptAutoSignIn()
            }

            NajmStoreTheme(languageCode = languageCode) {
                NajmStoreRootApp(
                    viewModel = viewModel,
                    deepLinkTarget = pendingDeepLinkTarget,
                    onConsumeDeepLink = { pendingDeepLinkTarget = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkTarget(intent)?.let { pendingDeepLinkTarget = it }
    }

    private fun extractDeepLinkTarget(intent: Intent?): String? {
        val data: Uri = intent?.data ?: return null
        return when {
            data.scheme == "najmstore" && data.host == "app" -> {
                data.lastPathSegment?.takeIf { it.isNotBlank() }
            }
            (data.scheme == "https" || data.scheme == "http") &&
                (data.host == "gen-lang-client-0776019211.web.app" ||
                    data.host == "gen-lang-client-0776019211.firebaseapp.com" ||
                    data.host?.endsWith("github.io") == true) -> {
                val fragment = data.fragment.orEmpty()
                val fragAppMatch = Regex("""/?app/([^/?#]+)""").find(fragment)
                val segments = data.pathSegments
                val appIdx = segments.indexOf("app")
                when {
                    fragAppMatch != null -> fragAppMatch.groupValues[1].takeIf { it.isNotBlank() }
                    appIdx >= 0 && appIdx + 1 < segments.size -> segments[appIdx + 1].takeIf { it.isNotBlank() }
                    else -> "__home__"
                }
            }
            else -> null
        }
    }
}

@Composable
fun NajmStoreRootApp(
    viewModel: NajmStoreViewModel,
    deepLinkTarget: String?,
    onConsumeDeepLink: () -> Unit,
    skipIntroImmediately: Boolean = false
) {
    var showIntro by remember { mutableStateOf(!skipIntroImmediately && deepLinkTarget == null) }

    AnimatedContent(
        targetState = showIntro,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "intro_to_store"
    ) { isIntroVisible ->
        if (isIntroVisible) {
            CinematicIntroScreen(
                onFinished = { showIntro = false }
            )
        } else {
            NajmMainShell(
                viewModel = viewModel,
                deepLinkTarget = deepLinkTarget,
                onConsumeDeepLink = onConsumeDeepLink
            )
        }
    }
}

@Composable
private fun NajmMainShell(
    viewModel: NajmStoreViewModel,
    deepLinkTarget: String?,
    onConsumeDeepLink: () -> Unit
) {
    val strings = LocalNajmStrings.current
    val hostActivity = LocalContext.current as? Activity
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val publishedApps by viewModel.publishedApps.collectAsStateWithLifecycle()
    val manageableApps by viewModel.manageableApps.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val effectiveRole by viewModel.effectiveRole.collectAsStateWithLifecycle()
    val isBootstrappedOwner by viewModel.isBootstrappedOwner.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val downloadHistory by viewModel.downloadHistory.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val commercialRequests by viewModel.commercialRequests.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val staffRoles by viewModel.staffRoles.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val selectedReviews by viewModel.selectedAppReviews.collectAsStateWithLifecycle()
    val selectedVersions by viewModel.selectedAppVersions.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val minRating by viewModel.minRatingFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val apkInspection by viewModel.apkInspection.collectAsStateWithLifecycle()
    val isInspectingApk by viewModel.isInspectingApk.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val notifyNewApps by viewModel.notifyNewApps.collectAsStateWithLifecycle()
    val notifyUpdates by viewModel.notifyUpdates.collectAsStateWithLifecycle()
    val notifyPromos by viewModel.notifyPromos.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(deepLinkTarget) {
        val target = deepLinkTarget ?: return@LaunchedEffect
        when (target) {
            "__home__" -> navController.navigate(NajmRoutes.HOME) { launchSingleTop = true }
            "__owner_dashboard__" -> {
                if (effectiveRole != UserRole.USER) {
                    navController.navigate(NajmRoutes.OWNER_DASHBOARD) { launchSingleTop = true }
                } else {
                    navController.navigate(NajmRoutes.PROFILE) { launchSingleTop = true }
                }
            }
            else -> navController.navigate(NajmRoutes.appDetails(target)) { launchSingleTop = true }
        }
        onConsumeDeepLink()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topLevelTabs = remember(strings, notifications.size) {
        listOf(
            NavTabItem(NajmRoutes.HOME, strings.navHome, Icons.Filled.Home, "nav_home"),
            NavTabItem(NajmRoutes.SEARCH, strings.navSearch, Icons.Filled.Search, "nav_search"),
            NavTabItem(NajmRoutes.DOWNLOADS, strings.navDownloads, Icons.Filled.Download, "nav_downloads"),
            NavTabItem(
                NajmRoutes.NOTIFICATIONS,
                strings.navNotifications,
                Icons.Filled.Notifications,
                "nav_notifications",
                badgeCount = notifications.size
            ),
            NavTabItem(NajmRoutes.PROFILE, strings.navProfile, Icons.Filled.Person, "nav_profile")
        )
    }

    val showNavigationChrome = currentRoute in topLevelTabs.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && showNavigationChrome) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = MetallicSilver,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    header = {
                        Spacer(Modifier.height(12.dp))
                        NajmStarLogo(modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(16.dp))
                    }
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (tab.badgeCount > 0) {
                                            Badge(containerColor = RoyalPurple) {
                                                Text(tab.badgeCount.coerceAtMost(99).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NeonCyan,
                                selectedTextColor = NeonCyan,
                                unselectedIconColor = MetallicMuted,
                                unselectedTextColor = MetallicMuted,
                                indicatorColor = RoyalPurple.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                containerColor = ObsidianBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && showNavigationChrome) {
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, MetallicBorder),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                contentColor = MetallicSilver
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(tab.route) },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (tab.badgeCount > 0) {
                                                        Badge(containerColor = RoyalPurple) {
                                                            Text(tab.badgeCount.coerceAtMost(99).toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = NeonCyan,
                                            selectedTextColor = NeonCyan,
                                            unselectedIconColor = MetallicMuted,
                                            unselectedTextColor = MetallicMuted,
                                            indicatorColor = RoyalPurple.copy(alpha = 0.32f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = NajmRoutes.HOME,
                        modifier = Modifier
                            .widthIn(max = 980.dp)
                            .fillMaxSize()
                    ) {
                        composable(NajmRoutes.HOME) {
                            StoreHomeScreen(
                                apps = publishedApps,
                                categories = categories,
                                config = storeConfig,
                                isFirebaseReady = viewModel.isFirebaseReady,
                                firebaseProjectId = viewModel.firebaseProjectId,
                                isSignedIn = currentUser != null,
                                effectiveRole = effectiveRole,
                                unreadNotificationsCount = notifications.size,
                                userPhotoUrl = userProfile?.photoUrl ?: currentUser?.photoUrl?.toString(),
                                onOpenSearch = { navigateTopLevel(NajmRoutes.SEARCH) },
                                onOpenApp = { appId -> navController.navigate(NajmRoutes.appDetails(appId)) },
                                onOpenNotifications = { navigateTopLevel(NajmRoutes.NOTIFICATIONS) },
                                onOpenProfile = { navigateTopLevel(NajmRoutes.PROFILE) },
                                onOpenPublishApp = { navController.navigate(NajmRoutes.publishApp()) },
                                onQuickGoogleAuth = { createNew ->
                                    hostActivity?.let { act ->
                                        viewModel.signInWithGoogle(act, createNewAccount = createNew)
                                    }
                                },
                                onInitializeCloudStore = viewModel::seedStoreDefaults
                            )
                        }

                        composable(NajmRoutes.SEARCH) {
                            SmartSearchScreen(
                                apps = publishedApps,
                                categories = categories,
                                query = searchQuery,
                                selectedCategoryId = selectedCategoryId,
                                minRating = minRating,
                                sortOption = sortOption,
                                recentSearches = recentSearches,
                                onQueryChange = viewModel::updateSearch,
                                onCommitSearch = viewModel::commitSearchQuery,
                                onClearRecentSearches = viewModel::clearRecentSearches,
                                onCategorySelect = viewModel::setCategoryFilter,
                                onMinRatingSelect = viewModel::setMinRatingFilter,
                                onSortChange = viewModel::setSortOption,
                                onOpenApp = { appId -> navController.navigate(NajmRoutes.appDetails(appId)) }
                            )
                        }

                        composable(NajmRoutes.DOWNLOADS) {
                            DownloadsScreen(
                                activeDownloads = activeDownloads,
                                history = downloadHistory,
                                apps = publishedApps,
                                onRetryDownload = viewModel::startAppDownload,
                                onCancelDownload = viewModel::cancelDownload,
                                onRemoveActive = viewModel::removeActiveDownload,
                                onDeleteHistory = viewModel::deleteHistoryItem,
                                onOpenApp = { appId -> navController.navigate(NajmRoutes.appDetails(appId)) },
                                onShowMessage = viewModel::showMessage
                            )
                        }

                        composable(NajmRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                isSignedIn = currentUser != null,
                                isOwner = isBootstrappedOwner,
                                onOpenApp = { appId -> navController.navigate(NajmRoutes.appDetails(appId)) },
                                onOpenOwnerDashboard = { navController.navigate(NajmRoutes.OWNER_DASHBOARD) },
                                onRequireSignIn = { navigateTopLevel(NajmRoutes.PROFILE) }
                            )
                        }

                        composable(NajmRoutes.PROFILE) {
                            ProfileAndSettingsScreen(
                                currentUser = currentUser,
                                userProfile = userProfile,
                                effectiveRole = effectiveRole,
                                apps = publishedApps,
                                commercialRequests = commercialRequests,
                                storeConfig = storeConfig,
                                isFirebaseReady = viewModel.isFirebaseReady,
                                firebaseProjectId = viewModel.firebaseProjectId,
                                firestoreDatabaseId = viewModel.firestoreDatabaseId,
                                isGoogleSignInReady = viewModel.isGoogleSignInReady,
                                authLoading = authLoading,
                                notifyNewApps = notifyNewApps,
                                notifyUpdates = notifyUpdates,
                                notifyPromos = notifyPromos,
                                onSignInGoogle = { act -> viewModel.signInWithGoogle(act, createNewAccount = false) },
                                onCreateAccountGoogle = { act -> viewModel.signInWithGoogle(act, createNewAccount = true) },
                                onSignInEmail = viewModel::signInWithEmail,
                                onRegisterEmail = viewModel::registerWithEmail,
                                onResetPassword = viewModel::resetPassword,
                                onResendVerification = viewModel::resendVerificationEmail,
                                onRefreshVerification = viewModel::refreshUserVerification,
                                onSignOut = viewModel::signOut,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onUpdateNotifPrefs = viewModel::updateNotificationPrefs,
                                onSubmitCommercialRequest = viewModel::submitCommercialAccountApplication,
                                onOpenApp = { appId -> navController.navigate(NajmRoutes.appDetails(appId)) },
                                onOpenOwnerDashboard = { navController.navigate(NajmRoutes.OWNER_DASHBOARD) },
                                onShowMessage = viewModel::showMessage
                            )
                        }

                        composable(
                            route = NajmRoutes.APP_DETAILS,
                            arguments = listOf(navArgument("appId") { type = NavType.StringType })
                        ) { entry ->
                            val appId = entry.arguments?.getString("appId") ?: ""
                            val targetApp = remember(appId, publishedApps, manageableApps) {
                                publishedApps.firstOrNull { it.id == appId }
                                    ?: manageableApps.firstOrNull { it.id == appId }
                            }
                            if (targetApp == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GlassCard {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (strings.isArabic) "التطبيق غير متاح حالياً" else "Application not found or unpublished",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White
                                            )
                                            Spacer(Modifier.height(12.dp))
                                            NajmGlowButton(
                                                text = if (strings.isArabic) "العودة للمتجر" else "Back to Store",
                                                onClick = { navController.popBackStack() }
                                            )
                                        }
                                    }
                                }
                            } else {
                                val similar = remember(targetApp, publishedApps) {
                                    publishedApps.filter { it.id != targetApp.id && it.categoryId == targetApp.categoryId }
                                        .ifEmpty { publishedApps.filter { it.id != targetApp.id }.take(6) }
                                }
                                val isFav = targetApp.id in (userProfile?.favoriteAppIds ?: emptyList())
                                AppDetailsScreen(
                                    app = targetApp,
                                    similarApps = similar,
                                    reviews = selectedReviews,
                                    versions = selectedVersions,
                                    activeDownload = activeDownloads[targetApp.id],
                                    isFavorite = isFav,
                                    currentUid = currentUser?.uid,
                                    onBack = { navController.popBackStack() },
                                    onObserveDetails = viewModel::observeAppDetails,
                                    onToggleFavorite = { viewModel.toggleFavorite(targetApp.id) },
                                    onDownloadOrUpdate = { viewModel.startAppDownload(targetApp) },
                                    onCancelDownload = { viewModel.cancelDownload(targetApp.id) },
                                    onSubmitReview = { rating, comment -> viewModel.submitReview(targetApp, rating, comment) },
                                    onDeleteOwnReview = { viewModel.deleteOwnReview(targetApp.id) },
                                    onReport = viewModel::reportContent,
                                    onOpenApp = { id -> navController.navigate(NajmRoutes.appDetails(id)) },
                                    onRequireSignIn = { navigateTopLevel(NajmRoutes.PROFILE) },
                                    onShowMessage = viewModel::showMessage
                                )
                            }
                        }

                        composable(NajmRoutes.OWNER_DASHBOARD) {
                            val dashboardApps = if (effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN) {
                                (manageableApps + publishedApps).distinctBy { it.id }
                            } else {
                                manageableApps
                            }
                            OwnerDashboardScreen(
                                effectiveRole = effectiveRole,
                                apps = dashboardApps,
                                users = allUsers,
                                staffRoles = staffRoles,
                                commercialRequests = commercialRequests,
                                adminLogs = adminLogs,
                                reports = reports,
                                categories = categories,
                                storeConfig = storeConfig,
                                onBack = { navController.popBackStack() },
                                onOpenPublishNew = { appToEdit ->
                                    navController.navigate(NajmRoutes.publishApp(appToEdit?.id))
                                },
                                onUpdateAppVisibility = viewModel::updateAppStatusOrSection,
                                onDeleteApp = viewModel::deleteApp,
                                onReviewCommercial = viewModel::reviewCommercialRequest,
                                onAssignRole = viewModel::assignRole,
                                onUpdateUserStatus = viewModel::updateUserStatus,
                                onBroadcastNotification = viewModel::broadcastNotification,
                                onSeedDefaults = viewModel::seedStoreDefaults,
                                onSaveCategory = viewModel::saveCategory,
                                onSaveStoreConfig = viewModel::saveStoreConfig,
                                onResolveReport = viewModel::resolveReport
                            )
                        }

                        composable(
                            route = NajmRoutes.PUBLISH_APP,
                            arguments = listOf(
                                navArgument("appId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val editAppId = entry.arguments?.getString("appId")
                            val existingApp = remember(editAppId, manageableApps, publishedApps) {
                                if (editAppId.isNullOrBlank()) null
                                else manageableApps.firstOrNull { it.id == editAppId }
                                    ?: publishedApps.firstOrNull { it.id == editAppId }
                            }
                            PublishAppScreen(
                                existingApp = existingApp,
                                categories = categories,
                                apkInspection = apkInspection,
                                isInspectingApk = isInspectingApk,
                                uploadProgress = uploadProgress,
                                onInspectApkUri = viewModel::inspectSelectedApk,
                                onClearInspection = viewModel::clearApkInspection,
                                onPublish = { draft, apkUri, iconUri, bannerUri, shots, existingId, notify ->
                                    viewModel.publishApp(
                                        appDraft = draft,
                                        apkUri = apkUri,
                                        customIconUri = iconUri,
                                        bannerUri = bannerUri,
                                        screenshotUris = shots,
                                        updateExistingAppId = existingId,
                                        sendLaunchNotification = notify,
                                        onPublished = { navController.popBackStack() }
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
