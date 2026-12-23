package com.eimemes.jaila.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val WORD = "Jaila.Ai"
private const val ACCENT_FROM = 5 // ".Ai" uses the brand colour, like the Home title

/** "Jaila.Ai" rises in letter by letter, a small waveform pulses under it, then the app opens. */
@Composable
fun SplashIntro(onDone: () -> Unit) {
    val p = JColors
    val letters = remember { List(WORD.length) { Animatable(0f) } }
    val wave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        letters.forEachIndexed { i, a ->
            launch {
                delay(i * 70L)
                a.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
        }
        delay(350)
        wave.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        delay(150)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(p.Bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.clearAndSetSemantics { contentDescription = WORD }) {
                WORD.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (i >= ACCENT_FROM) p.Accent else p.Text,
                        modifier = Modifier.graphicsLayer {
                            val v = letters[i].value
                            alpha = v
                            translationY = (1f - v) * 32.dp.toPx()
                        },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Canvas(Modifier.size(width = 120.dp, height = 28.dp)) {
                val n = 13
                val slot = size.width / n
                val w = slot * 0.45f
                val t = wave.value
                for (i in 0 until n) {
                    val envelope = 1f - abs(i - (n - 1) / 2f) / (n / 2f + 1f)
                    val pulse = abs(sin((t * 3f + i * 0.22f) * PI.toFloat()))
                    val h = w + (size.height - w) * envelope * pulse * sin(t * PI.toFloat()).coerceAtLeast(0.15f)
                    drawRoundRect(
                        color = p.Accent.copy(alpha = (t * 4f).coerceAtMost(1f)),
                        topLeft = Offset(i * slot + (slot - w) / 2f, (size.height - h) / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(w / 2f),
                    )
                }
            }
        }
    }
}
