package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StoreApp
import com.example.data.model.StoreCategory
import com.example.data.model.StoreConfig
import com.example.data.model.UserRole
import com.example.i18n.LocalNajmStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.NajmStarLogo
import com.example.ui.components.PremiumAppCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MetallicBorder
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalPurpleDeep

@Composable
fun StoreHomeScreen(
    apps: List<StoreApp>,
    categories: List<StoreCategory>,
    config: StoreConfig,
    isFirebaseReady: Boolean,
    effectiveRole: UserRole,
    unreadNotificationsCount: Int,
    userPhotoUrl: String?,
    onOpenSearch: () -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPublishApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNajmStrings.current
    val isArabic = strings.isArabic
    var activeCategoryId by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(apps, activeCategoryId) {
        if (activeCategoryId == null) apps else apps.filter { it.categoryId == activeCategoryId }
    }

    val featured = remember(filteredApps) {
        filteredApps.filter { it.featuredApp || it.pinnedHome || it.sectionTag == "featured" }
            .ifEmpty { filteredApps.take(5) }
    }
    val topDownloads = remember(filteredApps) {
        filteredApps.sortedByDescending { it.downloadCount }.take(10)
    }
    val newReleases = remember(filteredApps) {
        filteredApps.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(10)
    }
    val updatedApps = remember(filteredApps) {
        filteredApps.filter { it.sectionTag == "updated" || it.latestVersionCode > 1L }
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            .ifEmpty { filteredApps.sortedByDescending { it.updatedAt?.seconds ?: 0L }.take(8) }
    }
    val recommended = remember(filteredApps) {
        filteredApps.filter { it.sectionTag == "recommended" || it.averageRating >= 4.0 }
            .ifEmpty { filteredApps.shuffled().take(8) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        // Top Header Brand Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NajmStarLogo(modifier = Modifier.size(38.dp))
                    Column {
                        Text(
                            text = strings.brandTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MetallicSilver
                        )
                        Text(
                            text = strings.brandSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (effectiveRole != UserRole.USER && effectiveRole != UserRole.MODERATOR) {
                        Surface(
                            shape = CircleShape,
                            color = RoyalPurple.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenPublishApp)
                                .testTag("home_quick_publish_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Add, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isArabic) "نشر" else "Publish",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MetallicSilver
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = RoyalPurple) {
                                        Text(unreadNotificationsCount.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = strings.navNotifications,
                                tint = MetallicSilver
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_avatar"),
                        shape = CircleShape,
                        color = ObsidianElevated,
                        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.6f))
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userPhotoUrl,
                                contentDescription = strings.navProfile,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_owner_crest),
                                contentDescription = strings.navProfile,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Firebase unconfigured safety banner (requirement #20)
        if (!isFirebaseReady) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    glowAccent = AmberGold
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "إعداد Firebase مطلوب للمزامنة السحابية" else "Firebase Setup Required",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGold
                            )
                            Text(
                                text = if (isArabic) {
                                    "أضف ملف google-services.json لتفعيل تسجيل Google والنشر السحابي."
                                } else {
                                    "Add google-services.json to enable Google Sign-In and cloud publishing."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MetallicMuted
                            )
                        }
                    }
                }
            }
        }

        // Big Search Bar Pill
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("home_search_bar"),
                cornerRadius = 18.dp,
                glowAccent = NeonCyan,
                onClick = onOpenSearch
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = strings.navSearch, tint = NeonCyan)
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MetallicMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Cinematic Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(206.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        val promoAppId = config.promoTargetAppId ?: featured.firstOrNull()?.id
                        if (!promoAppId.isNullOrBlank()) onOpenApp(promoAppId)
                    }
                    .testTag("home_hero_banner")
            ) {
                if (!config.heroBannerUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = config.heroBannerUrl,
                        contentDescription = "Najm Store Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = painterResource(id = R.drawable.img_hero_banner)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "Najm Store Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    ObsidianBlack.copy(alpha = 0.72f),
                                    ObsidianBlack.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.VerifiedUser, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isArabic) "توقيع رقمي موثّق • SHA-256" else "Verified Signatures • SHA-256",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isArabic) config.heroTitleAr else config.heroTitleEn,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = (if (isArabic) config.heroSubtitleAr else config.heroSubtitleEn).orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicSilver.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Categories Horizontal Rail
        item {
            SectionHeader(title = strings.categories)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CategoryPill(
                        label = strings.allCategories,
                        icon = Icons.Filled.Star,
                        selected = activeCategoryId == null,
                        onClick = { activeCategoryId = null }
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    CategoryPill(
                        label = cat.displayName(isArabic),
                        icon = mapCategoryIcon(cat.iconKey),
                        selected = activeCategoryId == cat.id,
                        onClick = { activeCategoryId = if (activeCategoryId == cat.id) null else cat.id }
                    )
                }
            }
        }

        // Empty catalog state
        if (filteredApps.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_featured_card),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (isArabic) "لا توجد تطبيقات منشورة في هذا التصنيف حالياً" else "No published apps in this section yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MetallicSilver
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isArabic) {
                                "يمكن للمالك أو الحسابات التجارية الموثّقة رفع ونشر ملفات APK مباشرة من الهاتف."
                            } else {
                                "The store owner and verified commercial publishers can upload and publish APKs directly from phone."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MetallicMuted
                        )
                        if (effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.PUBLISHER) {
                            Spacer(Modifier.height(14.dp))
                            NajmGlowButton(
                                text = strings.publishNewApp,
                                onClick = onOpenPublishApp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            // Dynamic Owner-ordered sections
            val sections = config.sectionOrder.ifEmpty {
                listOf("featured", "top", "new", "updated", "recommended")
            }
            sections.forEach { key ->
                when (key) {
                    "featured" -> if (featured.isNotEmpty()) {
                        item(key = "sec_featured") {
                            HorizontalAppSection(
                                title = strings.featuredApps,
                                apps = featured,
                                isArabic = isArabic,
                                detailsLabel = strings.detailsButton,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                    "top" -> if (topDownloads.isNotEmpty()) {
                        item(key = "sec_top") {
                            HorizontalAppSection(
                                title = strings.topDownloads,
                                apps = topDownloads,
                                isArabic = isArabic,
                                detailsLabel = strings.detailsButton,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                    "new" -> if (newReleases.isNotEmpty()) {
                        item(key = "sec_new") {
                            HorizontalAppSection(
                                title = strings.newReleases,
                                apps = newReleases,
                                isArabic = isArabic,
                                detailsLabel = strings.detailsButton,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                    "updated" -> if (updatedApps.isNotEmpty()) {
                        item(key = "sec_updated") {
                            HorizontalAppSection(
                                title = strings.recentlyUpdated,
                                apps = updatedApps,
                                isArabic = isArabic,
                                detailsLabel = strings.detailsButton,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                    "recommended" -> if (recommended.isNotEmpty()) {
                        item(key = "sec_recommended") {
                            HorizontalAppSection(
                                title = strings.recommendedForYou,
                                apps = recommended,
                                isArabic = isArabic,
                                detailsLabel = strings.detailsButton,
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MetallicSilver,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
    )
}

@Composable
private fun HorizontalAppSection(
    title: String,
    apps: List<StoreApp>,
    isArabic: Boolean,
    detailsLabel: String,
    onOpenApp: (String) -> Unit
) {
    Column {
        SectionHeader(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(apps, key = { "${title}_${it.id}" }) { app ->
                PremiumAppCard(
                    app = app,
                    isArabic = isArabic,
                    detailsLabel = detailsLabel,
                    onClick = { onOpenApp(app.id) }
                )
            }
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) RoyalPurple.copy(alpha = 0.35f) else ObsidianElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) NeonCyan else MetallicBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) NeonCyan else MetallicMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MetallicSilver
            )
        }
    }
}

fun mapCategoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "sports_esports" -> Icons.Filled.SportsEsports
    "build" -> Icons.Filled.Build
    "school" -> Icons.Filled.School
    "photo_camera" -> Icons.Filled.CameraAlt
    "forum" -> Icons.Filled.Forum
    "palette" -> Icons.Filled.Palette
    "music_note" -> Icons.Filled.MusicNote
    else -> Icons.Filled.Star
}
