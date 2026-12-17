package com.pichipie.pichinote.ui.screen.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onReady: () -> Unit) {

    // Animation states
    val logoScale  = remember { Animatable(0.4f) }
    val logoAlpha  = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val tagAlpha   = remember { Animatable(0f) }
    val authorAlpha= remember { Animatable(0f) }

    // Pulsing glow for the mic ring
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    // Waveform bar heights (5 bars)
    val waveHeights = (1..5).map { i ->
        infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue  = 1f,
            animationSpec = infiniteRepeatable(
                tween((600 + i * 120), easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "wave$i"
        )
    }

    LaunchedEffect(Unit) {
        // Logo spring in
        logoScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f))
        logoAlpha.animateTo(1f, animationSpec = tween(300))
        delay(200)
        // Title fades
        titleAlpha.animateTo(1f, animationSpec = tween(400))
        delay(150)
        tagAlpha.animateTo(1f, animationSpec = tween(400))
        delay(100)
        authorAlpha.animateTo(1f, animationSpec = tween(500))
        // Hold
        delay(900)
        onReady()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D0D1A), Color(0xFF1A1035), Color(0xFF0D0D1A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Mic icon with pulsing ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp)
            ) {
                // Outer glow ring
                Box(
                    modifier = Modifier
                        .size((120 * pulseScale).dp)
                        .scale(pulseScale)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF7C3AED).copy(alpha = 0.25f), Color.Transparent)
                            ),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                )
                // Inner circle
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)),
                                start = Offset(0f, 0f),
                                end   = Offset(88f, 88f)
                            ),
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎙", fontSize = 36.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Animated waveform bars under the icon
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(36.dp)
                    .alpha(logoAlpha.value)
            ) {
                waveHeights.forEach { animState ->
                    val h by animState
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .fillMaxHeight(h)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5))),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                            )
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // App name
            Text(
                "PichiNote",
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(Modifier.height(8.dp))

            // Tagline
            Text(
                "Your thoughts. Your device.",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(tagAlpha.value)
            )

            Spacer(Modifier.height(64.dp))

            // Author
            Text(
                "by Rabius Sani · PichiPie Lab",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.35f),
                letterSpacing = 0.5.sp,
                modifier = Modifier.alpha(authorAlpha.value)
            )
        }
    }
}
