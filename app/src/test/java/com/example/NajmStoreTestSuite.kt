package com.example

import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.apk.ApkDownloaderAndInstaller
import com.example.apk.ApkInspector
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.CommercialRequest
import com.example.data.model.StoreApp
import com.example.data.model.StoreConfig
import com.example.data.model.UserRole
import com.example.data.repository.StoreCatalogRepository
import com.example.notifications.NajmNotificationHelper
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.PublishAppScreen
import com.example.ui.screens.StoreHomeScreen
import com.example.ui.theme.NajmStoreTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NajmStoreTestSuite {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `owner email bootstrap verification requires exact verified owner email`() {
        assertTrue(StoreCatalogRepository.isBootstrappedOwnerEmail("tiknegm@gmail.com", true))
        assertTrue(StoreCatalogRepository.isBootstrappedOwnerEmail("TIKNEGM@gmail.com", true))
        assertFalse(StoreCatalogRepository.isBootstrappedOwnerEmail("tiknegm@gmail.com", false))
        assertFalse(StoreCatalogRepository.isBootstrappedOwnerEmail("attacker@gmail.com", true))
        assertFalse(StoreCatalogRepository.isBootstrappedOwnerEmail(null, true))
    }

    @Test
    fun `store app serialization excludes document id field`() {
        val app = StoreApp(
            id = "should_not_appear",
            packageName = "com.example.demo",
            titleAr = "تطبيق تجريبي",
            titleEn = "Demo App",
            shortDescription = "Short desc",
            fullDescription = "Full desc",
            developerName = "Najm Dev"
        )
        val map = app.toCreateMap()
        assertFalse(map.containsKey("id"))
        assertEquals("com.example.demo", map["packageName"])
    }

    @Test
    fun `apk inspector computes deterministic sha256 and detects aab bundle`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val aabFile = File(context.cacheDir, "sample_bundle.aab")
            ZipOutputStream(FileOutputStream(aabFile)).use { zos ->
                zos.putNextEntry(ZipEntry("base/manifest/AndroidManifest.xml"))
                val payload = ByteArray(2500)
                java.util.Random(42).nextBytes(payload)
                zos.write(payload)
                zos.closeEntry()
            }

            val sha1 = ApkInspector.computeSha256(aabFile)
            val sha2 = ApkInspector.computeSha256(aabFile)
            assertEquals(64, sha1.length)
            assertEquals(sha1, sha2)

            val result = ApkInspector.inspectUri(context, Uri.fromFile(aabFile))
            assertFalse(result.isValidApk)
            assertTrue(result.isAabBundle)
            aabFile.delete()
        }
    }

    @Test
    fun `apk inspector rejects non-archive invalid bytes`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val badFile = File(context.cacheDir, "corrupted.apk")
            badFile.writeBytes(ByteArray(2048) { 0x12 })

            val result = ApkInspector.inspectUri(context, Uri.fromFile(badFile))
            assertFalse(result.isValidApk)
            assertFalse(result.isAabBundle)
            badFile.delete()
        }
    }

    @Test
    fun `installer helper builds deep link and settings intent cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(
            "https://gen-lang-client-0776019211.web.app/app/app_123",
            FirebaseConfigHelper.appLinkFor("app_123")
        )
        assertEquals(
            "https://nwemo8373-prog.github.io/#/app/app_123",
            FirebaseConfigHelper.githubAppLinkFor("app_123")
        )
        val intent = ApkDownloaderAndInstaller.createUnknownSourcesSettingsIntent(context)
        assertEquals("package:${context.packageName}", intent.dataString)
    }

    @Test
    fun `firebase config helper initializes live cloud options without google services json`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initialized = FirebaseConfigHelper.ensureInitialized(context)
        assertTrue(initialized)
        assertTrue(FirebaseConfigHelper.isFirebaseInitialized(context))
        assertTrue(FirebaseConfigHelper.isGoogleSignInConfigured(context))
        assertTrue(FirebaseConfigHelper.getFirestoreOrNull(context) != null)
        assertTrue(FirebaseConfigHelper.getAuthOrNull(context) != null)
        assertTrue(FirebaseConfigHelper.getStorageOrNull(context) != null)
        assertTrue(!FirebaseConfigHelper.getWebClientId(context).isNullOrBlank())
        assertEquals("gen-lang-client-0776019211", FirebaseConfigHelper.getProjectId(context))
    }

    @Test
    fun `notification helper creates all 4 store channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NajmNotificationHelper.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ids = nm.notificationChannels.map { it.id }.toSet()
            assertTrue(ids.contains(NajmNotificationHelper.CHANNEL_NEW_APPS))
            assertTrue(ids.contains(NajmNotificationHelper.CHANNEL_UPDATES))
            assertTrue(ids.contains(NajmNotificationHelper.CHANNEL_OWNER))
            assertTrue(ids.contains(NajmNotificationHelper.CHANNEL_DOWNLOADS))
        }
    }

    @Test
    fun `store home screen renders brand header search and categories`() {
        val sampleApps = listOf(
            StoreApp(
                id = "app1",
                packageName = "com.najm.pulse",
                titleAr = "نبض نجم",
                titleEn = "Najm Pulse",
                shortDescription = "أداة فائقة السرعة",
                developerName = "Najm Studio",
                downloadCount = 12500,
                averageRating = 4.9,
                reviewCount = 42,
                featuredApp = true
            )
        )

        composeRule.setContent {
            NajmStoreTheme(languageCode = "ar") {
                StoreHomeScreen(
                    apps = sampleApps,
                    categories = StoreCatalogRepository.defaultCategoriesFallback(),
                    config = StoreConfig(),
                    isFirebaseReady = true,
                    effectiveRole = UserRole.OWNER,
                    unreadNotificationsCount = 3,
                    userPhotoUrl = null,
                    onOpenSearch = {},
                    onOpenApp = {},
                    onOpenNotifications = {},
                    onOpenProfile = {},
                    onOpenPublishApp = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("NAJM STORE").assertIsDisplayed()
        composeRule.onNodeWithText("سحابة متصلة • مباشر").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_quick_publish_btn").assertIsDisplayed()
    }

    @Test
    fun `guest store home screen displays live cloud status and google sign in and create account actions`() {
        composeRule.setContent {
            NajmStoreTheme(languageCode = "ar") {
                StoreHomeScreen(
                    apps = emptyList(),
                    categories = StoreCatalogRepository.defaultCategoriesFallback(),
                    config = StoreConfig(),
                    isFirebaseReady = true,
                    firebaseProjectId = "gen-lang-client-0776019211",
                    isSignedIn = false,
                    effectiveRole = UserRole.USER,
                    unreadNotificationsCount = 0,
                    userPhotoUrl = null,
                    onOpenSearch = {},
                    onOpenApp = {},
                    onOpenNotifications = {},
                    onOpenProfile = {},
                    onOpenPublishApp = {},
                    onQuickGoogleAuth = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("سحابة متصلة • مباشر").assertIsDisplayed()
        composeRule.onNodeWithTag("store_home_list").performScrollToNode(hasTestTag("home_guest_google_card"))
        composeRule.onNodeWithTag("home_guest_google_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_google_signin_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("home_google_signup_btn").assertIsDisplayed()
    }

    @Test
    fun `owner dashboard displays publish action and commercial request approval`() {
        var approvedClicked = false
        val req = CommercialRequest(
            id = "req_1",
            uid = "u_biz",
            email = "studio@gmail.com",
            emailConfirmed = true,
            phoneNumber = "+966501234567",
            businessName = "Starlight Studio",
            contactName = "Tariq",
            businessBio = "Android productivity & game studio",
            status = "pending"
        )

        composeRule.setContent {
            NajmStoreTheme(languageCode = "en") {
                OwnerDashboardScreen(
                    effectiveRole = UserRole.OWNER,
                    apps = emptyList(),
                    users = emptyList(),
                    staffRoles = emptyList(),
                    commercialRequests = listOf(req),
                    adminLogs = emptyList(),
                    reports = emptyList(),
                    categories = StoreCatalogRepository.defaultCategoriesFallback(),
                    storeConfig = StoreConfig(),
                    onBack = {},
                    onOpenPublishNew = {},
                    onUpdateAppVisibility = { _, _, _, _, _ -> },
                    onDeleteApp = {},
                    onReviewCommercial = { _, approve, _ -> approvedClicked = approve },
                    onAssignRole = { _, _, _, _ -> },
                    onUpdateUserStatus = { _, _ -> },
                    onBroadcastNotification = { _, _, _, _, _, _ -> },
                    onSeedDefaults = {},
                    onSaveCategory = {},
                    onSaveStoreConfig = {},
                    onResolveReport = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithTag("owner_publish_new_btn").assertIsDisplayed()
        composeRule.onNodeWithText("Commercial (1)").performClick()
        composeRule.onNodeWithTag("approve_commercial_req_1").performClick()
        assertTrue(approvedClicked)
    }

    @Test
    fun `profile screen shows commercial account card and multi-method auth controls`() {
        composeRule.setContent {
            NajmStoreTheme(languageCode = "ar") {
                ProfileAndSettingsScreen(
                    currentUser = null,
                    userProfile = null,
                    effectiveRole = UserRole.USER,
                    apps = emptyList(),
                    commercialRequests = emptyList(),
                    storeConfig = StoreConfig(),
                    isFirebaseReady = true,
                    firebaseProjectId = "gen-lang-client-0776019211",
                    isGoogleSignInReady = true,
                    authLoading = false,
                    notifyNewApps = true,
                    notifyUpdates = true,
                    notifyPromos = true,
                    onSignInGoogle = {},
                    onSignOut = {},
                    onToggleLanguage = {},
                    onUpdateNotifPrefs = { _, _, _ -> },
                    onSubmitCommercialRequest = { _, _, _, _, _, _, _, _ -> },
                    onOpenApp = {},
                    onOpenOwnerDashboard = {},
                    onShowMessage = {}
                )
            }
        }
        composeRule.onNodeWithTag("google_sign_in_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("google_create_account_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_tab_0").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_tab_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("email_auth_submit_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_screen").performScrollToNode(hasTestTag("commercial_account_card"))
        composeRule.onNodeWithTag("commercial_account_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_screen").performScrollToNode(hasTestTag("settings_tutorial_video_card"))
        composeRule.onNodeWithTag("settings_tutorial_video_card").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_settings_screen").performScrollToNode(hasTestTag("open_github_pages_site_btn"))
        composeRule.onNodeWithTag("open_github_pages_site_btn").assertIsDisplayed()
    }

    @Test
    fun `publish screen exposes saf apk picker button`() {
        composeRule.setContent {
            NajmStoreTheme(languageCode = "ar") {
                PublishAppScreen(
                    existingApp = null,
                    categories = StoreCatalogRepository.defaultCategoriesFallback(),
                    apkInspection = null,
                    isInspectingApk = false,
                    uploadProgress = null,
                    onInspectApkUri = {},
                    onClearInspection = {},
                    onPublish = { _, _, _, _, _, _, _ -> },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("pick_apk_saf_btn").assertIsDisplayed()
    }

    @Test
    fun `owner dashboard rich notification composer selects target app and dispatches appId`() {
        var sentAppId: String? = null
        var sentTitle = ""
        val targetApp = StoreApp(
            id = "najm_camera_pro",
            packageName = "com.najm.camera",
            titleAr = "كاميرا نجم",
            titleEn = "Najm Camera",
            shortDescription = "تصوير ليلي فائق الدقة",
            developerName = "Najm Studio",
            status = "published"
        )

        composeRule.setContent {
            NajmStoreTheme(languageCode = "ar") {
                OwnerDashboardScreen(
                    effectiveRole = UserRole.OWNER,
                    apps = listOf(targetApp),
                    users = emptyList(),
                    staffRoles = emptyList(),
                    commercialRequests = emptyList(),
                    adminLogs = emptyList(),
                    reports = emptyList(),
                    categories = StoreCatalogRepository.defaultCategoriesFallback(),
                    storeConfig = StoreConfig(),
                    onBack = {},
                    onOpenPublishNew = {},
                    onUpdateAppVisibility = { _, _, _, _, _ -> },
                    onDeleteApp = {},
                    onReviewCommercial = { _, _, _ -> },
                    onAssignRole = { _, _, _, _ -> },
                    onUpdateUserStatus = { _, _ -> },
                    onBroadcastNotification = { titleAr, _, _, _, _, appId ->
                        sentTitle = titleAr
                        sentAppId = appId
                    },
                    onSeedDefaults = {},
                    onSaveCategory = {},
                    onSaveStoreConfig = {},
                    onResolveReport = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("الإشعارات").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("select_target_app_najm_camera_pro").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rich_notification_preview").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Deep Link → najmstore://app/najm_camera_pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("send_broadcast_notif_btn").performScrollTo().performClick()

        assertEquals("najm_camera_pro", sentAppId)
        assertTrue(sentTitle.contains("كاميرا نجم"))
    }
}
