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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.components.AppIconThumbnail
import com.example.ui.components.FirebaseStatusChip
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAuroraBackground
import com.example.ui.components.NajmGlowButton
import com.example.ui.components.NajmStarLogo
import com.example.ui.components.PremiumAppCard
import com.example.ui.components.RankedAppRowCard
import com.example.ui.components.SpotlightAppCard
import com.example.ui.components.formatFileSize
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple

@Composable
fun StoreHomeScreen(
    apps: List<StoreApp>,
    categories: List<StoreCategory>,
    config: StoreConfig,
    isFirebaseReady: Boolean,
    firebaseProjectId: String? = null,
    isSignedIn: Boolean = true,
    effectiveRole: UserRole,
    unreadNotificationsCount: Int,
    userPhotoUrl: String?,
    onOpenSearch: () -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPublishApp: () -> Unit,
    onQuickGoogleAuth: ((Boolean) -> Unit)? = null,
    onInitializeCloudStore: () -> Unit = {},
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
        filteredApps.sortedByDescending { it.downloadCount }.take(5)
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
            .ifEmpty { filteredApps.take(8) }
    }

    val heroSlidesCount = (1 + featured.take(3).size).coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { heroSlidesCount })

    NajmAuroraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("store_home_list"),
            contentPadding = PaddingValues(bottom = 116.dp)
        ) {
            // Editorial Top Header Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NajmStarLogo(modifier = Modifier.size(38.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.brandTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PlatinumWhite
                                )
                                FirebaseStatusChip(
                                    isReady = isFirebaseReady,
                                    projectId = firebaseProjectId,
                                    isArabic = isArabic,
                                    onClick = onOpenProfile
                                )
                            }
                            Text(
                                text = strings.brandSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MetallicMuted
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (effectiveRole != UserRole.USER && effectiveRole != UserRole.MODERATOR) {
                            Surface(
                                shape = CircleShape,
                                color = RoyalPurple.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.48f)),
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
                                        color = PlatinumWhite,
                                        fontWeight = FontWeight.Bold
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
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_profile_avatar"),
                            shape = CircleShape,
                            color = ObsidianElevated,
                            border = BorderStroke(1.5.dp, HairlineBorderBright)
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

            // Sleek Pill Search Trigger
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("home_search_bar"),
                    cornerRadius = 26.dp,
                    onClick = onOpenSearch
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = strings.navSearch, tint = NeonCyan)
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MetallicMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Shield, null, tint = NeonCyan, modifier = Modifier.size(12.dp))
                                Text("APK", style = MaterialTheme.typography.labelMedium, color = MetallicSilver)
                            }
                        }
                    }
                }
            }

            // Interactive Hero Spotlight Carousel (HorizontalPager)
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_hero_banner")
                    ) { page ->
                        if (page == 0) {
                            MainEditorialHeroBanner(
                                config = config,
                                isArabic = isArabic,
                                onClick = {
                                    val target = config.promoTargetAppId ?: featured.firstOrNull()?.id
                                    if (!target.isNullOrBlank()) onOpenApp(target)
                                    else onOpenProfile()
                                }
                            )
                        } else {
                            val slideApp = featured.getOrNull(page - 1)
                            if (slideApp != null) {
                                FeaturedSlideBanner(
                                    app = slideApp,
                                    isArabic = isArabic,
                                    actionLabel = strings.detailsButton,
                                    onClick = { onOpenApp(slideApp.id) }
                                )
                            }
                        }
                    }

                    if (heroSlidesCount > 1) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(heroSlidesCount) { idx ->
                                val selected = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (selected) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) NeonCyan else HairlineBorderBright)
                                )
                            }
                        }
                    }
                }
            }

            // Guest Quick Google Sign-In & Account Creation Strip
            if (!isSignedIn) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("home_guest_google_card"),
                        cornerRadius = 20.dp,
                        glowAccent = NeonCyan
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "انضم إلى متجر نجم بحساب Google" else "Sign In or Create Account with Google",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PlatinumWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "مزامنة سحابية للتنزيلات والتقييمات والحساب التجاري"
                                        } else {
                                            "Sync downloads, reviews & publisher requests in real time"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MetallicMuted
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = RoyalPurple,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            if (onQuickGoogleAuth != null) onQuickGoogleAuth(false) else onOpenProfile()
                                        }
                                        .testTag("home_google_signin_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.Login, null, tint = PlatinumWhite, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isArabic) "دخول Google" else "Google Sign-In",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PlatinumWhite,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianElevated,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            if (onQuickGoogleAuth != null) onQuickGoogleAuth(true) else onOpenProfile()
                                        }
                                        .testTag("home_google_signup_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isArabic) "حساب جديد" else "Create Account",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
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

            // Polished Empty / First-Boot Cloud Catalog State
            if (filteredApps.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        cornerRadius = 24.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(156.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_featured_card),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.92f))
                                            )
                                        )
                                )
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isArabic) "بانتظار أول إصدارات السحابة" else "Ready for Your First Cloud Releases",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PlatinumWhite
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (isArabic) {
                                        "المتجر متصل بنجاح بـ Firebase. يمكن للمالك أو الناشرين التجاريين رفع ملفات APK فوراً من الهاتف."
                                    } else {
                                        "Connected to Firebase Cloud. Store Owner and verified commercial studios can publish APK packages directly from mobile."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MetallicMuted
                                )
                                Spacer(Modifier.height(16.dp))
                                if (effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN || effectiveRole == UserRole.PUBLISHER) {
                                    NajmGlowButton(
                                        text = strings.publishNewApp,
                                        onClick = onOpenPublishApp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (effectiveRole == UserRole.OWNER || effectiveRole == UserRole.ADMIN) {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = onInitializeCloudStore,
                                            modifier = Modifier.fillMaxWidth(),
                                            border = BorderStroke(1.dp, HairlineBorderBright)
                                        ) {
                                            Icon(Icons.Filled.CloudSync, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isArabic) "تهيئة التصنيفات على السحابة" else "Initialize Cloud Categories",
                                                color = NeonCyan
                                            )
                                        }
                                    }
                                } else if (!isSignedIn) {
                                    NajmGlowButton(
                                        text = if (isArabic) "تسجيل الدخول لإدارة المتجر أو النشر" else "Sign In to Manage or Publish",
                                        onClick = onOpenProfile,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val sections = config.sectionOrder.ifEmpty {
                    listOf("featured", "top", "new", "updated", "recommended")
                }
                sections.forEach { key ->
                    when (key) {
                        "featured" -> if (featured.isNotEmpty()) {
                            item(key = "sec_featured") {
                                SectionHeader(title = strings.featuredApps)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(featured, key = { "spot_${it.id}" }) { app ->
                                        SpotlightAppCard(
                                            app = app,
                                            isArabic = isArabic,
                                            actionLabel = strings.detailsButton,
                                            onClick = { onOpenApp(app.id) }
                                        )
                                    }
                                }
                            }
                        }
                        "top" -> if (topDownloads.isNotEmpty()) {
                            item(key = "sec_top") {
                                SectionHeader(title = strings.topDownloads)
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    topDownloads.forEachIndexed { index, app ->
                                        RankedAppRowCard(
                                            rank = index + 1,
                                            app = app,
                                            isArabic = isArabic,
                                            actionLabel = strings.detailsButton,
                                            onClick = { onOpenApp(app.id) }
                                        )
                                    }
                                }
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
}

@Composable
private fun MainEditorialHeroBanner(
    config: StoreConfig,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, HairlineBorderBright)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                                ObsidianBlack.copy(alpha = 0.55f),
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
                Surface(
                    shape = CircleShape,
                    color = ObsidianBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, null, tint = NeonCyan, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (isArabic) "توقيع رقمي موثّق • SHA-256" else "Verified Signatures • SHA-256",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isArabic) config.heroTitleAr else config.heroTitleEn,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PlatinumWhite,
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
}

@Composable
private fun FeaturedSlideBanner(
    app: StoreApp,
    isArabic: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val cover = app.bannerUrl ?: app.screenshots.firstOrNull()
            if (!cover.isNullOrBlank()) {
                AsyncImage(
                    model = cover,
                    contentDescription = app.displayTitle(isArabic),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_featured_card),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianBlack.copy(alpha = 0.25f), ObsidianBlack.copy(alpha = 0.94f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppIconThumbnail(app.iconUrl, app.displayTitle(isArabic), size = 64.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "تطبيق مختار" else "Spotlight Release",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = app.displayTitle(isArabic),
                        style = MaterialTheme.typography.titleLarge,
                        color = PlatinumWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${app.developerName} • ${formatFileSize(app.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicSilver.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = RoyalPurple,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = PlatinumWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(NeonCyan, RoyalPurple)))
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PlatinumWhite,
            fontWeight = FontWeight.Bold
        )
    }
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
        shape = CircleShape,
        color = if (selected) RoyalPurple.copy(alpha = 0.34f) else ObsidianElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) NeonCyan else HairlineBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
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
                color = if (selected) PlatinumWhite else MetallicSilver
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
