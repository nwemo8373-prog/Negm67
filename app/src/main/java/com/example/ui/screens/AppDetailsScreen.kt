package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.apk.ApkDownloaderAndInstaller
import com.example.data.firebase.FirebaseConfigHelper
import com.example.data.model.ActiveDownloadState
import com.example.data.model.AppInstallStatus
import com.example.data.model.AppReview
import com.example.data.model.AppVersion
import com.example.data.model.DownloadPhase
import com.example.data.model.StoreApp
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.PremiumAppCard
import com.example.ui.components.StarRatingSelector
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple
import java.io.File

@Composable
fun AppDetailsScreen(
    app: StoreApp,
    similarApps: List<StoreApp>,
    reviews: List<AppReview>,
    versions: List<AppVersion>,
    activeDownload: ActiveDownloadState?,
    isFavorite: Boolean,
    currentUid: String?,
    onBack: () -> Unit,
    onObserveDetails: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadOrUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onDeleteOwnReview: () -> Unit,
    onReport: (String, String, String) -> Unit,
    onOpenApp: (String) -> Unit,
    onRequireSignIn: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic

    LaunchedEffect(app.id) {
        onObserveDetails(app.id)
    }

    val installStatus = remember(app, activeDownload) {
        ApkDownloaderAndInstaller.inspectInstalledStatus(context, app)
    }

    var zoomedImageUrl by remember { mutableStateOf<String?>(null) }
    var showUnknownSourcesDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reportReason by remember { mutableStateOf("") }

    var myRating by remember { mutableIntStateOf(5) }
    var myComment by remember { mutableStateOf("") }

    val localReadyFile = remember(activeDownload, app.id, app.latestVersionCode) {
        activeDownload?.localFilePath?.let { File(it) }?.takeIf { it.exists() }
            ?: ApkDownloaderAndInstaller.getLocalApkFile(context, app.id, app.latestVersionCode)
                .takeIf { it.exists() }
    }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("app_details_screen"),
            contentPadding = PaddingValues(bottom = 116.dp)
        ) {
            // Top App Bar + Hero Artwork Backdrop
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    val backdrop = app.bannerUrl ?: app.screenshots.firstOrNull()
                    if (!backdrop.isNullOrBlank()) {
                        AsyncImage(
                            model = backdrop,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    } else {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(ObsidianBlack.copy(alpha = 0.35f), ObsidianBlack)
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, HairlineBorderBright)
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlatinumWhite)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, HairlineBorderBright)
                        ) {
                            Row {
                                IconButton(
                                    onClick = {
                                        if (currentUid == null) onRequireSignIn() else onToggleFavorite()
                                    },
                                    modifier = Modifier.testTag("details_favorite_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFavorite) CrimsonAlert else PlatinumWhite
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val link = FirebaseConfigHelper.appLinkFor(app.id)
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${app.displayTitle(isArabic)} — NAJM STORE\n$link")
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, strings.shareLink))
                                    },
                                    modifier = Modifier.testTag("details_share_btn")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = strings.shareLink, tint = NeonCyan)
                                }
                                IconButton(
                                    onClick = {
                                        if (currentUid == null) onRequireSignIn()
                                        else showReportDialog = "app" to app.id
                                    },
                                    modifier = Modifier.testTag("details_report_btn")
                                ) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Report App", tint = MetallicMuted)
                                }
                            }
                        }
                    }
                }
            }

            // Hero App Header
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AppIconThumbnail(
                            iconUrl = app.iconUrl,
                            contentDescription = app.displayTitle(isArabic),
                            size = 86.dp
                        )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.displayTitle(isArabic),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = app.developerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            if (app.securityStatus == "verified_signature") {
                                Icon(Icons.Filled.Verified, null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${app.packageName} • v${app.latestVersionName} (${app.latestVersionCode})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicMuted
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Metrics Ribbon
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricTile(
                            value = if (app.reviewCount > 0) String.format("%.1f ★", app.averageRating) else "5.0 ★",
                            label = "${app.reviewCount} ${if (isArabic) "تقييم" else "reviews"}"
                        )
                        MetricTile(
                            value = formatCompactCount(app.downloadCount),
                            label = if (isArabic) "التنزيلات" else "Downloads"
                        )
                        MetricTile(
                            value = formatFileSize(app.fileSizeBytes),
                            label = if (isArabic) "الحجم" else "Size"
                        )
                        MetricTile(
                            value = app.ageRating ?: "3+",
                            label = if (isArabic) "العمر" else "Rated"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Signature Mismatch Warning on Update
                if (installStatus == AppInstallStatus.UPDATE_SIGNATURE_MISMATCH) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        glowAccent = CrimsonAlert
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Warning, null, tint = CrimsonAlert)
                            Column {
                                Text(strings.signatureMismatchTitle, style = MaterialTheme.typography.titleMedium, color = CrimsonAlert)
                                Spacer(Modifier.height(4.dp))
                                Text(strings.signatureMismatchBody, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                            }
                        }
                    }
                }

                // Download / Install / Update Action Bar
                when (activeDownload?.phase) {
                    DownloadPhase.DOWNLOADING, DownloadPhase.VERIFYING_SHA256 -> {
                        GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonCyan) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (activeDownload.phase == DownloadPhase.VERIFYING_SHA256) {
                                            if (isArabic) "جاري التحقق من سلامة SHA-256..." else "Verifying SHA-256 integrity..."
                                        } else {
                                            "${(activeDownload.progress * 100).toInt()}% • ${formatFileSize(activeDownload.downloadedBytes)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                    TextButton(onClick = onCancelDownload) {
                                        Text(strings.cancelButton, color = CrimsonAlert)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { activeDownload.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = NeonCyan,
                                    trackColor = ObsidianElevated
                                )
                            }
                        }
                    }
                    else -> {
                        if (localReadyFile != null && installStatus != AppInstallStatus.INSTALLED_UP_TO_DATE) {
                            NajmGlowButton(
                                text = if (installStatus == AppInstallStatus.UPDATE_AVAILABLE_COMPATIBLE) {
                                    "${strings.updateButton} (${formatFileSize(app.fileSizeBytes)})"
                                } else {
                                    "${strings.installButton} APK (${formatFileSize(app.fileSizeBytes)})"
                                },
                                onClick = {
                                    if (!ApkDownloaderAndInstaller.canRequestPackageInstalls(context)) {
                                        showUnknownSourcesDialog = true
                                    } else {
                                        ApkDownloaderAndInstaller.launchSystemInstaller(context, localReadyFile)
                                            .onFailure { onShowMessage(it.localizedMessage ?: "Installer failed") }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("details_install_btn"),
                                accentStart = EmeraldVerified,
                                accentEnd = NeonCyan
                            )
                        } else if (installStatus == AppInstallStatus.INSTALLED_UP_TO_DATE) {
                            NajmGlowButton(
                                text = strings.openAppButton,
                                onClick = {
                                    if (!ApkDownloaderAndInstaller.launchInstalledApp(context, app.packageName)) {
                                        onShowMessage(if (isArabic) "التطبيق لا يملك واجهة تشغيل مباشرة" else "No launch activity")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("details_open_btn")
                            )
                        } else {
                            NajmGlowButton(
                                text = if (installStatus == AppInstallStatus.UPDATE_AVAILABLE_COMPATIBLE) {
                                    "${strings.updateButton} • ${formatFileSize(app.fileSizeBytes)}"
                                } else {
                                    "${strings.downloadButton} • ${formatFileSize(app.fileSizeBytes)}"
                                },
                                onClick = onDownloadOrUpdate,
                                enabled = installStatus != AppInstallStatus.UPDATE_SIGNATURE_MISMATCH,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("details_download_btn")
                            )
                        }
                    }
                }
            }
        }

        // Swipeable & Zoomable Screenshots Gallery
        if (app.screenshots.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (isArabic) "لقطات الشاشة (اضغط للتكبير)" else "Screenshots (Tap to Zoom)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MetallicSilver,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(app.screenshots) { shotUrl ->
                        Surface(
                            modifier = Modifier
                                .width(190.dp)
                                .height(320.dp)
                                .clickable { zoomedImageUrl = shotUrl },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MetallicBorder),
                            color = ObsidianElevated
                        ) {
                            AsyncImage(
                                model = shotUrl,
                                contentDescription = "Screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Description & Release Notes & Features
        item {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isArabic) "عن التطبيق" else "About this app",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = app.fullDescription,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MetallicSilver
                        )
                        if (!app.releaseNotes.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MetallicBorder)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isArabic) "ما الجديد في الإصدار ${app.latestVersionName}" else "What's new in ${app.latestVersionName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalPurple
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(app.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                        }
                        if (app.features.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            app.features.forEach { feat ->
                                Text("• $feat", style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                            }
                        }
                    }
                }

                // Security, Compatibility & Permissions Card
                GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = EmeraldVerified) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Security, null, tint = EmeraldVerified)
                            Text(
                                text = if (isArabic) "الفحص الأمني والتوافق" else "Security & Compatibility",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldVerified
                            )
                        }
                        Text(
                            text = "Android ${app.minSdk}+ (SDK ${app.minSdk}) • ${app.languageSupport ?: "AR/EN"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MetallicSilver
                        )
                        if (!app.sha256.isNullOrBlank()) {
                            Text("SHA-256: ${app.sha256.take(28)}...", style = MaterialTheme.typography.labelMedium, color = MetallicMuted)
                        }
                        if (!app.signingCertificate.isNullOrBlank()) {
                            Text("Cert: ${app.signingCertificate.take(28)}...", style = MaterialTheme.typography.labelMedium, color = MetallicMuted)
                        }
                        if (app.permissionsList.isNotEmpty()) {
                            Text(
                                text = (if (isArabic) "الأذونات: " else "Permissions: ") +
                                    app.permissionsList.joinToString(", ") { it.substringAfterLast('.') },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicMuted
                            )
                        }
                        Text(
                            text = strings.securityNoticeHonest,
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicMuted
                        )
                    }
                }

                // Version History
                if (versions.isNotEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (isArabic) "سجل الإصدارات" else "Version History",
                                style = MaterialTheme.typography.titleMedium,
                                color = MetallicSilver
                            )
                            Spacer(Modifier.height(8.dp))
                            versions.take(5).forEach { ver ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("v${ver.versionName} (${ver.versionCode})", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                                    Text(formatFileSize(ver.fileSize), color = MetallicMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ratings & Reviews Section
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(strings.reviewsTitle, style = MaterialTheme.typography.titleLarge, color = MetallicSilver)
                Spacer(Modifier.height(10.dp))

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (currentUid == null) {
                            Text(strings.guestNotice, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onRequireSignIn) {
                                Text(strings.signInWithGoogle)
                            }
                        } else {
                            Text(strings.writeReview, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                            Spacer(Modifier.height(8.dp))
                            StarRatingSelector(rating = myRating, onRatingChanged = { myRating = it })
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = myComment,
                                onValueChange = { myComment = it },
                                label = { Text(if (isArabic) "اكتب رأيك حول التطبيق" else "Share your feedback") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_comment_input"),
                                maxLines = 3
                            )
                            Spacer(Modifier.height(10.dp))
                            NajmGlowButton(
                                text = strings.submitReview,
                                onClick = {
                                    if (myComment.isNotBlank()) {
                                        onSubmitReview(myRating, myComment)
                                        myComment = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_review_btn")
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        items(reviews, key = { it.id }) { rev ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rev.authorName, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                            Text("★".repeat(rev.rating.toInt().coerceIn(1, 5)), color = AmberGold)
                        }
                        Row {
                            if (rev.uid == currentUid) {
                                IconButton(onClick = onDeleteOwnReview) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Review", tint = CrimsonAlert)
                                }
                            } else if (currentUid != null) {
                                IconButton(onClick = { showReportDialog = "review" to rev.id }) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Report Review", tint = MetallicMuted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                }
            }
        }

        // Similar Apps
        if (similarApps.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (isArabic) "تطبيقات مشابهة" else "Similar Apps",
                    style = MaterialTheme.typography.titleLarge,
                    color = MetallicSilver,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(similarApps, key = { it.id }) { sim ->
                        PremiumAppCard(
                            app = sim,
                            isArabic = isArabic,
                            detailsLabel = strings.detailsButton,
                            onClick = { onOpenApp(sim.id) }
                        )
                    }
                }
            }
        }
    }
    }

    // Zoomable Screenshot Viewer Dialog
    if (zoomedImageUrl != null) {
        Dialog(
            onDismissRequest = { zoomedImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.95f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 3.5f)
                        }
                    }
            ) {
                AsyncImage(
                    model = zoomedImageUrl,
                    contentDescription = "Zoomed Screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                )
                IconButton(
                    onClick = { zoomedImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }

    // Unknown Sources Permission Instruction Dialog
    if (showUnknownSourcesDialog) {
        AlertDialog(
            onDismissRequest = { showUnknownSourcesDialog = false },
            title = { Text(strings.unknownSourcesTitle) },
            text = {
                Text(
                    if (isArabic) {
                        "لتثبيت التطبيقات التي قمت بتنزيلها، يرجى السماح لمتجر نجم بتثبيت التطبيقات من إعدادات النظام."
                    } else {
                        "To install downloaded APKs, please enable 'Install unknown apps' for Najm Store in Android Settings."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnknownSourcesDialog = false
                        context.startActivity(ApkDownloaderAndInstaller.createUnknownSourcesSettingsIntent(context))
                    }
                ) {
                    Text(if (isArabic) "فتح الإعدادات" else "Open Settings", color = NeonCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnknownSourcesDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    // Report Dialog
    if (showReportDialog != null) {
        AlertDialog(
            onDismissRequest = { showReportDialog = null },
            title = { Text(if (isArabic) "الإبلاغ عن محتوى" else "Report Content") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text(if (isArabic) "سبب البلاغ" else "Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = showReportDialog!!
                        if (reportReason.trim().length >= 3) {
                            onReport(target.first, target.second, reportReason)
                            reportReason = ""
                            showReportDialog = null
                        }
                    }
                ) {
                    Text(if (isArabic) "إرسال" else "Submit", color = NeonCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = null }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun MetricTile(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MetallicMuted)
    }
}
