package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apk.ApkDownloaderAndInstaller
import com.example.apk.ApkInspector
import com.example.data.firebase.AuthManager
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.ActiveDownloadState
import com.example.data.model.AdminLog
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppReview
import com.example.data.model.AppVersion
import com.example.data.model.CommercialRequest
import com.example.data.model.ContentReport
import com.example.data.model.DownloadPhase
import com.example.data.model.DownloadRecord
import com.example.data.model.ParsedApkMetadata
import com.example.data.model.StaffRole
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.data.model.StoreConfig
import com.example.data.model.StoreNotification
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.StoreAdminRepository
import com.example.data.repository.StoreCatalogRepository
import com.example.notifications.NajmMessagingService
import com.example.notifications.NajmNotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOption {
    POPULAR, NEWEST, UPDATED, RATING
}

@OptIn(ExperimentalCoroutinesApi::class)
class NajmStoreViewModel(
    private val appContext: Context,
    private val prefsRepo: PreferencesRepository,
    private val catalogRepo: StoreCatalogRepository,
    private val adminRepo: StoreAdminRepository,
    private val auth: FirebaseAuth?
) : ViewModel() {

    val isFirebaseReady: Boolean = FirebaseConfigHelper.isFirebaseInitialized(appContext)
    val isGoogleSignInReady: Boolean = FirebaseConfigHelper.isGoogleSignInConfigured(appContext)
    val firebaseProjectId: String? = FirebaseConfigHelper.getProjectId(appContext)
    val firestoreDatabaseId: String? = FirebaseConfigHelper.getFirestoreDatabaseId(appContext)

    val languageCode: StateFlow<String> = prefsRepo.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ar")

    val notifyNewApps: StateFlow<Boolean> = prefsRepo.notifyNewAppsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifyUpdates: StateFlow<Boolean> = prefsRepo.notifyUpdatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notifyPromos: StateFlow<Boolean> = prefsRepo.notifyPromosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val recentSearches: StateFlow<List<String>> = prefsRepo.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUser: StateFlow<FirebaseUser?> = AuthManager.authStateFlow(auth)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), auth?.currentUser)

    val publishedApps: StateFlow<List<StoreApp>> = catalogRepo.observePublishedApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<StoreCategory>> = catalogRepo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreCatalogRepository.defaultCategoriesFallback())

    val storeConfig: StateFlow<StoreConfig> = catalogRepo.observeStoreConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreConfig())

    val userProfile: StateFlow<UserProfile?> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(null) else catalogRepo.observeUserProfile(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val staffRole: StateFlow<StaffRole?> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(null) else catalogRepo.observeStaffRole(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val effectiveRole: StateFlow<UserRole> = combine(currentUser, userProfile, staffRole) { user, profile, staff ->
        when {
            user != null && StoreCatalogRepository.isBootstrappedOwnerEmail(user.email, user.isEmailVerified) ->
                UserRole.OWNER
            staff != null -> UserRole.fromKey(staff.role)
            profile != null -> profile.resolvedRole()
            else -> UserRole.USER
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserRole.USER)

    val isBootstrappedOwner: StateFlow<Boolean> = currentUser
        .flatMapLatest { user ->
            flowOf(user != null && StoreCatalogRepository.isBootstrappedOwnerEmail(user.email, user.isEmailVerified))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val notifications: StateFlow<List<StoreNotification>> = combine(currentUser, isBootstrappedOwner) { user, isOwner ->
        user to isOwner
    }.flatMapLatest { (user, isOwner) ->
        if (user == null) flowOf(emptyList())
        else catalogRepo.observeNotificationsForUser(user.uid, isOwner)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadHistory: StateFlow<List<DownloadRecord>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else catalogRepo.observeUserDownloads(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val commercialRequests: StateFlow<List<CommercialRequest>> = combine(currentUser, isBootstrappedOwner) { u, o -> u to o }
        .flatMapLatest { (user, isOwner) ->
            if (user == null) flowOf(emptyList()) else adminRepo.observeCommercialRequests(user.uid, isOwner)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val manageableApps: StateFlow<List<StoreApp>> = combine(currentUser, effectiveRole, isBootstrappedOwner) { u, r, o ->
        Triple(u, r, o)
    }.flatMapLatest { (user, role, isOwner) ->
        if (user == null || role == UserRole.USER) flowOf(emptyList())
        else adminRepo.observeManageableApps(user.uid, isOwner)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserProfile>> = isBootstrappedOwner
        .flatMapLatest { adminRepo.observeAllUsers(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffRoles: StateFlow<List<StaffRole>> = isBootstrappedOwner
        .flatMapLatest { adminRepo.observeStaffRoles(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminLogs: StateFlow<List<AdminLog>> = combine(currentUser, effectiveRole, isBootstrappedOwner) { u, r, o ->
        Triple(u, r, o)
    }.flatMapLatest { (user, role, isOwner) ->
        if (user == null || role == UserRole.USER) flowOf(emptyList())
        else adminRepo.observeAdminLogs(user.uid, isOwner)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ContentReport>> = combine(currentUser, isBootstrappedOwner) { u, o -> u to o }
        .flatMapLatest { (user, isOwner) ->
            if (user == null) flowOf(emptyList()) else adminRepo.observeReports(user.uid, isOwner)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeDownloads = MutableStateFlow<Map<String, ActiveDownloadState>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, ActiveDownloadState>> = _activeDownloads.asStateFlow()
    private val downloadJobs = mutableMapOf<String, Job>()

    private val _selectedAppReviews = MutableStateFlow<List<AppReview>>(emptyList())
    val selectedAppReviews: StateFlow<List<AppReview>> = _selectedAppReviews.asStateFlow()
    private val _selectedAppVersions = MutableStateFlow<List<AppVersion>>(emptyList())
    val selectedAppVersions: StateFlow<List<AppVersion>> = _selectedAppVersions.asStateFlow()
    private var appDetailJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _minRatingFilter = MutableStateFlow(0)
    val minRatingFilter: StateFlow<Int> = _minRatingFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.POPULAR)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _apkInspection = MutableStateFlow<ParsedApkMetadata?>(null)
    val apkInspection: StateFlow<ParsedApkMetadata?> = _apkInspection.asStateFlow()

    private val _isInspectingApk = MutableStateFlow(false)
    val isInspectingApk: StateFlow<Boolean> = _isInspectingApk.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        NajmNotificationHelper.ensureChannels(appContext)
        // Ensure Firestore user document exists & sync FCM token/topics on sign in
        viewModelScope.launch {
            currentUser.collectLatest { user ->
                if (user != null) {
                    catalogRepo.ensureUserProfile(user)
                    val owner = StoreCatalogRepository.isBootstrappedOwnerEmail(user.email, user.isEmailVerified)
                    NajmMessagingService.syncTokenAndSubscriptions(appContext, catalogRepo, owner)
                }
            }
        }
        // Dispatch rich system notifications for incoming unseen Firestore notifications
        viewModelScope.launch {
            combine(
                notifications,
                prefsRepo.seenNotificationIdsFlow,
                languageCode,
                notifyNewApps,
                notifyUpdates
            ) { list, seen, lang, allowNew, allowUpdates ->
                Triple(list, seen, Triple(lang, allowNew, allowUpdates))
            }.collectLatest { (list, seen, cfg) ->
                val (lang, allowNew, allowUpdates) = cfg
                val isArabic = lang == "ar"
                val unseen = list.filter { it.id.isNotBlank() && it.id !in seen }
                for (notif in unseen.take(3)) {
                    val allowed = when (notif.type) {
                        "new_app" -> allowNew
                        "app_update" -> allowUpdates
                        else -> true
                    }
                    prefsRepo.markNotificationSeen(notif.id)
                    if (allowed) {
                        NajmNotificationHelper.showRichStoreNotification(appContext, notif, isArabic)
                    }
                }
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun attemptAutoSignIn() {
        AuthManager.attemptAutoSignIn(
            context = appContext,
            auth = auth,
            scope = viewModelScope,
            onAuthSuccess = { user ->
                viewModelScope.launch { catalogRepo.ensureUserProfile(user) }
            },
            onUnauthenticated = {}
        )
    }

    fun signInWithGoogle(activity: Activity, createNewAccount: Boolean = false) {
        _authLoading.value = true
        val isArabic = languageCode.value == "ar"
        AuthManager.signInWithGoogleInteractive(
            activity = activity,
            auth = auth,
            scope = viewModelScope,
            createNewAccountPrompt = createNewAccount,
            isArabic = isArabic,
            onAuthSuccess = { user ->
                viewModelScope.launch {
                    catalogRepo.ensureUserProfile(user)
                    _authLoading.value = false
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "مرحباً بك في متجر نجم، ${user.displayName ?: user.email ?: ""}"
                    } else {
                        "Welcome to Najm Store, ${user.displayName ?: user.email ?: ""}"
                    }
                }
            },
            onAuthCancelled = {
                _authLoading.value = false
            },
            onAuthError = { err ->
                _authLoading.value = false
                _statusBanner.value = err
            }
        )
    }

    fun signInWithEmail(email: String, password: String) {
        _authLoading.value = true
        AuthManager.signInWithEmail(
            auth = auth,
            email = email,
            password = password,
            scope = viewModelScope,
            isArabic = languageCode.value == "ar",
            onSuccess = { user ->
                viewModelScope.launch {
                    catalogRepo.ensureUserProfile(user)
                    _authLoading.value = false
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "مرحباً بك في متجر نجم، ${user.displayName ?: user.email ?: ""}"
                    } else {
                        "Welcome to Najm Store, ${user.displayName ?: user.email ?: ""}"
                    }
                }
            },
            onError = { err ->
                _authLoading.value = false
                _statusBanner.value = err
            }
        )
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        _authLoading.value = true
        AuthManager.registerWithEmail(
            auth = auth,
            displayName = displayName,
            email = email,
            password = password,
            scope = viewModelScope,
            isArabic = languageCode.value == "ar",
            onSuccess = { user ->
                viewModelScope.launch {
                    catalogRepo.ensureUserProfile(user)
                    _authLoading.value = false
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "تم إنشاء الحساب وإرسال رابط التفعيل لبريدك الإلكتروني"
                    } else {
                        "Account created & verification email sent"
                    }
                }
            },
            onError = { err ->
                _authLoading.value = false
                _statusBanner.value = err
            }
        )
    }

    fun resetPassword(email: String) {
        AuthManager.sendPasswordReset(
            auth = auth,
            email = email,
            scope = viewModelScope,
            isArabic = languageCode.value == "ar",
            onSuccess = {
                _statusBanner.value = if (languageCode.value == "ar") {
                    "تم إرسال رابط استعادة كلمة المرور إلى بريدك"
                } else {
                    "Password reset email sent"
                }
            },
            onError = { _statusBanner.value = it }
        )
    }

    fun resendVerificationEmail() {
        AuthManager.sendVerificationEmail(
            auth = auth,
            scope = viewModelScope,
            isArabic = languageCode.value == "ar",
            onSuccess = {
                _statusBanner.value = if (languageCode.value == "ar") {
                    "تم إعادة إرسال رسالة تأكيد البريد الإلكتروني"
                } else {
                    "Verification email resent"
                }
            },
            onError = { _statusBanner.value = it }
        )
    }

    fun refreshUserVerification() {
        AuthManager.reloadUser(auth, viewModelScope) { refreshed ->
            _statusBanner.value = if (refreshed?.isEmailVerified == true) {
                if (languageCode.value == "ar") "تم تأكيد بريدك الإلكتروني بنجاح" else "Email verified successfully"
            } else {
                if (languageCode.value == "ar") "لم يتم تأكيد البريد بعد؛ تحقق من صندوق الوارد" else "Not verified yet; please check your inbox"
            }
        }
    }

    fun signOut() {
        AuthManager.signOut(appContext, auth, viewModelScope) {
            _statusBanner.value = if (languageCode.value == "ar") "تم تسجيل الخروج" else "Signed out"
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (languageCode.value == "ar") "en" else "ar"
            prefsRepo.setLanguage(next)
            catalogRepo.syncUserPreferences(
                language = next,
                notifyEnabled = true,
                notifyNewApps = notifyNewApps.value,
                notifyUpdates = notifyUpdates.value,
                notifyPromos = notifyPromos.value
            )
        }
    }

    fun updateNotificationPrefs(newApps: Boolean, updates: Boolean, promos: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationPreferences(newApps, updates, promos)
            catalogRepo.syncUserPreferences(
                language = languageCode.value,
                notifyEnabled = newApps || updates || promos,
                notifyNewApps = newApps,
                notifyUpdates = updates,
                notifyPromos = promos
            )
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String) {
        viewModelScope.launch { prefsRepo.addRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { prefsRepo.clearRecentSearches() }
    }

    fun setCategoryFilter(catId: String?) {
        _selectedCategoryId.value = catId
    }

    fun setMinRatingFilter(stars: Int) {
        _minRatingFilter.value = stars
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun observeAppDetails(appId: String) {
        appDetailJob?.cancel()
        appDetailJob = viewModelScope.launch {
            launch {
                catalogRepo.observeReviews(appId).collectLatest { _selectedAppReviews.value = it }
            }
            launch {
                catalogRepo.observeAppVersions(appId).collectLatest { _selectedAppVersions.value = it }
            }
        }
    }

    fun getInstallStatus(app: StoreApp): AppInstallStatus =
        ApkDownloaderAndInstaller.inspectInstalledStatus(appContext, app)

    fun startAppDownload(app: StoreApp) {
        val url = app.apkUrl
        if (url.isNullOrBlank()) {
            _statusBanner.value = if (languageCode.value == "ar") {
                "لم يتم إرفاق رابط APK لهذا التطبيق بعد"
            } else {
                "No downloadable APK attached to this listing yet"
            }
            return
        }

        downloadJobs[app.id]?.cancel()
        val job = viewModelScope.launch {
            _activeDownloads.update { map ->
                map + (app.id to ActiveDownloadState(
                    appId = app.id,
                    appTitle = app.displayTitle(languageCode.value == "ar"),
                    packageName = app.packageName,
                    versionCode = app.latestVersionCode,
                    versionName = app.latestVersionName,
                    fileSizeBytes = app.fileSizeBytes,
                    phase = DownloadPhase.DOWNLOADING
                ))
            }

            val result = ApkDownloaderAndInstaller.downloadAndVerifyApk(
                context = appContext,
                appId = app.id,
                versionCode = app.latestVersionCode,
                downloadUrl = url,
                expectedSha256 = app.sha256,
                onProgress = { downloaded, total ->
                    val denom = if (total > 0) total else app.fileSizeBytes.coerceAtLeast(1L)
                    val pct = (downloaded.toFloat() / denom.toFloat()).coerceIn(0f, 0.99f)
                    _activeDownloads.update { map ->
                        val prev = map[app.id] ?: return@update map
                        map + (app.id to prev.copy(
                            downloadedBytes = downloaded,
                            fileSizeBytes = if (total > 0) total else prev.fileSizeBytes,
                            progress = pct,
                            phase = if (pct > 0.97f) DownloadPhase.VERIFYING_SHA256 else DownloadPhase.DOWNLOADING
                        ))
                    }
                }
            )

            result.fold(
                onSuccess = { (file, sha256) ->
                    _activeDownloads.update { map ->
                        val prev = map[app.id] ?: return@update map
                        map + (app.id to prev.copy(
                            progress = 1f,
                            phase = DownloadPhase.READY_TO_INSTALL,
                            localFilePath = file.absolutePath,
                            verifiedSha256 = sha256
                        ))
                    }
                    catalogRepo.recordDownloadAndIncrement(app, "completed")
                },
                onFailure = { err ->
                    _activeDownloads.update { map ->
                        val prev = map[app.id] ?: return@update map
                        map + (app.id to prev.copy(
                            phase = DownloadPhase.FAILED,
                            errorMessage = err.localizedMessage ?: "Download failed"
                        ))
                    }
                    catalogRepo.recordDownloadAndIncrement(app, "failed")
                }
            )
        }
        downloadJobs[app.id] = job
    }

    fun cancelDownload(appId: String) {
        downloadJobs[appId]?.cancel()
        downloadJobs.remove(appId)
        _activeDownloads.update { map ->
            val prev = map[appId] ?: return@update map
            map + (appId to prev.copy(phase = DownloadPhase.CANCELLED))
        }
    }

    fun removeActiveDownload(appId: String) {
        downloadJobs[appId]?.cancel()
        downloadJobs.remove(appId)
        _activeDownloads.update { it - appId }
    }

    fun deleteHistoryItem(downloadId: String) {
        viewModelScope.launch { catalogRepo.deleteDownloadRecord(downloadId) }
    }

    fun toggleFavorite(appId: String) {
        viewModelScope.launch {
            val currentFavs = userProfile.value?.favoriteAppIds ?: emptyList()
            catalogRepo.toggleFavorite(appId, currentFavs).onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun submitReview(app: StoreApp, rating: Int, comment: String) {
        viewModelScope.launch {
            catalogRepo.submitReview(app, rating, comment).fold(
                onSuccess = {
                    _statusBanner.value = if (languageCode.value == "ar") "تم نشر تقييمك بنجاح" else "Review published"
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun deleteOwnReview(appId: String) {
        viewModelScope.launch {
            catalogRepo.deleteOwnReview(appId).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            catalogRepo.reportContent(targetType, targetId, reason).fold(
                onSuccess = {
                    _statusBanner.value = if (languageCode.value == "ar") "تم إرسال البلاغ للمراجعة" else "Report submitted"
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun inspectSelectedApk(uri: Uri) {
        viewModelScope.launch {
            _isInspectingApk.value = true
            _apkInspection.value = ApkInspector.inspectUri(appContext, uri)
            _isInspectingApk.value = false
        }
    }

    fun clearApkInspection() {
        _apkInspection.value = null
    }

    fun publishApp(
        appDraft: StoreApp,
        apkUri: Uri?,
        customIconUri: Uri?,
        bannerUri: Uri?,
        screenshotUris: List<Uri>,
        updateExistingAppId: String?,
        sendLaunchNotification: Boolean,
        onPublished: () -> Unit
    ) {
        viewModelScope.launch {
            _uploadProgress.value = 0.05f
            val res = adminRepo.uploadApkAndPublishApp(
                context = appContext,
                appDraft = appDraft,
                apkUri = apkUri,
                extractedIcon = _apkInspection.value?.iconBitmap,
                customIconUri = customIconUri,
                bannerUri = bannerUri,
                screenshotUris = screenshotUris,
                isUpdateExistingAppId = updateExistingAppId,
                sendLaunchNotification = sendLaunchNotification,
                onUploadProgress = { _uploadProgress.value = it }
            )
            _uploadProgress.value = null
            res.fold(
                onSuccess = {
                    _apkInspection.value = null
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "تم حفظ ونشر التطبيق بنجاح"
                    } else {
                        "Application published successfully"
                    }
                    onPublished()
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun submitCommercialAccountApplication(
        email: String,
        emailConfirmed: Boolean,
        phoneNumber: String,
        businessName: String,
        contactName: String,
        businessBio: String,
        avatarUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            adminRepo.submitCommercialAccountRequest(
                email = email,
                emailConfirmed = emailConfirmed,
                phoneNumber = phoneNumber,
                businessName = businessName,
                contactName = contactName,
                businessBio = businessBio,
                avatarUri = avatarUri
            ).fold(
                onSuccess = {
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "تم إرسال طلب الحساب التجاري وإشعار المالك للمراجعة"
                    } else {
                        "Commercial account application sent to owner"
                    }
                    onSuccess()
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun reviewCommercialRequest(req: CommercialRequest, approve: Boolean, note: String) {
        viewModelScope.launch {
            adminRepo.reviewCommercialRequest(req, approve, note).fold(
                onSuccess = {
                    _statusBanner.value = if (approve) "تم توثيق الحساب التجاري بنجاح" else "تم رفض الطلب"
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun updateAppStatusOrSection(
        appId: String,
        status: String? = null,
        sectionTag: String? = null,
        pinnedHome: Boolean? = null,
        featuredApp: Boolean? = null
    ) {
        viewModelScope.launch {
            adminRepo.updateAppStatusOrSection(appId, status, sectionTag, pinnedHome, featuredApp)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun deleteApp(appId: String) {
        viewModelScope.launch {
            adminRepo.deleteApp(appId).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun assignRole(uid: String, email: String, name: String, role: String) {
        viewModelScope.launch {
            adminRepo.assignStaffRole(uid, email, name, role).fold(
                onSuccess = { _statusBanner.value = "تم تحديث الصلاحية إلى $role" },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun updateUserStatus(uid: String, status: String) {
        viewModelScope.launch {
            adminRepo.updateUserAccountStatus(uid, status)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun broadcastNotification(
        titleAr: String,
        titleEn: String,
        bodyAr: String,
        bodyEn: String,
        type: String,
        appId: String?
    ) {
        viewModelScope.launch {
            val cleanAppId = appId?.takeIf { it.isNotBlank() }
            val targetApp = if (cleanAppId != null) {
                publishedApps.value.firstOrNull { it.id == cleanAppId }
                    ?: manageableApps.value.firstOrNull { it.id == cleanAppId }
            } else null
            val richImageUrl = targetApp?.iconUrl ?: targetApp?.bannerUrl

            adminRepo.sendNotification(
                titleAr = titleAr,
                titleEn = titleEn,
                bodyAr = bodyAr,
                bodyEn = bodyEn,
                type = type,
                targetAudience = "all",
                targetUid = null,
                appId = cleanAppId,
                imageUrl = richImageUrl
            ).fold(
                onSuccess = {
                    _statusBanner.value = if (languageCode.value == "ar") {
                        "تم إرسال الإشعار الغني (FCM) لجميع المستخدمين"
                    } else {
                        "Rich FCM notification sent to all users"
                    }
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun seedStoreDefaults() {
        viewModelScope.launch {
            adminRepo.seedDefaultCategories().fold(
                onSuccess = {
                    _statusBanner.value = if (languageCode.value == "ar") "تم تهيئة التصنيفات الافتراضية" else "Default categories initialized"
                },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun saveCategory(cat: StoreCategory) {
        viewModelScope.launch {
            adminRepo.saveCategory(cat).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            adminRepo.saveStoreConfig(config).fold(
                onSuccess = { _statusBanner.value = "تم حفظ إعدادات الواجهة" },
                onFailure = { _statusBanner.value = it.localizedMessage }
            )
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            adminRepo.resolveReport(reportId, status).onFailure { _statusBanner.value = it.localizedMessage }
        }
    }
}
