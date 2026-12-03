package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.apk.ApkDownloaderAndInstaller
import com.example.data.model.ActiveDownloadState
import com.example.data.model.DownloadPhase
import com.example.data.model.DownloadRecord
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.formatCompactCount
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
import com.example.ui.viewmodel.SortOption
import java.io.File

@Composable
fun SmartSearchScreen(
    apps: List<StoreApp>,
    categories: List<StoreCategory>,
    query: String,
    selectedCategoryId: String?,
    minRating: Int,
    sortOption: SortOption,
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onCategorySelect: (String?) -> Unit,
    onMinRatingSelect: (Int) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onOpenApp: (String) -> Unit
) {
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic

    val suggestions = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else apps.flatMap { listOf(it.titleAr, it.titleEn, it.developerName) }
            .distinct()
            .filter { it.lowercase().contains(q) && it.lowercase() != q }
            .take(5)
    }

    val results = remember(apps, query, selectedCategoryId, minRating, sortOption) {
        val q = query.trim().lowercase()
        val filtered = apps.filter { app ->
            val matchesQuery = q.isEmpty() ||
                app.titleAr.lowercase().contains(q) ||
                app.titleEn.lowercase().contains(q) ||
                app.developerName.lowercase().contains(q) ||
                app.shortDescription.lowercase().contains(q) ||
                app.fullDescription.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                app.keywords.any { it.lowercase().contains(q) }
            val matchesCat = selectedCategoryId == null || app.categoryId == selectedCategoryId
            val matchesRating = app.averageRating >= minRating || (minRating == 0)
            matchesQuery && matchesCat && matchesRating
        }
        when (sortOption) {
            SortOption.POPULAR -> filtered.sortedByDescending { it.downloadCount }
            SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.UPDATED -> filtered.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            SortOption.RATING -> filtered.sortedByDescending { it.averageRating }
        }
    }

    val trending = remember(apps) { apps.sortedByDescending { it.downloadCount }.take(5) }

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("smart_search_screen"),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = NeonCyan) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = MetallicMuted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onCommitSearch(query) }),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input_field")
            )
        }

        // Auto-suggestions
        if (suggestions.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions) { s ->
                        Surface(
                            shape = CircleShape,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable {
                                onQueryChange(s)
                                onCommitSearch(s)
                            }
                        ) {
                            Text(
                                text = s,
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Category & Rating & Sort filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text(strings.allCategories) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { onCategorySelect(if (selectedCategoryId == cat.id) null else cat.id) },
                        label = { Text(cat.displayName(isArabic)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = minRating == 4,
                        onClick = { onMinRatingSelect(if (minRating == 4) 0 else 4) },
                        label = { Text("4★+") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                    )
                }
                items(SortOption.entries) { opt ->
                    val label = when (opt) {
                        SortOption.POPULAR -> if (isArabic) "الأكثر تحميلاً" else "Top Downloads"
                        SortOption.NEWEST -> if (isArabic) "الأحدث نشراً" else "Newest"
                        SortOption.UPDATED -> if (isArabic) "آخر تحديث" else "Updated"
                        SortOption.RATING -> if (isArabic) "الأعلى تقييماً" else "Top Rated"
                    }
                    FilterChip(
                        selected = sortOption == opt,
                        onClick = { onSortChange(opt) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalPurple)
                    )
                }
            }
        }

        // Recent searches & Trending when query is blank
        if (query.isBlank() && recentSearches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.History, null, tint = MetallicMuted, modifier = Modifier.size(18.dp))
                        Text(if (isArabic) "عمليات البحث الأخيرة" else "Recent Searches", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                    }
                    TextButton(onClick = onClearRecentSearches) {
                        Text(if (isArabic) "مسح" else "Clear", color = NeonCyan)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentSearches) { item ->
                        Surface(
                            shape = CircleShape,
                            color = ObsidianElevated,
                            modifier = Modifier.clickable { onQueryChange(item) }
                        ) {
                            Text(item, color = MetallicSilver, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }

        if (query.isBlank() && trending.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.TrendingUp, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Text(if (isArabic) "الأكثر بحثاً وتحميلاً" else "Trending Apps", style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                }
            }
        }

        items(results, key = { it.id }) { app ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_result_${app.id}"),
                onClick = {
                    if (query.isNotBlank()) onCommitSearch(query)
                    onOpenApp(app.id)
                }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconThumbnail(
                        iconUrl = app.iconUrl,
                        contentDescription = app.displayTitle(isArabic),
                        size = 56.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.displayTitle(isArabic), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.developerName, style = MaterialTheme.typography.bodyMedium, color = MetallicMuted, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Star, null, tint = AmberGold, modifier = Modifier.size(14.dp))
                            Text(if (app.reviewCount > 0) String.format("%.1f", app.averageRating) else "5.0", color = MetallicSilver, style = MaterialTheme.typography.labelMedium)
                            Icon(Icons.Filled.Download, null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Text(formatCompactCount(app.downloadCount), color = MetallicMuted, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun DownloadsScreen(
    activeDownloads: Map<String, ActiveDownloadState>,
    history: List<DownloadRecord>,
    apps: List<StoreApp>,
    onRetryDownload: (StoreApp) -> Unit,
    onCancelDownload: (String) -> Unit,
    onRemoveActive: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic
    val activeList = activeDownloads.values.toList()

    NajmAuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("downloads_screen"),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item {
            Text(
                text = strings.navDownloads,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
        }

        if (activeList.isNotEmpty()) {
            item {
                Text(
                    text = if (isArabic) "التنزيلات الجارية والمكتملة محلياً" else "Active & Local Downloads",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan
                )
            }
            items(activeList, key = { it.appId }) { dl ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = when (dl.phase) {
                        DownloadPhase.READY_TO_INSTALL -> EmeraldVerified
                        DownloadPhase.FAILED -> CrimsonAlert
                        else -> NeonCyan
                    }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dl.appTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "v${dl.versionName} • ${formatFileSize(dl.fileSizeBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MetallicMuted
                                )
                            }
                            when (dl.phase) {
                                DownloadPhase.DOWNLOADING, DownloadPhase.VERIFYING_SHA256, DownloadPhase.QUEUED -> {
                                    IconButton(onClick = { onCancelDownload(dl.appId) }) {
                                        Icon(Icons.Filled.Cancel, contentDescription = strings.cancelButton, tint = CrimsonAlert)
                                    }
                                }
                                DownloadPhase.READY_TO_INSTALL -> {
                                    IconButton(
                                        onClick = {
                                            val f = dl.localFilePath?.let { File(it) }
                                            if (f != null && f.exists()) {
                                                if (!ApkDownloaderAndInstaller.canRequestPackageInstalls(context)) {
                                                    context.startActivity(ApkDownloaderAndInstaller.createUnknownSourcesSettingsIntent(context))
                                                } else {
                                                    ApkDownloaderAndInstaller.launchSystemInstaller(context, f)
                                                        .onFailure { onShowMessage(it.localizedMessage ?: "Install failed") }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.InstallMobile, contentDescription = strings.installButton, tint = EmeraldVerified)
                                    }
                                }
                                DownloadPhase.FAILED, DownloadPhase.CANCELLED -> {
                                    Row {
                                        val matchingApp = apps.firstOrNull { it.id == dl.appId }
                                        if (matchingApp != null) {
                                            IconButton(onClick = { onRetryDownload(matchingApp) }) {
                                                Icon(Icons.Filled.Refresh, contentDescription = strings.retryButton, tint = NeonCyan)
                                            }
                                        }
                                        IconButton(onClick = { onRemoveActive(dl.appId) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = MetallicMuted)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        if (dl.phase == DownloadPhase.DOWNLOADING || dl.phase == DownloadPhase.VERIFYING_SHA256) {
                            LinearProgressIndicator(
                                progress = { dl.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = NeonCyan,
                                trackColor = ObsidianElevated
                            )
                        } else if (dl.phase == DownloadPhase.READY_TO_INSTALL) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.CheckCircle, null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isArabic) "تم التحقق من SHA-256 وجاهز للتثبيت" else "SHA-256 verified & ready to install",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldVerified
                                )
                            }
                        } else if (dl.phase == DownloadPhase.FAILED) {
                            Text(
                                text = dl.errorMessage ?: (if (isArabic) "فشل التنزيل" else "Download failed"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isArabic) "سجل التنزيلات السحابي" else "Download History",
                style = MaterialTheme.typography.titleMedium,
                color = MetallicSilver
            )
        }

        if (history.isEmpty() && activeList.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Download, null, tint = MetallicMuted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isArabic) "لا توجد تنزيلات مسجلة بعد" else "No downloads recorded yet",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MetallicMuted
                        )
                    }
                }
            }
        }

        items(history, key = { it.id }) { rec ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenApp(rec.appId) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.appTitle, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                        Text(
                            text = "v${rec.versionName} • ${rec.status}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (rec.status == "completed") EmeraldVerified else CrimsonAlert
                        )
                    }
                    IconButton(onClick = { onDeleteHistory(rec.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MetallicMuted)
                    }
                }
            }
        }
    }
    }
}
