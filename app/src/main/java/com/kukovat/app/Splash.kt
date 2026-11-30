package com.kukovat.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val script = remember { FontFamily(Font(R.font.pacifico)) }
    var visible by remember { mutableStateOf(false) }
    val done = rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        visible = true
        delay(2800)
        done.value()
    }
    val t = rememberInfiniteTransition(label = "waves")
    val ph by t.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "ph"
    )
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                done.value()
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF06142B), Color(0xFF0B2A4A), Color(0xFF1B6CA8))))
            val w = size.width
            val h = size.height
            for (k in 0..2) {
                val path = Path()
                path.moveTo(0f, h)
                var x = 0f
                while (x <= w) {
                    val y = h * (0.80f + 0.04f * k) +
                        14f * sin(x / w * 2f * PI.toFloat() * (1.3f + 0.4f * k) + ph * (k + 1))
                    path.lineTo(x, y)
                    x += 10f
                }
                path.lineTo(w, h)
                path.close()
                drawPath(path, Color.White.copy(alpha = 0.07f + 0.04f * k))
            }
        }
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(900)) + scaleIn(tween(900), initialScale = 0.85f)
            ) {
                Text(
                    "Куковать",
                    fontFamily = script,
                    fontSize = 60.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(14.dp))
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(1200, delayMillis = 600))
            ) {
                Text(
                    "Created for seafarers by seafarer",
                    fontFamily = script,
                    fontSize = 17.sp,
                    color = Color(0xFFB7E3FF),
                    textAlign = TextAlign.Center
                )
            }
        }
        Text(
            "Kukovat. By OS Iudin, 2026",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 14.dp)
        )
    }
}
