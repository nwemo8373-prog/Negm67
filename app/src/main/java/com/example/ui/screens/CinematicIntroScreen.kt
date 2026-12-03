package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.theme.HairlineBorderBright
import com.example.ui.theme.MetallicMuted
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.RoyalPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CinematicIntroScreen(
    onFinished: () -> Unit
) {
    val strings = LocalNajmStrings.current
    val starScale = remember { Animatable(0.25f) }
    val starAlpha = remember { Animatable(0f) }
    val waveProgress = remember { Animatable(0f) }
    var showTitle by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    LaunchedEffect(Unit) {
        launch { starAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        starScale.animateTo(1.06f, tween(460, easing = FastOutSlowInEasing))
        starScale.animateTo(1f, tween(180))

        launch { waveProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing)) }
        delay(180)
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
        // Precision orbital arcs + expanding cyan-violet wave
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.43f)
            val wp = waveProgress.value

            // Ambient backdrop nebula
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalPurple.copy(alpha = 0.22f * starAlpha.value),
                        NeonCyan.copy(alpha = 0.08f * starAlpha.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.56f
                ),
                radius = size.minDimension * 0.56f,
                center = center
            )

            // Rotating precision dashed orbit rings
            val ringRadius = 112.dp.toPx()
            rotate(degrees = orbitAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, NeonCyan.copy(alpha = 0.55f), Color.Transparent, RoyalPurple.copy(alpha = 0.55f))
                    ),
                    startAngle = 0f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = androidx.compose.ui.geometry.Size(ringRadius * 2, ringRadius * 2),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            if (wp > 0f) {
                val maxR = size.minDimension * 0.68f
                drawCircle(
                    color = NeonCyan.copy(alpha = (1f - wp) * 0.55f),
                    radius = maxR * wp,
                    center = center,
                    style = Stroke(width = 3.dp.toPx() * (1f - wp) + 0.8f)
                )
            }
        }

        // Sleek Pill Skip Button
        Surface(
            shape = CircleShape,
            color = ObsidianElevated.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, HairlineBorderBright),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clickable(onClick = onFinished)
                .testTag("skip_intro_button")
        ) {
            Text(
                text = strings.skipIntro,
                style = MaterialTheme.typography.labelLarge,
                color = MetallicSilver,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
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
                    .size(164.dp)
                    .scale(starScale.value)
                    .alpha(starAlpha.value),
                shape = CircleShape,
                color = ObsidianBlack,
                border = BorderStroke(1.dp, HairlineBorderBright),
                shadowElevation = 28.dp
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

            Spacer(Modifier.height(32.dp))

            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { 24 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NAJM STORE",
                        style = TextStyle(
                            fontFamily = CinzelDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 33.sp,
                            letterSpacing = 5.sp,
                            brush = Brush.horizontalGradient(
                                listOf(PlatinumWhite, NeonCyan, RoyalPurple, PlatinumWhite)
                            )
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "متجر نجم",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PlatinumWhite
                        )
                        Surface(
                            shape = CircleShape,
                            color = RoyalPurple.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "2.0",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (strings.isArabic) "منصة التطبيقات الموثّقة" else "Verified Next-Gen App Marketplace",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MetallicMuted
                    )
                }
            }
        }
    }
}
