package com.eimemes.jaila.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eimemes.jaila.service.JobState
import kotlinx.coroutines.delay

private fun wordsFor(stage: String) = when {
    stage.startsWith("Decoding") -> listOf("Decoding", "Reading your song")
    stage.startsWith("Loading") -> listOf("Loading model", "Warming up")
    stage.startsWith("Separating") -> listOf("Processing", "Listening", "Finding the voice", "Separating", "Polishing")
    else -> listOf("Starting")
}

/** Progress card: the status word changes every few seconds with a light sweeping across it. */
@Composable
fun RunningCard(j: JobState.Running, onCancel: () -> Unit) {
    val p = JColors
    val words = wordsFor(j.stage)
    val phase = words.first()
    var tick by remember(phase) { mutableIntStateOf(0) }
    LaunchedEffect(phase) {
        while (true) {
            delay(2400)
            tick++
        }
    }
    val anim = rememberInfiniteTransition(label = "status")
    val sweep by anim.animateFloat(
        -200f, 600f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "sweep",
    )
    val dots by anim.animateFloat(
        0f, 4f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "dots",
    )
    val progress by animateFloatAsState(j.progress, tween(600), label = "progress")
    val shimmer = Brush.linearGradient(
        listOf(p.Sub, p.Text, p.Sub), start = Offset(sweep, 0f), end = Offset(sweep + 200f, 0f),
    )

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).padding(16.dp)) {
        Text(j.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = words[tick % words.size],
                transitionSpec = {
                    (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                },
                modifier = Modifier.weight(1f),
                label = "word",
            ) { word ->
                Text(
                    word + ".".repeat(dots.toInt().coerceIn(0, 3)),
                    style = TextStyle(brush = shimmer, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                )
            }
            Text(
                (j.accelerator?.let { "$it · " } ?: "") + "${(j.progress * 100).toInt()}%",
                fontSize = 13.sp, color = p.Sub,
            )
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress }, color = p.Accent, trackColor = p.AccentDim,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onCancel) { Text("Cancel", color = p.Accent) }
    }
}
