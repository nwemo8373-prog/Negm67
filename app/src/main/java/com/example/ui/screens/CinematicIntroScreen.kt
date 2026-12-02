package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.LocalNajmStrings
import com.example.ui.theme.CinzelDisplayFont
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CinematicIntroScreen(
    onFinished: () -> Unit
) {
    val strings = LocalNajmStrings.current
    val starScale = remember { Animatable(0.15f) }
    val starAlpha = remember { Animatable(0f) }
    val waveProgress = remember { Animatable(0f) }
    var showTitle by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // 1. Star emerges from pure darkness
        launch {
            starAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        starScale.animateTo(1.08f, tween(520, easing = FastOutSlowInEasing))
        starScale.animateTo(1f, tween(200))

        // 2. Expanding light wave around 3D star crest
        launch {
            waveProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        }
        delay(220)
        // 3. Metallic NAJM STORE title reveal
        showTitle = true
        delay(1050)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Skip button always reachable
        TextButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("skip_intro_button")
        ) {
            Text(
                text = strings.skipIntro,
                style = MaterialTheme.typography.labelLarge,
                color = MetallicMuted
            )
        }

        // Expanding light wave + cosmic aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.45f)
            val wp = waveProgress.value
            if (wp > 0f) {
                val maxR = size.minDimension * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RoyalPurple.copy(alpha = (1f - wp) * 0.35f),
                            NeonCyan.copy(alpha = (1f - wp) * 0.25f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR * wp + 1f
                    ),
                    radius = maxR * wp,
                    center = center
                )
                drawCircle(
                    color = NeonCyan.copy(alpha = (1f - wp) * 0.65f),
                    radius = maxR * wp,
                    center = center,
                    style = Stroke(width = 4f * (1f - wp) + 1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier
                    .size(150.dp)
                    .scale(starScale.value)
                    .alpha(starAlpha.value),
                shape = CircleShape,
                color = ObsidianBlack,
                shadowElevation = 24.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_najm_foreground),
                    contentDescription = "NAJM STORE 3D Star Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(Modifier.height(28.dp))

            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(450))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NAJM STORE",
                        style = TextStyle(
                            fontFamily = CinzelDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            letterSpacing = 4.sp,
                            brush = Brush.horizontalGradient(
                                listOf(MetallicSilver, NeonCyan, RoyalPurple, MetallicSilver)
                            )
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "متجر نجم",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MetallicSilver
                    )
                }
            }
        }
    }
}
