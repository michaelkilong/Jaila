package com.eimemes.jaila.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eimemes.jaila.R
import kotlinx.coroutines.delay

/** Logo and "Jaila.Ai" slide up and fade in together, hold briefly, then hand over to the app. */
@Composable
fun SplashIntro(onDone: () -> Unit) {
    val p = JColors
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        delay(450)
        onDone()
    }
    Box(Modifier.fillMaxSize().background(p.Bg), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = t.value
                translationY = (1f - t.value) * 40.dp.toPx()
            },
        ) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(144.dp))
            Text("Jaila.Ai", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.Text)
        }
    }
}
