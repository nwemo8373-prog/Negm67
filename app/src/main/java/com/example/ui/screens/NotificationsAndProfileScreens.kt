package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.apk.ApkDownloaderAndInstaller
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.CommercialRequest
import com.example.data.model.StoreApp
import com.example.data.model.StoreConfig
import com.example.data.model.StoreNotification
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.LocalNajmStrings
import com.example.notifications.NajmNotificationHelper
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.FirebaseStatusChip
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.NajmTutorialVideoCard
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple
import com.google.firebase.auth.FirebaseUser

@Composable
fun NotificationsScreen(
    notifications: List<StoreNotification>,
    isSignedIn: Boolean,
    isOwner: Boolean,
    onOpenApp: (String) -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onRequireSignIn: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic
    var hasPermission by remember { mutableStateOf(NajmNotificationHelper.hasNotificationPermission(context)) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("notifications_screen"),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.navNotifications, style = MaterialTheme.typography.headlineMedium, color = PlatinumWhite)
            }

            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonCyan) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (isArabic) "تفعيل الإشعارات الفورية" else "Enable Rich Push Notifications",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) {
                                    "اسمح بالإشعارات لتصلك تنبيهات فورية بتصميم غني عند نشر تطبيقات جديدة أو تحديثات أو طلبات الحساب التجاري."
                                } else {
                                    "Allow notifications to receive rich instant alerts for new apps, updates, and commercial account requests."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            NajmGlowButton(
                                text = if (isArabic) "السماح بالإشعارات الآن" else "Enable Notifications",
                                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_notif_permission_btn")
                            )
                        }
                    }
                }
            }

            if (!isSignedIn) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(strings.guestNotice, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                            Spacer(Modifier.height(12.dp))
                            NajmGlowButton(text = strings.signInWithGoogle, onClick = onRequireSignIn, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            } else if (notifications.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Filled.NotificationsActive, null, tint = RoyalPurple, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isArabic) "لا توجد إشعارات جديدة حالياً" else "No notifications yet",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MetallicMuted
                            )
                        }
                    }
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    val accent = when (notif.type) {
                        "commercial_request" -> AmberGold
                        "commercial_approved", "new_app" -> RoyalPurple
                        "app_update" -> NeonCyan
                        else -> HairlineBorderBright
                    }
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = accent,
                        onClick = {
                            when {
                                !notif.appId.isNullOrBlank() -> onOpenApp(notif.appId)
                                notif.type == "commercial_request" && isOwner -> onOpenOwnerDashboard()
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            AppIconThumbnail(
                                iconUrl = notif.imageUrl,
                                contentDescription = notif.titleEn,
                                size = 52.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) notif.titleAr else notif.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PlatinumWhite
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isArabic) notif.bodyAr else notif.bodyEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MetallicSilver
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileAndSettingsScreen(
    currentUser: FirebaseUser?,
    userProfile: UserProfile?,
    effectiveRole: UserRole,
    apps: List<StoreApp>,
    commercialRequests: List<CommercialRequest>,
    storeConfig: StoreConfig,
    isFirebaseReady: Boolean = true,
    firebaseProjectId: String? = null,
    firestoreDatabaseId: String? = null,
    isGoogleSignInReady: Boolean,
    authLoading: Boolean,
    notifyNewApps: Boolean,
    notifyUpdates: Boolean,
    notifyPromos: Boolean,
    onSignInGoogle: (Activity) -> Unit,
    onCreateAccountGoogle: (Activity) -> Unit = onSignInGoogle,
    onSignInEmail: (String, String) -> Unit = { _, _ -> },
    onRegisterEmail: (String, String, String) -> Unit = { _, _, _ -> },
    onResetPassword: (String) -> Unit = {},
    onResendVerification: () -> Unit = {},
    onRefreshVerification: () -> Unit = {},
    onSignOut: () -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateNotifPrefs: (Boolean, Boolean, Boolean) -> Unit,
    onSubmitCommercialRequest: (String, Boolean, String, String, String, String, Uri?, () -> Unit) -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic

    var showCommercialDialog by remember { mutableStateOf(false) }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Email/Password Auth Tab State (0 = Sign In, 1 = Create Account, 2 = Reset Password)
    var authTab by remember { mutableIntStateOf(0) }
    var authName by remember { mutableStateOf("") }
    var authEmail by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }

    val favoriteApps = remember(apps, userProfile) {
        val favIds = userProfile?.favoriteAppIds.orEmpty().toSet()
        apps.filter { it.id in favIds }
    }

    val cacheSizeBytes = remember {
        ApkDownloaderAndInstaller.getApksDirectory(context)
            .listFiles()?.sumOf { it.length() } ?: 0L
    }

    val myLatestRequest = commercialRequests.firstOrNull { it.uid == currentUser?.uid }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_settings_screen"),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = PlatinumWhite)
                    FirebaseStatusChip(
                        isReady = isFirebaseReady,
                        projectId = firebaseProjectId,
                        isArabic = isArabic
                    )
                }
            }

            // Firebase Cloud Status Diagnostics Banner
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = if (isFirebaseReady) EmeraldVerified else AmberGold
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isFirebaseReady) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = if (isFirebaseReady) EmeraldVerified else AmberGold
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFirebaseReady) {
                                    if (isArabic) "السحابة متصلة بـ Firebase بنجاح" else "Firebase Cloud Connected"
                                } else {
                                    if (isArabic) "السحابة غير مهيأة في هذه النسخة" else "Firebase Not Configured in This Build"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isFirebaseReady) EmeraldVerified else AmberGold
                            )
                            Text(
                                text = if (isFirebaseReady) {
                                    "Project: ${firebaseProjectId ?: "gen-lang-client-0776019211"} • Auth + Firestore + FCM"
                                } else {
                                    if (isArabic) "تأكد من تضمين google-services.json عند البناء لتفعيل المزامنة." else "Include google-services.json during build to enable cloud sync."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MetallicMuted
                            )
                            if (!firestoreDatabaseId.isNullOrBlank()) {
                                Text(
                                    text = "DB: ${firestoreDatabaseId.take(28)}...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MetallicMuted
                                )
                            }
                        }
                    }
                }
            }

            // User Account Header & Full Auth Suite
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = RoyalPurple) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (currentUser == null) {
                            Text(
                                text = if (isArabic) "حساب متجر نجم" else "Najm Store Account",
                                style = MaterialTheme.typography.titleLarge,
                                color = PlatinumWhite
                            )
                            Text(strings.guestNotice, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)

                            if (isGoogleSignInReady || isFirebaseReady) {
                                NajmGlowButton(
                                    text = if (authLoading) "..." else strings.signInWithGoogle,
                                    enabled = !authLoading && activity != null,
                                    onClick = { activity?.let(onSignInGoogle) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("google_sign_in_btn")
                                )

                                OutlinedButton(
                                    enabled = !authLoading && activity != null,
                                    onClick = { activity?.let(onCreateAccountGoogle) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("google_create_account_btn"),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                                ) {
                                    Icon(Icons.Filled.PersonAdd, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "إنشاء حساب جديد باستخدام Google" else "Create Account with Google",
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = HairlineBorder)

                            // Auth Mode Tabs (Sign In / Register / Reset)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    if (isArabic) "دخول بالبريد" else "Email Sign In",
                                    if (isArabic) "حساب جديد" else "Register",
                                    if (isArabic) "استعادة كلمة المرور" else "Reset"
                                ).forEachIndexed { idx, label ->
                                    Surface(
                                        shape = CircleShape,
                                        color = if (authTab == idx) RoyalPurple.copy(alpha = 0.35f) else ObsidianElevated,
                                        border = BorderStroke(1.dp, if (authTab == idx) NeonCyan else HairlineBorder),
                                        modifier = Modifier
                                            .clickable {
                                                authTab = idx
                                                authError = null
                                            }
                                            .testTag("auth_tab_$idx")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (authTab == idx) PlatinumWhite else MetallicMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }

                            if (authTab == 1) {
                                OutlinedTextField(
                                    value = authName,
                                    onValueChange = { authName = it },
                                    label = { Text(if (isArabic) "الاسم" else "Display Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(
                                value = authEmail,
                                onValueChange = { authEmail = it },
                                label = { Text(if (isArabic) "البريد الإلكتروني" else "Email Address") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_auth_input")
                            )
                            if (authTab != 2) {
                                OutlinedTextField(
                                    value = authPassword,
                                    onValueChange = { authPassword = it },
                                    label = { Text(if (isArabic) "كلمة المرور" else "Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("password_auth_input")
                                )
                            }

                            if (!authError.isNullOrBlank()) {
                                Text(authError!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                            }

                            OutlinedButton(
                                enabled = !authLoading && isFirebaseReady,
                                onClick = {
                                    when (authTab) {
                                        0 -> {
                                            if (!authEmail.contains("@") || authPassword.length < 6) {
                                                authError = if (isArabic) "أدخل بريداً صحيحاً وكلمة مرور من 6 أحرف+" else "Enter valid email & 6+ char password"
                                            } else {
                                                authError = null
                                                onSignInEmail(authEmail, authPassword)
                                            }
                                        }
                                        1 -> {
                                            if (authName.isBlank() || !authEmail.contains("@") || authPassword.length < 6) {
                                                authError = if (isArabic) "أكمل الاسم والبريد وكلمة المرور (6+ أحرف)" else "Fill name, email & 6+ char password"
                                            } else {
                                                authError = null
                                                onRegisterEmail(authName, authEmail, authPassword)
                                            }
                                        }
                                        else -> {
                                            if (!authEmail.contains("@")) {
                                                authError = if (isArabic) "أدخل البريد الإلكتروني لإرسال رابط الاستعادة" else "Enter valid email for reset link"
                                            } else {
                                                authError = null
                                                onResetPassword(authEmail)
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("email_auth_submit_btn"),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = when (authTab) {
                                        0 -> if (isArabic) "تسجيل الدخول بالبريد" else "Sign In with Email"
                                        1 -> if (isArabic) "إنشاء الحساب الآن" else "Create Account"
                                        else -> if (isArabic) "إرسال رابط استعادة كلمة المرور" else "Send Reset Link"
                                    },
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp),
                                    color = ObsidianElevated,
                                    border = BorderStroke(2.dp, NeonCyan)
                                ) {
                                    val photo = userProfile?.photoUrl ?: currentUser.photoUrl?.toString()
                                    if (!photo.isNullOrBlank()) {
                                        AsyncImage(
                                            model = photo,
                                            contentDescription = "Avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_owner_crest),
                                            contentDescription = "Avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = userProfile?.displayName ?: currentUser.displayName ?: "Member",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PlatinumWhite
                                        )
                                        if (userProfile?.businessVerified == true || effectiveRole != UserRole.USER) {
                                            Icon(Icons.Filled.Verified, null, tint = EmeraldVerified, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(currentUser.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = RoyalPurple.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = if (isArabic) effectiveRole.labelAr else effectiveRole.labelEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (!currentUser.isEmailVerified) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AmberGold.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (isArabic) "يرجى تأكيد البريد الإلكتروني لتفعيل جميع الصلاحيات" else "Please verify your email address",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AmberGold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = onResendVerification) {
                                                Text(if (isArabic) "إرسال التفعيل" else "Resend Link", color = NeonCyan)
                                            }
                                            TextButton(onClick = onRefreshVerification) {
                                                Text(if (isArabic) "تحديث الحالة" else "Refresh", color = EmeraldVerified)
                                            }
                                        }
                                    }
                                }
                            }

                            if (effectiveRole != UserRole.USER) {
                                NajmGlowButton(
                                    text = strings.ownerDashboard,
                                    onClick = onOpenOwnerDashboard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_owner_dashboard_btn")
                                )
                            }
                        }
                    }
                }
            }

            // Commercial Account (حساب تجاري) Luxury Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commercial_account_card"),
                    glowAccent = AmberGold
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.BusinessCenter, null, tint = AmberGold)
                            Text(strings.commercialAccountTitle, style = MaterialTheme.typography.titleLarge, color = AmberGold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.commercialAccountSubtitle, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                        Spacer(Modifier.height(10.dp))

                        when {
                            effectiveRole == UserRole.PUBLISHER || effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = EmeraldVerified)
                                    Text(
                                        text = if (isArabic) "حسابك موثّق ويمكنك نشر التطبيقات الآن" else "Your commercial account is verified for publishing",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldVerified
                                    )
                                }
                            }
                            myLatestRequest?.status == "pending" -> {
                                Text(
                                    text = if (isArabic) {
                                        "طلبك (${myLatestRequest.businessName}) قيد مراجعة المالك. تم إرسال إشعار للإدارة."
                                    } else {
                                        "Your application (${myLatestRequest.businessName}) is pending owner review."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmberGold
                                )
                            }
                            else -> {
                                NajmGlowButton(
                                    text = strings.applyNow,
                                    onClick = {
                                        if (currentUser == null) {
                                            onShowMessage(if (isArabic) "يرجى تسجيل الدخول أولاً" else "Please sign in first")
                                        } else {
                                            showCommercialDialog = true
                                        }
                                    },
                                    accentStart = AmberGold,
                                    accentEnd = RoyalPurple,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("commercial_apply_btn")
                                )
                            }
                        }
                    }
                }
            }

            // Favorites
            if (favoriteApps.isNotEmpty()) {
                item {
                    Text(if (isArabic) "التطبيقات المفضلة" else "Favorite Apps", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                }
                items(favoriteApps, key = { "fav_${it.id}" }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenApp(app.id) }) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconThumbnail(app.iconUrl, app.displayTitle(isArabic), size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.displayTitle(isArabic), color = PlatinumWhite, style = MaterialTheme.typography.titleMedium)
                                Text(app.developerName, color = MetallicMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                            Icon(Icons.Filled.Favorite, null, tint = CrimsonAlert)
                        }
                    }
                }
            }

            // Rich Settings Controls
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onToggleLanguage)
                                .testTag("language_toggle_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Language, null, tint = NeonCyan)
                                Column {
                                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                    Text(if (isArabic) "العربية (RTL)" else "English (LTR)", style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                                }
                            }
                            Text(if (isArabic) "تبديل إلى EN" else "Switch to AR", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                        }

                        Text(strings.notificationsSettings, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        SettingSwitchRow(
                            label = if (isArabic) "إشعارات التطبيقات الجديدة" else "New App Releases",
                            checked = notifyNewApps,
                            onCheckedChange = { onUpdateNotifPrefs(it, notifyUpdates, notifyPromos) }
                        )
                        SettingSwitchRow(
                            label = if (isArabic) "إشعارات التحديثات" else "App Updates",
                            checked = notifyUpdates,
                            onCheckedChange = { onUpdateNotifPrefs(notifyNewApps, it, notifyPromos) }
                        )
                        SettingSwitchRow(
                            label = if (isArabic) "العروض والتطبيقات المميزة" else "Featured & Promos",
                            checked = notifyPromos,
                            onCheckedChange = { onUpdateNotifPrefs(notifyNewApps, notifyUpdates, it) }
                        )

                        val canInstall = ApkDownloaderAndInstaller.canRequestPackageInstalls(context)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    context.startActivity(ApkDownloaderAndInstaller.createUnknownSourcesSettingsIntent(context))
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Security, null, tint = if (canInstall) EmeraldVerified else AmberGold)
                                Column {
                                    Text(strings.unknownSourcesTitle, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                                    Text(
                                        text = if (canInstall) (if (isArabic) "مفعّل وجاهز" else "Granted") else (if (isArabic) "اضغط للتفعيل" else "Tap to enable"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (canInstall) EmeraldVerified else AmberGold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val deleted = ApkDownloaderAndInstaller.getApksDirectory(context)
                                        .listFiles()?.count { it.delete() } ?: 0
                                    onShowMessage(if (isArabic) "تم مسح $deleted ملف APK مؤقت" else "Cleared $deleted cached APK files")
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "تنظيف ذاكرة حزم APK المؤقتة" else "Clear Cached APK Downloads",
                                style = MaterialTheme.typography.titleMedium,
                                color = MetallicSilver
                            )
                            Text(formatFileSize(cacheSizeBytes), color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Embedded Tutorial Video Section inside Settings
            item {
                NajmTutorialVideoCard(isArabic = isArabic)
            }

            // Website & Legal Info
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(FirebaseConfigHelper.OFFICIAL_GITHUB_PAGES_URL))
                                    )
                                }
                                .testTag("open_github_pages_site_btn"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Public, null, tint = NeonCyan)
                                Column {
                                    Text(
                                        text = if (isArabic) "بوابة المتجر الرسمية (GitHub Pages)" else "Official Web Store (GitHub Pages)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PlatinumWhite
                                    )
                                    Text(
                                        text = FirebaseConfigHelper.OFFICIAL_GITHUB_PAGES_URL,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MetallicMuted
                                    )
                                }
                            }
                            Text(if (isArabic) "فتح" else "Open", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = HairlineBorder)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(FirebaseConfigHelper.OFFICIAL_WEB_BASE_URL))
                                    )
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.OpenInBrowser, null, tint = RoyalPurple)
                                Text(strings.officialWebsite, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                            }
                            Text("Cloud Web", color = MetallicSilver)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { legalDialog = strings.aboutStore to (storeConfig.aboutText ?: "") }) {
                                Text(strings.aboutStore, color = MetallicSilver)
                            }
                            TextButton(onClick = { legalDialog = strings.privacyPolicy to (storeConfig.privacyText ?: "") }) {
                                Text(strings.privacyPolicy, color = MetallicSilver)
                            }
                            TextButton(onClick = { legalDialog = strings.termsOfUse to (storeConfig.termsText ?: "") }) {
                                Text(strings.termsOfUse, color = MetallicSilver)
                            }
                        }

                        if (currentUser != null) {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_out_btn")
                            ) {
                                Icon(Icons.Filled.Logout, null, tint = CrimsonAlert)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signOut, color = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCommercialDialog && currentUser != null) {
        CommercialAccountDialog(
            user = currentUser,
            isArabic = isArabic,
            onDismiss = { showCommercialDialog = false },
            onSubmit = { email, confirmed, phone, bizName, contactName, bio, avatarUri ->
                onSubmitCommercialRequest(email, confirmed, phone, bizName, contactName, bio, avatarUri) {
                    showCommercialDialog = false
                }
            }
        )
    }

    if (legalDialog != null) {
        AlertDialog(
            onDismissRequest = { legalDialog = null },
            title = { Text(legalDialog!!.first) },
            text = { Text(legalDialog!!.second) },
            confirmButton = {
                TextButton(onClick = { legalDialog = null }) {
                    Text("OK", color = NeonCyan)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MetallicSilver)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CommercialAccountDialog(
    user: FirebaseUser,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, Boolean, String, String, String, String, Uri?) -> Unit
) {
    var email by remember { mutableStateOf(user.email ?: "") }
    var emailConfirmed by remember { mutableStateOf(user.isEmailVerified) }
    var phoneNumber by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf(user.displayName ?: "") }
    var bio by remember { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) avatarUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isArabic) "توثيق حساب تجاري (ناشر)" else "Commercial Publisher Verification")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "سيصل طلبك مع إشعار فوري لمالك المتجر لمراجعة بياناتك وتفعيل صلاحية النشر لك."
                    } else {
                        "Your verified Gmail, profile, and mandatory phone number will notify the store owner for approval."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicMuted
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Surface(
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        if (avatarUri != null) {
                            AsyncImage(model = avatarUri, contentDescription = null, contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Filled.PhotoCamera, null, tint = NeonCyan, modifier = Modifier.padding(12.dp))
                        }
                    }
                    Text(
                        text = if (isArabic) "اختر صورة الحساب التجاري" else "Pick Business Logo / Avatar",
                        color = NeonCyan,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (isArabic) "البريد الإلكتروني (Gmail)" else "Gmail Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = emailConfirmed, onCheckedChange = { emailConfirmed = it })
                    Text(
                        text = if (isArabic) "أؤكد صحة وتفعيل البريد الإلكتروني للتواصل" else "Confirm active Gmail address",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text(if (isArabic) "رقم الهاتف للتواصل (إجباري *)" else "Phone Number (Mandatory *)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commercial_phone_input")
                )

                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text(if (isArabic) "الاسم الكامل" else "Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text(if (isArabic) "اسم المتجر / الاستوديو التجاري" else "Studio / Business Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(if (isArabic) "نبذة عن التطبيقات التي ستنشرها" else "Apps & Business Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(validationError!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !submitting,
                onClick = {
                    when {
                        !email.contains("@") -> validationError = if (isArabic) "أدخل بريد Gmail صحيح" else "Enter valid Gmail"
                        !emailConfirmed -> validationError = if (isArabic) "يجب تأكيد البريد الإلكتروني" else "Confirm Gmail checkbox"
                        phoneNumber.trim().length < 6 -> validationError = if (isArabic) "رقم الهاتف إجباري للتواصل مع فريق العمل" else "Phone number is mandatory"
                        businessName.trim().length < 2 -> validationError = if (isArabic) "أدخل اسم النشاط التجاري" else "Enter business name"
                        bio.trim().length < 5 -> validationError = if (isArabic) "أدخل نبذة مختصرة (5 أحرف فأكثر)" else "Enter brief bio"
                        else -> {
                            validationError = null
                            submitting = true
                            onSubmit(email, emailConfirmed, phoneNumber, businessName, contactName, bio, avatarUri)
                        }
                    }
                },
                modifier = Modifier.testTag("submit_commercial_request_btn")
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(18.dp))
                else Text(if (isArabic) "إرسال للمالك" else "Submit", color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
