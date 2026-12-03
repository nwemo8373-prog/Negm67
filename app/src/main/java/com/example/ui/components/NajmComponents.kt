package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StoreApp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianCardSurface
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SpaceGroteskFont

@Composable
fun NajmAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle top-right royal violet ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalPurple.copy(alpha = 0.16f),
                        RoyalPurpleDeep.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.88f, size.height * 0.08f)
            )
            // Subtle bottom-left precision cyan ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.72f),
                    radius = size.maxDimension * 0.44f
                ),
                radius = size.maxDimension * 0.44f,
                center = Offset(size.width * 0.10f, size.height * 0.72f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    glowAccent: Color = HairlineBorderBright,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val borderBrush = if (glowAccent == HairlineBorderBright || glowAccent == RoyalPurple) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.13f),
                HairlineBorder,
                RoyalPurple.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                glowAccent.copy(alpha = 0.48f),
                HairlineBorder,
                glowAccent.copy(alpha = 0.18f)
            )
        )
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = ObsidianGlass,
        border = BorderStroke(width = 1.dp, brush = borderBrush),
        tonalElevation = 2.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun NajmGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentStart: Color = RoyalPurple,
    accentEnd: Color = NeonCyan
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = PlatinumWhite,
            disabledContainerColor = ObsidianElevated
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(
                        if (enabled) listOf(accentStart, accentEnd)
                        else listOf(ObsidianElevated, ObsidianElevated)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) PlatinumWhite else MetallicMuted,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sculpted 4-point faceted Obsidian & Platinum star prism matching ic_najm_foreground 1:1.
 */
@Composable
fun NajmStarLogo(
    modifier: Modifier = Modifier,
    glowPulse: Float = 1f
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.45f
        val rWaist = size.minDimension * 0.135f

        // Ambient radial prism halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    RoyalPurple.copy(alpha = 0.28f * glowPulse),
                    NeonCyan.copy(alpha = 0.16f * glowPulse),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.52f
            ),
            radius = size.minDimension * 0.52f,
            center = Offset(cx, cy)
        )

        val top = Offset(cx, cy - rOuter)
        val right = Offset(cx + rOuter, cy)
        val bottom = Offset(cx, cy + rOuter)
        val left = Offset(cx - rOuter, cy)

        val ne = Offset(cx + rWaist, cy - rWaist)
        val se = Offset(cx + rWaist, cy + rWaist)
        val sw = Offset(cx - rWaist, cy + rWaist)
        val nw = Offset(cx - rWaist, cy - rWaist)
        val center = Offset(cx, cy)

        // Bright upper-left facets (platinum refraction)
        val nwFacet = Path().apply {
            moveTo(center.x, center.y)
            lineTo(top.x, top.y)
            lineTo(nw.x, nw.y)
            lineTo(left.x, left.y)
            close()
        }
        drawPath(
            path = nwFacet,
            brush = Brush.linearGradient(
                colors = listOf(PlatinumWhite, RoyalPurple.copy(alpha = 0.85f)),
                start = top,
                end = center
            )
        )

        // Cyan-violet specular lower-right facets
        val seFacet = Path().apply {
            moveTo(center.x, center.y)
            lineTo(right.x, right.y)
            lineTo(se.x, se.y)
            lineTo(bottom.x, bottom.y)
            close()
        }
        drawPath(
            path = seFacet,
            brush = Brush.linearGradient(
                colors = listOf(RoyalPurpleDeep, NeonCyan),
                start = center,
                end = right
            )
        )

        // Right-top shaded obsidian facet
        val neFacet = Path().apply {
            moveTo(center.x, center.y)
            lineTo(top.x, top.y)
            lineTo(ne.x, ne.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(
            path = neFacet,
            brush = Brush.linearGradient(
                colors = listOf(ObsidianElevated, RoyalPurple.copy(alpha = 0.9f)),
                start = center,
                end = ne
            )
        )

        // Bottom-left shaded obsidian facet
        val swFacet = Path().apply {
            moveTo(center.x, center.y)
            lineTo(left.x, left.y)
            lineTo(sw.x, sw.y)
            lineTo(bottom.x, bottom.y)
            close()
        }
        drawPath(
            path = swFacet,
            brush = Brush.linearGradient(
                colors = listOf(ObsidianElevated, NeonCyan.copy(alpha = 0.65f)),
                start = sw,
                end = center
            )
        )

        // Crisp metallic platinum bevel outline
        val outline = Path().apply {
            moveTo(top.x, top.y)
            lineTo(ne.x, ne.y)
            lineTo(right.x, right.y)
            lineTo(se.x, se.y)
            lineTo(bottom.x, bottom.y)
            lineTo(sw.x, sw.y)
            lineTo(left.x, left.y)
            lineTo(nw.x, nw.y)
            close()
        }
        drawPath(
            path = outline,
            brush = Brush.linearGradient(
                colors = listOf(PlatinumWhite, MetallicSilver.copy(alpha = 0.5f), NeonCyan),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            style = Stroke(width = (size.minDimension * 0.036f).coerceAtLeast(1.4f))
        )
    }
}

@Composable
fun AppIconThumbnail(
    iconUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val corner = (size * 0.25f).coerceIn(10.dp, 22.dp)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(corner),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = painterResource(id = R.drawable.ic_najm_foreground)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(listOf(ObsidianElevated, ObsidianBlack))
                    ),
                contentAlignment = Alignment.Center
            ) {
                NajmStarLogo(modifier = Modifier.size(size * 0.64f))
            }
        }
    }
}

@Composable
fun FirebaseStatusChip(
    isReady: Boolean,
    projectId: String?,
    isArabic: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = if (isReady) EmeraldVerified else NeonCyan
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isReady) {
                    if (isArabic) "سحابة متصلة • مباشر" else "Firebase Live"
                } else {
                    if (isArabic) "مزامنة السحابة" else "Cloud Sync"
                },
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SpotlightAppCard(
    app: StoreApp,
    isArabic: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .width(292.dp)
            .testTag("spotlight_card_${app.id}"),
        cornerRadius = 22.dp,
        glowAccent = NeonCyan,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .background(ObsidianCardSurface)
        ) {
            val cover = app.bannerUrl ?: app.screenshots.firstOrNull()
            if (!cover.isNullOrBlank()) {
                AsyncImage(
                    model = cover,
                    contentDescription = app.displayTitle(isArabic),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(RoyalPurpleDeep.copy(alpha = 0.55f), ObsidianBlack, NeonCyan.copy(alpha = 0.16f))
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianGlass.copy(alpha = 0.92f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconThumbnail(app.iconUrl, app.displayTitle(isArabic), size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.displayTitle(isArabic),
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.securityStatus == "verified_signature") {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.Verified, "Verified", tint = EmeraldVerified, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        text = "${app.developerName} • ${formatFileSize(app.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = app.shortDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MetallicSilver.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            )
            Surface(
                shape = CircleShape,
                color = RoyalPurple.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun RankedAppRowCard(
    rank: Int,
    app: StoreApp,
    isArabic: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ranked_card_${app.id}"),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = String.format("%02d", rank),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = SpaceGroteskFont),
                color = if (rank <= 3) NeonCyan else MetallicMuted
            )
            AppIconThumbnail(
                iconUrl = app.iconUrl,
                contentDescription = app.displayTitle(isArabic),
                size = 54.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.displayTitle(isArabic),
                        style = MaterialTheme.typography.titleMedium,
                        color = PlatinumWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.securityStatus == "verified_signature") {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.Verified, "Verified", tint = EmeraldVerified, modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = app.developerName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Filled.Star, null, tint = AmberGold, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (app.reviewCount > 0) String.format("%.1f", app.averageRating) else "5.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicSilver
                        )
                    }
                    Text("•", color = MetallicMuted)
                    Text(
                        text = "${formatCompactCount(app.downloadCount)} ↓",
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicMuted
                    )
                    Text("•", color = MetallicMuted)
                    Text(
                        text = formatFileSize(app.fileSizeBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicMuted
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = ObsidianElevated,
                border = BorderStroke(1.dp, HairlineBorderBright)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = PlatinumWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun PremiumAppCard(
    app: StoreApp,
    isArabic: Boolean,
    detailsLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .width(232.dp)
            .testTag("app_card_${app.id}"),
        cornerRadius = 20.dp,
        onClick = onClick,
        glowAccent = if (app.featuredApp) NeonCyan else HairlineBorderBright
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconThumbnail(
                    iconUrl = app.iconUrl,
                    contentDescription = app.displayTitle(isArabic),
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = app.displayTitle(isArabic),
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (app.securityStatus == "verified_signature") {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified signature",
                                tint = EmeraldVerified,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = app.developerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (app.reviewCount > 0) String.format("%.1f", app.averageRating) else "5.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicSilver
                        )
                        Text("•", color = MetallicMuted)
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatCompactCount(app.downloadCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = app.shortDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MetallicMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(38.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Text(
                        text = if (app.pricingType == "free") {
                            if (isArabic) "مجاني" else "Free"
                        } else (app.priceDisplay ?: "$"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MetallicSilver,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = detailsLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
            }
        }
    }
}

@Composable
fun StarRatingSelector(
    rating: Int,
    onRatingChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (star in 1..5) {
            Icon(
                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = "Star $star",
                tint = if (star <= rating) AmberGold else MetallicMuted,
                modifier = Modifier
                    .size(36.dp)
                    .clickable { onRatingChanged(star) }
            )
        }
    }
}

@Composable
fun InteractiveAnalyticsChart(
    labels: List<String>,
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())

            // Subtle horizontal reference grid lines
            for (i in 1..3) {
                val y = size.height * (i / 4f)
                drawLine(
                    color = HairlineBorder,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            values.forEachIndexed { idx, value ->
                val ratio = (value / maxVal).coerceIn(0.08f, 1f)
                val barHeight = size.height * ratio
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight

                // Track background pill
                drawRoundRect(
                    color = ObsidianElevated.copy(alpha = 0.65f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(14f, 14f)
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(NeonCyan, RoyalPurple)),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MetallicMuted,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}

fun formatFileSize(bytes: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    return when {
        bytes >= mb -> String.format("%.1f MB", bytes / mb)
        bytes >= kb -> String.format("%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}
