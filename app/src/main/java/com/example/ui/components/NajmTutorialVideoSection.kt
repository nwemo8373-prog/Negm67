package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple

private data class TutorialChapter(
    val titleAr: String,
    val titleEn: String,
    val positionMs: Long
)

private val NAJM_TUTORIAL_CHAPTERS = listOf(
    TutorialChapter("1. الدخول بجوجل", "1. Google Auth", 0L),
    TutorialChapter("2. تثبيت SHA-256", "2. APK Verify", 4000L),
    TutorialChapter("3. الحساب التجاري", "3. Commercial", 8000L),
    TutorialChapter("4. لوحة المالك والويب", "4. Owner & Web", 12000L)
)

@OptIn(UnstableApi::class)
@Composable
fun NajmTutorialVideoCard(
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var activeChapter by remember { mutableIntStateOf(0) }
    var showFullscreen by remember { mutableStateOf(false) }

    val videoUri = remember(context.packageName) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.najm_tutorial}")
    }

    val exoPlayer = remember(videoUri) {
        runCatching {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(videoUri))
                repeatMode = Player.REPEAT_MODE_ALL
                prepare()
            }
        }.getOrNull()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_tutorial_video_card"),
        glowAccent = NeonCyan
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = if (isArabic) "فيديو شرح استخدام متجر نجم" else "NAJM STORE Video Walkthrough",
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) {
                                "شرح عملي: جوجل، التثبيت الآمن، الحساب التجاري، والربط بالويب"
                            } else {
                                "Interactive guide: Google Auth, SHA-256 Install, Commercial & Web Sync"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicMuted
                        )
                    }
                }

                IconButton(
                    onClick = { showFullscreen = true },
                    modifier = Modifier.testTag("tutorial_fullscreen_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = if (isArabic) "ملء الشاشة" else "Fullscreen",
                        tint = NeonCyan
                    )
                }
            }

            // Embedded HD 16:9 Player Container
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, HairlineBorderBright)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (exoPlayer != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = true
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { pv ->
                                if (pv.player !== exoPlayer) pv.player = exoPlayer
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ObsidianBlack.copy(alpha = 0.25f), ObsidianBlack.copy(alpha = 0.85f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleFilled,
                                contentDescription = "Tutorial Preview",
                                tint = NeonCyan,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                    }
                }
            }

            // Quick Playback & Chapter Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalPurple.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable {
                            exoPlayer?.let { p ->
                                if (p.isPlaying) p.pause() else p.play()
                            }
                        }
                        .testTag("tutorial_play_pause_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = PlatinumWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isPlaying) {
                                if (isArabic) "إيقاف مؤقت" else "Pause"
                            } else {
                                if (isArabic) "تشغيل الشرح" else "Play Guide"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = PlatinumWhite
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.clickable {
                        activeChapter = 0
                        exoPlayer?.apply {
                            seekTo(0L)
                            play()
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Replay, null, tint = MetallicSilver, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isArabic) "من البداية" else "Restart",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicSilver
                        )
                    }
                }
            }

            // Chapter Quick-Seek Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                itemsIndexed(NAJM_TUTORIAL_CHAPTERS) { idx, ch ->
                    val selected = activeChapter == idx
                    Surface(
                        shape = CircleShape,
                        color = if (selected) RoyalPurple.copy(alpha = 0.35f) else ObsidianElevated,
                        border = BorderStroke(1.dp, if (selected) NeonCyan else HairlineBorder),
                        modifier = Modifier.clickable {
                            activeChapter = idx
                            exoPlayer?.apply {
                                seekTo(ch.positionMs)
                                play()
                            }
                        }
                    ) {
                        Text(
                            text = if (isArabic) ch.titleAr else ch.titleEn,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) NeonCyan else MetallicSilver,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFullscreen && exoPlayer != null) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { showFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Video", tint = Color.White)
                }
            }
        }
    }
}
