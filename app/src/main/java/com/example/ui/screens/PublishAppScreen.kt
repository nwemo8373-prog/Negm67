package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ParsedApkMetadata
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.formatFileSize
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
fun PublishAppScreen(
    existingApp: StoreApp?,
    categories: List<StoreCategory>,
    apkInspection: ParsedApkMetadata?,
    isInspectingApk: Boolean,
    uploadProgress: Float?,
    onInspectApkUri: (Uri) -> Unit,
    onClearInspection: () -> Unit,
    onPublish: (
        draft: StoreApp,
        apkUri: Uri?,
        customIconUri: Uri?,
        bannerUri: Uri?,
        screenshotUris: List<Uri>,
        updateExistingAppId: String?,
        sendNotification: Boolean
    ) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic

    var selectedApkUri by remember { mutableStateOf<Uri?>(null) }
    var customIconUri by remember { mutableStateOf<Uri?>(null) }
    var bannerUri by remember { mutableStateOf<Uri?>(null) }
    val screenshotUris = remember { mutableStateListOf<Uri>() }

    var titleAr by remember { mutableStateOf(existingApp?.titleAr ?: "") }
    var titleEn by remember { mutableStateOf(existingApp?.titleEn ?: "") }
    var shortDesc by remember { mutableStateOf(existingApp?.shortDescription ?: "") }
    var fullDesc by remember { mutableStateOf(existingApp?.fullDescription ?: "") }
    var developerName by remember { mutableStateOf(existingApp?.developerName ?: "") }
    var selectedCategoryId by remember { mutableStateOf(existingApp?.categoryId ?: "tools") }
    var languageSupport by remember { mutableStateOf(existingApp?.languageSupport ?: "العربية / English") }
    var keywordsText by remember { mutableStateOf(existingApp?.keywords?.joinToString(", ") ?: "") }
    var featuresText by remember { mutableStateOf(existingApp?.features?.joinToString("\n") ?: "") }
    var releaseNotes by remember { mutableStateOf(existingApp?.releaseNotes ?: "") }
    var websiteUrl by remember { mutableStateOf(existingApp?.websiteUrl ?: "") }
    var supportUrl by remember { mutableStateOf(existingApp?.supportUrl ?: "") }
    var privacyUrl by remember { mutableStateOf(existingApp?.privacyUrl ?: "") }
    var ageRating by remember { mutableStateOf(existingApp?.ageRating ?: "3+") }
    var pricingType by remember { mutableStateOf(existingApp?.pricingType ?: "free") }
    var sendLaunchNotification by remember { mutableStateOf(true) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Auto-fill from parsed APK metadata
    LaunchedEffect(apkInspection) {
        if (apkInspection != null && apkInspection.isValidApk) {
            if (titleEn.isBlank()) titleEn = apkInspection.appLabel
            if (titleAr.isBlank()) titleAr = apkInspection.appLabel
        }
    }

    // SAF APK / AAB Document Picker (Zero broad storage permissions)
    val apkSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedApkUri = uri
            onInspectApkUri(uri)
        }
    }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) customIconUri = uri }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) bannerUri = uri }

    val screenshotsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) screenshotUris.addAll(uris)
    }

    fun buildAppDraft(targetStatus: String): StoreApp? {
        val pkg = apkInspection?.packageName?.takeIf { it.isNotBlank() } ?: existingApp?.packageName ?: ""
        if (pkg.isBlank()) {
            formError = if (isArabic) "يرجى اختيار ملف APK صالح أولاً" else "Please select a valid APK file first"
            return null
        }
        if (apkInspection != null && !apkInspection.isValidApk) {
            formError = apkInspection.errorMessage ?: "Invalid APK file"
            return null
        }
        if (titleAr.isBlank() || titleEn.isBlank() || shortDesc.isBlank() || fullDesc.isBlank() || developerName.isBlank()) {
            formError = if (isArabic) "أكمل الحقول الأساسية (الاسم العربي، الإنجليزي، الوصف، والمطور)" else "Fill all required app details"
            return null
        }
        formError = null
        return StoreApp(
            id = existingApp?.id ?: "",
            packageName = pkg,
            titleAr = titleAr.trim(),
            titleEn = titleEn.trim(),
            shortDescription = shortDesc.trim(),
            fullDescription = fullDesc.trim(),
            iconUrl = existingApp?.iconUrl,
            bannerUrl = existingApp?.bannerUrl,
            screenshots = existingApp?.screenshots ?: emptyList(),
            categoryId = selectedCategoryId,
            developerName = developerName.trim(),
            latestVersionCode = apkInspection?.versionCode ?: existingApp?.latestVersionCode ?: 1L,
            latestVersionName = apkInspection?.versionName?.takeIf { it.isNotBlank() } ?: existingApp?.latestVersionName ?: "1.0.0",
            apkUrl = existingApp?.apkUrl,
            fileSizeBytes = apkInspection?.fileSizeBytes ?: existingApp?.fileSizeBytes ?: 0L,
            sha256 = apkInspection?.sha256?.takeIf { it.isNotBlank() } ?: existingApp?.sha256,
            signingCertificate = apkInspection?.signingCertSha256?.takeIf { it.isNotBlank() } ?: existingApp?.signingCertificate,
            minSdk = (apkInspection?.minSdk ?: existingApp?.minSdk?.toInt() ?: 24).toLong(),
            languageSupport = languageSupport.trim(),
            keywords = keywordsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(20),
            features = featuresText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(20),
            permissionsList = apkInspection?.permissions ?: existingApp?.permissionsList ?: emptyList(),
            releaseNotes = releaseNotes.trim().ifBlank { null },
            websiteUrl = websiteUrl.trim().ifBlank { null },
            supportUrl = supportUrl.trim().ifBlank { null },
            privacyUrl = privacyUrl.trim().ifBlank { null },
            ageRating = ageRating,
            pricingType = pricingType,
            sectionTag = if (existingApp != null) "updated" else "new",
            status = targetStatus
        )
    }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("publish_app_screen"),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onClearInspection(); onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                }
                Text(
                    text = if (existingApp != null) (if (isArabic) "تحديث / تعديل التطبيق" else "Update / Edit App") else strings.publishNewApp,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }

        // Step 1: SAF APK / AAB Selector
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonCyan) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "1. اختيار حزمة التطبيق (Storage Access Framework)" else "1. Select APK / AAB Package (SAF)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = if (isArabic) {
                            "اختر ملف APK مباشرة من ملفات الهاتف، Downloads، مدير الملفات، أو التخزين الخارجي دون أي أذونات وصول شاملة."
                        } else {
                            "Pick an APK from Phone Files, Downloads, File Manager, or External Storage with zero broad storage permissions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicMuted
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NajmGlowButton(
                            text = if (isArabic) "اختيار APK من الجهاز / Downloads" else "Pick APK via File Manager",
                            onClick = {
                                apkSafLauncher.launch(
                                    arrayOf(
                                        "application/vnd.android.package-archive",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_apk_saf_btn")
                        )
                    }

                    if (isInspectingApk) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = NeonCyan)
                            Text(if (isArabic) "جاري فحص حزمة APK واستخراج التوقيع..." else "Inspecting APK & signing certificate...", color = MetallicSilver)
                        }
                    }

                    if (apkInspection != null) {
                        if (apkInspection.isValidApk) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, EmeraldVerified.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (apkInspection.iconBitmap != null) {
                                        Image(
                                            bitmap = apkInspection.iconBitmap.asImageBitmap(),
                                            contentDescription = "Extracted Icon",
                                            modifier = Modifier.size(54.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.CheckCircle, null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                                            Text(apkInspection.appLabel, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text("${apkInspection.packageName} • v${apkInspection.versionName} (${apkInspection.versionCode})", color = NeonCyan, style = MaterialTheme.typography.bodyMedium)
                                        Text("Min SDK ${apkInspection.minSdk} • ${formatFileSize(apkInspection.fileSizeBytes)} • ${apkInspection.permissions.size} permissions", color = MetallicMuted, style = MaterialTheme.typography.labelMedium)
                                        Text("SHA-256: ${apkInspection.sha256.take(22)}...", color = MetallicMuted, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianElevated,
                                border = BorderStroke(1.dp, if (apkInspection.isAabBundle) AmberGold else CrimsonAlert)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Warning, null, tint = if (apkInspection.isAabBundle) AmberGold else CrimsonAlert)
                                    Text(
                                        text = apkInspection.errorMessage ?: "Invalid APK",
                                        color = MetallicSilver,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 2: App Metadata Form
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "2. بيانات التطبيق" else "2. App Details", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("اسم التطبيق بالعربية *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("English App Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = developerName, onValueChange = { developerName = it }, label = { Text(if (isArabic) "اسم المطور / الاستوديو *" else "Developer Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shortDesc, onValueChange = { shortDesc = it }, label = { Text(if (isArabic) "وصف مختصر *" else "Short Description *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullDesc, onValueChange = { fullDesc = it }, label = { Text(if (isArabic) "وصف كامل *" else "Full Description *") }, maxLines = 4, modifier = Modifier.fillMaxWidth())

                    Text(if (isArabic) "التصنيف" else "Category", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(categories) { _, cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.displayName(isArabic)) }
                            )
                        }
                    }

                    OutlinedTextField(value = releaseNotes, onValueChange = { releaseNotes = it }, label = { Text(if (isArabic) "ملاحظات الإصدار" else "Release Notes") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = featuresText, onValueChange = { featuresText = it }, label = { Text(if (isArabic) "المميزات (سطر لكل ميزة)" else "Features (one per line)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = keywordsText, onValueChange = { keywordsText = it }, label = { Text(if (isArabic) "الكلمات المفتاحية (مفصولة بفاصلة)" else "Keywords (comma separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = languageSupport, onValueChange = { languageSupport = it }, label = { Text(if (isArabic) "اللغات المدعومة" else "Supported Languages") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text(if (isArabic) "الموقع الرسمي" else "Website URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportUrl, onValueChange = { supportUrl = it }, label = { Text(if (isArabic) "رابط الدعم" else "Support URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = privacyUrl, onValueChange = { privacyUrl = it }, label = { Text(if (isArabic) "سياسة الخصوصية" else "Privacy Policy URL") }, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("free", "paid").forEach { pt ->
                            FilterChip(
                                selected = pricingType == pt,
                                onClick = { pricingType = pt },
                                label = { Text(if (pt == "free") (if (isArabic) "مجاني" else "Free") else (if (isArabic) "مدفوع" else "Paid")) }
                            )
                        }
                        listOf("3+", "7+", "12+", "16+").forEach { age ->
                            FilterChip(selected = ageRating == age, onClick = { ageRating = age }, label = { Text(age) })
                        }
                    }
                }
            }
        }

        // Step 3: Media & Screenshots Manager (Photo Picker)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "3. الأيقونة وصور التطبيق" else "3. Icon, Banner & Screenshots", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.UploadFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "أيقونة مخصصة" else "Custom Icon")
                        }
                        OutlinedButton(
                            onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "صورة الغلاف" else "Cover Banner")
                        }
                    }

                    OutlinedButton(
                        onClick = { screenshotsPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "إضافة لقطات شاشة (${screenshotUris.size})" else "Add Screenshots (${screenshotUris.size})")
                    }

                    if (screenshotUris.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(screenshotUris) { idx, uri ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(90.dp, 140.dp)
                                    ) {
                                        AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop)
                                    }
                                    Row {
                                        if (idx > 0) {
                                            IconButton(onClick = {
                                                val item = screenshotUris.removeAt(idx)
                                                screenshotUris.add(idx - 1, item)
                                            }) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move Up", tint = NeonCyan)
                                            }
                                        }
                                        IconButton(onClick = { screenshotUris.removeAt(idx) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = CrimsonAlert)
                                        }
                                        if (idx < screenshotUris.lastIndex) {
                                            IconButton(onClick = {
                                                val item = screenshotUris.removeAt(idx)
                                                screenshotUris.add(idx + 1, item)
                                            }) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move Down", tint = NeonCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sendLaunchNotification, onCheckedChange = { sendLaunchNotification = it })
                        Text(
                            text = if (isArabic) "إرسال إشعار فوري مميز لجميع المستخدمين عند النشر" else "Send rich notification to all users upon publish",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MetallicSilver
                        )
                    }
                }
            }
        }

        // Upload Progress & Actions
        item {
            if (formError != null) {
                Text(formError!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
            }
            if (uploadProgress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${(uploadProgress * 100).toInt()}% — ${if (isArabic) "جاري رفع الملفات إلى السحابة..." else "Uploading to Firebase Storage..."}",
                        color = NeonCyan
                    )
                    LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (buildAppDraft("published") != null) showPreviewDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Preview, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "معاينة" else "Preview")
                }
                OutlinedButton(
                    enabled = uploadProgress == null,
                    onClick = {
                        val draft = buildAppDraft("draft") ?: return@OutlinedButton
                        onPublish(draft, selectedApkUri, customIconUri, bannerUri, screenshotUris.toList(), existingApp?.id, false)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isArabic) "حفظ كمسودة" else "Save Draft")
                }
            }
            Spacer(Modifier.height(10.dp))
            NajmGlowButton(
                text = if (isArabic) "نشر التطبيق الآن" else "Publish App",
                enabled = uploadProgress == null,
                onClick = {
                    val draft = buildAppDraft("published") ?: return@NajmGlowButton
                    onPublish(draft, selectedApkUri, customIconUri, bannerUri, screenshotUris.toList(), existingApp?.id, sendLaunchNotification)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_submit_btn")
            )
        }
    }
    }

    if (showPreviewDialog) {
        val draft = buildAppDraft("published")
        if (draft != null) {
            AlertDialog(
                onDismissRequest = { showPreviewDialog = false },
                title = { Text(if (isArabic) "معاينة صفحة التطبيق" else "Store Page Preview") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(draft.displayTitle(isArabic), style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${draft.developerName} • ${draft.packageName}", color = NeonCyan)
                        Text("v${draft.latestVersionName} (${draft.latestVersionCode}) • ${formatFileSize(draft.fileSizeBytes)}", color = MetallicMuted)
                        Text(draft.shortDescription, color = MetallicSilver)
                        Text(draft.fullDescription, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPreviewDialog = false }) {
                        Text("OK", color = NeonCyan)
                    }
                }
            )
        }
    }
}
