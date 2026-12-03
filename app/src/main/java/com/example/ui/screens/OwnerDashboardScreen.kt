package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminLog
import com.example.data.model.CommercialRequest
import com.example.data.model.ContentReport
import com.example.data.model.StaffRole
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveAnalyticsChart
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoyalPurple

@Composable
fun OwnerDashboardScreen(
    effectiveRole: UserRole,
    apps: List<StoreApp>,
    users: List<UserProfile>,
    staffRoles: List<StaffRole>,
    commercialRequests: List<CommercialRequest>,
    adminLogs: List<AdminLog>,
    reports: List<ContentReport>,
    categories: List<StoreCategory>,
    storeConfig: StoreConfig,
    onBack: () -> Unit,
    onOpenPublishNew: (StoreApp?) -> Unit,
    onUpdateAppVisibility: (String, String?, String?, Boolean?, Boolean?) -> Unit,
    onDeleteApp: (String) -> Unit,
    onReviewCommercial: (CommercialRequest, Boolean, String) -> Unit,
    onAssignRole: (String, String, String, String) -> Unit,
    onUpdateUserStatus: (String, String) -> Unit,
    onBroadcastNotification: (String, String, String, String, String, String?) -> Unit,
    onSeedDefaults: () -> Unit,
    onSaveCategory: (StoreCategory) -> Unit,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onResolveReport: (String, String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic

    var selectedTab by remember { mutableIntStateOf(0) }
    var chartPeriod by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly, 2=Monthly

    val isOwnerOrAdmin = effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN
    val canPublish = effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.PUBLISHER

    val tabs = remember(isOwnerOrAdmin) {
        if (isOwnerOrAdmin) {
            listOf(
                if (isArabic) "نظرة عامة" else "Overview",
                if (isArabic) "التطبيقات" else "Apps",
                if (isArabic) "الحسابات التجارية" else "Commercial",
                if (isArabic) "الإشعارات" else "Alerts",
                if (isArabic) "المستخدمون" else "Users",
                if (isArabic) "المحتوى والتدقيق" else "CMS & Logs"
            )
        } else {
            listOf(
                if (isArabic) "نظرة عامة" else "Overview",
                if (isArabic) "تطبيقاتي" else "My Apps",
                if (isArabic) "السجل" else "Logs"
            )
        }
    }

    val totalDownloads = apps.sumOf { it.downloadCount }
    val publishedCount = apps.count { it.status == "published" }
    val pendingCount = apps.count { it.status == "draft" || it.status == "pending_review" }
    val rejectedCount = apps.count { it.status == "rejected" || it.status == "suspended" || it.status == "hidden" }
    val pendingCommercialCount = commercialRequests.count { it.status == "pending" }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("owner_dashboard_screen"),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                    }
                    Column {
                        Text(strings.ownerDashboard, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            text = if (isArabic) effectiveRole.labelAr else effectiveRole.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
                if (canPublish) {
                    NajmGlowButton(
                        text = strings.publishNewApp,
                        onClick = { onOpenPublishNew(null) },
                        modifier = Modifier.testTag("owner_publish_new_btn")
                    )
                }
            }
        }

        // Section Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { index ->
                    val label = if (isOwnerOrAdmin && index == 2 && pendingCommercialCount > 0) {
                        "${tabs[index]} ($pendingCommercialCount)"
                    } else tabs[index]
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                    )
                }
            }
        }

        when {
            selectedTab == 0 -> {
                // Overview KPI Grid
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(if (isArabic) "إجمالي التطبيقات" else "Total Apps", apps.size.toString(), RoyalPurple, Modifier.weight(1f))
                        KpiCard(if (isArabic) "المنشورة" else "Published", publishedCount.toString(), EmeraldVerified, Modifier.weight(1f))
                        KpiCard(if (isArabic) "قيد المراجعة/مسودة" else "Draft/Review", pendingCount.toString(), AmberGold, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(if (isArabic) "موقوفة/مرفوضة" else "Hidden/Rejected", rejectedCount.toString(), CrimsonAlert, Modifier.weight(1f))
                        KpiCard(if (isArabic) "المستخدمون" else "Users", users.size.toString(), NeonCyan, Modifier.weight(1f))
                        KpiCard(if (isArabic) "التنزيلات" else "Downloads", formatCompactCount(totalDownloads), RoyalPurple, Modifier.weight(1f))
                    }
                }

                // Interactive Analytics Chart
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonCyan) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "إحصائيات التحميل والنشاط" else "Download & Activity Analytics",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        if (isArabic) "يومي" else "Day",
                                        if (isArabic) "أسبوعي" else "Week",
                                        if (isArabic) "شهري" else "Month"
                                    ).forEachIndexed { idx, txt ->
                                        Surface(
                                            shape = CircleShape,
                                            color = if (chartPeriod == idx) RoyalPurple else ObsidianElevated,
                                            modifier = Modifier.clickable { chartPeriod = idx }
                                        ) {
                                            Text(txt, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            val topValues = apps.sortedByDescending { it.downloadCount }.take(6)
                            val chartLabels = if (topValues.isNotEmpty()) {
                                topValues.map { it.titleEn.take(6).ifBlank { it.titleAr.take(6) } }
                            } else {
                                listOf("S", "M", "T", "W", "T", "F")
                            }
                            val factor = when (chartPeriod) {
                                1 -> 1.4f
                                2 -> 2.1f
                                else -> 1f
                            }
                            val chartVals = if (topValues.isNotEmpty()) {
                                topValues.map { (it.downloadCount.toFloat() * factor).coerceAtLeast(1f) }
                            } else {
                                listOf(2f, 5f, 4f, 8f, 6f, 9f).map { it * factor }
                            }
                            InteractiveAnalyticsChart(labels = chartLabels, values = chartVals)
                        }
                    }
                }

                // Pending Commercial Requests Quick Banner
                if (isOwnerOrAdmin && pendingCommercialCount > 0) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowAccent = AmberGold,
                            onClick = { selectedTab = 2 }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "يوجد $pendingCommercialCount طلب توثيق حساب تجاري بانتظار موافقتك" else "$pendingCommercialCount Commercial Account request(s) pending approval",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberGold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(if (isArabic) "مراجعة" else "Review", color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            selectedTab == 1 -> {
                // Apps Management
                items(apps, key = { "mgr_${it.id}" }) { app ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AppIconThumbnail(app.iconUrl, app.displayTitle(isArabic), size = 50.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.displayTitle(isArabic), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${app.packageName} • v${app.latestVersionName} • ${app.status}", style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                                }
                                IconButton(onClick = { onOpenPublishNew(app) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit / Update", tint = NeonCyan)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    ActionPill(
                                        label = if (app.status == "published") (if (isArabic) "إخفاء" else "Hide") else (if (isArabic) "نشر" else "Publish"),
                                        icon = Icons.Filled.VisibilityOff,
                                        onClick = {
                                            onUpdateAppVisibility(app.id, if (app.status == "published") "hidden" else "published", null, null, null)
                                        }
                                    )
                                }
                                item {
                                    ActionPill(
                                        label = if (app.featuredApp) (if (isArabic) "إلغاء التمييز" else "Unfeature") else (if (isArabic) "تمييز" else "Feature"),
                                        icon = Icons.Filled.Star,
                                        onClick = { onUpdateAppVisibility(app.id, null, if (!app.featuredApp) "featured" else "standard", null, !app.featuredApp) }
                                    )
                                }
                                item {
                                    ActionPill(
                                        label = if (app.pinnedHome) (if (isArabic) "إلغاء التثبيت" else "Unpin") else (if (isArabic) "تثبيت بالرئيسية" else "Pin Home"),
                                        icon = Icons.Filled.PushPin,
                                        onClick = { onUpdateAppVisibility(app.id, null, null, !app.pinnedHome, null) }
                                    )
                                }
                                if (isOwnerOrAdmin) {
                                    item {
                                        ActionPill(
                                            label = if (isArabic) "حذف" else "Delete",
                                            icon = Icons.Filled.Delete,
                                            tint = CrimsonAlert,
                                            onClick = { onDeleteApp(app.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            isOwnerOrAdmin && selectedTab == 2 -> {
                // Commercial Account Requests (حساب تجاري)
                if (commercialRequests.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (isArabic) "لا توجد طلبات حساب تجاري حالياً" else "No commercial account applications yet",
                                color = MetallicMuted,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(commercialRequests, key = { it.id }) { req ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            glowAccent = if (req.status == "pending") AmberGold else EmeraldVerified
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.businessName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(req.status.uppercase(), style = MaterialTheme.typography.labelMedium, color = AmberGold)
                                }
                                Text("${req.contactName} • ${req.email}", style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${req.phoneNumber}")))
                                    }
                                ) {
                                    Icon(Icons.Filled.Call, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    Text(req.phoneNumber, color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                                }
                                Text(req.businessBio, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)

                                if (req.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = { onReviewCommercial(req, true, "Approved by Owner") },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_commercial_${req.id}")
                                        ) {
                                            Icon(Icons.Filled.Check, null, tint = EmeraldVerified)
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isArabic) "موافقة وتوثيق" else "Approve", color = EmeraldVerified)
                                        }
                                        OutlinedButton(
                                            onClick = { onReviewCommercial(req, false, "Rejected by Owner") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Close, null, tint = CrimsonAlert)
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isArabic) "رفض" else "Reject", color = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            isOwnerOrAdmin && selectedTab == 3 -> {
                // Rich FCM Broadcast Notification & Targeted App Composer
                item {
                    var selectedAppId by remember { mutableStateOf<String?>(null) }
                    var titleAr by remember { mutableStateOf("") }
                    var titleEn by remember { mutableStateOf("") }
                    var bodyAr by remember { mutableStateOf("") }
                    var bodyEn by remember { mutableStateOf("") }
                    var notifType by remember { mutableStateOf("new_app") }

                    val targetApp = remember(selectedAppId, apps) {
                        apps.firstOrNull { it.id == selectedAppId }
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonCyan) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = if (isArabic) "مركز إرسال إشعارات FCM الغنية" else "Rich FCM Notification Composer",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (isArabic) {
                                    "اختر التطبيق المستهدف ليتم إرفاق أيقونته تلقائياً وتوجيه المستخدم مباشرة إلى صفحته عند الضغط على الإشعار."
                                } else {
                                    "Select a target app to attach its icon and deep-link users directly to its Store page."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicMuted
                            )

                            Text(
                                text = if (isArabic) "التطبيق المستهدف (Deep Link)" else "Target App (Deep Link)",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedAppId == null,
                                        onClick = { selectedAppId = null },
                                        label = { Text(if (isArabic) "إعلان عام للمتجر" else "General Store Alert") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                                    )
                                }
                                items(apps, key = { "notif_app_${it.id}" }) { appItem ->
                                    FilterChip(
                                        selected = selectedAppId == appItem.id,
                                        onClick = {
                                            selectedAppId = appItem.id
                                            if (titleAr.isBlank()) {
                                                titleAr = "✨ جرّب ${appItem.titleAr} الآن على متجر نجم!"
                                            }
                                            if (titleEn.isBlank()) {
                                                titleEn = "✨ Check out ${appItem.titleEn} on NAJM STORE!"
                                            }
                                            if (bodyAr.isBlank()) {
                                                bodyAr = appItem.shortDescription
                                            }
                                            if (bodyEn.isBlank()) {
                                                bodyEn = appItem.shortDescription
                                            }
                                        },
                                        leadingIcon = {
                                            AppIconThumbnail(
                                                iconUrl = appItem.iconUrl,
                                                contentDescription = appItem.displayTitle(isArabic),
                                                size = 22.dp
                                            )
                                        },
                                        label = { Text(appItem.displayTitle(isArabic)) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple),
                                        modifier = Modifier.testTag("select_target_app_${appItem.id}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = titleAr,
                                onValueChange = { titleAr = it },
                                label = { Text("عنوان الإشعار الجذاب (عربي)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notif_title_ar_input")
                            )
                            OutlinedTextField(
                                value = titleEn,
                                onValueChange = { titleEn = it },
                                label = { Text("Attractive Notification Title (English)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bodyAr,
                                onValueChange = { bodyAr = it },
                                label = { Text("النص التوضيحي للإشعار (عربي)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notif_body_ar_input"),
                                maxLines = 3
                            )
                            OutlinedTextField(
                                value = bodyEn,
                                onValueChange = { bodyEn = it },
                                label = { Text("Explanatory Body (English)") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("new_app", "app_update", "featured", "promo", "admin_notice")) { t ->
                                    FilterChip(selected = notifType == t, onClick = { notifType = t }, label = { Text(t) })
                                }
                            }

                            // Live Rich Notification Preview
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rich_notification_preview")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (isArabic) "معاينة الإشعار الغني (Rich Notification)" else "Rich Notification Preview",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AppIconThumbnail(
                                            iconUrl = targetApp?.iconUrl,
                                            contentDescription = targetApp?.displayTitle(isArabic) ?: "NAJM STORE",
                                            size = 48.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = (if (isArabic) titleAr else titleEn).ifBlank {
                                                    if (isArabic) "عنوان الإشعار يظهر هنا" else "Notification title preview"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White
                                            )
                                            Text(
                                                text = (if (isArabic) bodyAr else bodyEn).ifBlank {
                                                    if (isArabic) "النص التوضيحي مع صورة التطبيق ورابط الفتح المباشر" else "Explanatory message with app icon & deep link"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MetallicSilver
                                            )
                                            Text(
                                                text = if (targetApp != null) "Deep Link → najmstore://app/${targetApp.id}" else "Deep Link → najmstore://app/__home__",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonCyan
                                            )
                                        }
                                    }
                                }
                            }

                            NajmGlowButton(
                                text = if (isArabic) "إرسال الإشعار الغني الآن" else "Send Rich Notification",
                                onClick = {
                                    if (titleAr.isNotBlank() && bodyAr.isNotBlank()) {
                                        onBroadcastNotification(
                                            titleAr,
                                            titleEn.ifBlank { titleAr },
                                            bodyAr,
                                            bodyEn.ifBlank { bodyAr },
                                            notifType,
                                            selectedAppId
                                        )
                                        titleAr = ""; titleEn = ""; bodyAr = ""; bodyEn = ""; selectedAppId = null
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("send_broadcast_notif_btn")
                            )
                        }
                    }
                }
            }

            isOwnerOrAdmin && selectedTab == 4 -> {
                // Users & Staff Role Management
                items(users, key = { it.uid }) { user ->
                    val currentRole = staffRoles.firstOrNull { it.uid == user.uid }?.role ?: user.role
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${user.email} • ${user.status}", style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                                    if (!user.phoneNumber.isNullOrBlank()) {
                                        Text("Tel: ${user.phoneNumber}", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Surface(shape = CircleShape, color = RoyalPurple.copy(alpha = 0.25f)) {
                                    Text(currentRole, color = NeonCyan, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("user", "moderator", "publisher", "admin")) { roleOpt ->
                                    FilterChip(
                                        selected = currentRole == roleOpt,
                                        onClick = { onAssignRole(user.uid, user.email, user.displayName, roleOpt) },
                                        label = { Text(roleOpt) }
                                    )
                                }
                                item {
                                    ActionPill(
                                        label = if (user.status == "banned") (if (isArabic) "فك الحظر" else "Unban") else (if (isArabic) "حظر" else "Ban"),
                                        icon = Icons.Filled.Block,
                                        tint = CrimsonAlert,
                                        onClick = {
                                            onUpdateUserStatus(user.uid, if (user.status == "banned") "active" else "banned")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // CMS, Categories, Reports & Immutable Audit Logs
                if (isOwnerOrAdmin) {
                    item {
                        var heroAr by remember(storeConfig) { mutableStateOf(storeConfig.heroTitleAr) }
                        var heroEn by remember(storeConfig) { mutableStateOf(storeConfig.heroTitleEn) }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (isArabic) "إدارة الواجهة الرئيسية والتصنيفات" else "Storefront CMS & Categories", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                OutlinedTextField(value = heroAr, onValueChange = { heroAr = it }, label = { Text("عنوان البانر بالعربية") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = heroEn, onValueChange = { heroEn = it }, label = { Text("Hero Banner English") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onSeedDefaults, modifier = Modifier.weight(1f)) {
                                        Text(if (isArabic) "تهيئة التصنيفات الافتراضية" else "Seed Default Categories")
                                    }
                                    NajmGlowButton(
                                        text = if (isArabic) "حفظ الواجهة" else "Save CMS",
                                        onClick = { onSaveStoreConfig(storeConfig.copy(heroTitleAr = heroAr, heroTitleEn = heroEn)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    items(reports, key = { "rep_${it.id}" }) { rep ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = CrimsonAlert) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rep.targetType}: ${rep.targetId}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                    Text("${rep.reason} (${rep.status})", color = MetallicMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (rep.status == "open") {
                                    IconButton(onClick = { onResolveReport(rep.id, "resolved") }) {
                                        Icon(Icons.Filled.Check, null, tint = EmeraldVerified)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(if (isArabic) "سجل العمليات الإدارية (Audit Log)" else "Admin Audit Log", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                }
                items(adminLogs.take(30), key = { it.id }) { log ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${log.action} -> ${log.targetId}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text("${log.adminEmail ?: log.adminUid} • ${log.details ?: ""}", style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun KpiCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, glowAccent = accent) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MetallicMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color = NeonCyan,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        }
    }
}
