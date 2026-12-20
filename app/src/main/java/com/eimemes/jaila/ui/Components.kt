package com.eimemes.jaila.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.max

object JColors {
    val Bg = Color(0xFF000000)
    val Card = Color(0xFF1C1C1E)
    val Line = Color(0xFF38383A)
    val Accent = Color(0xFFD98560)
    val AccentDim = Color(0xFF3A2A24)
    val Sage = Color(0xFFA3B596)
    val SageDim = Color(0xFF2B3029)
    val Gold = Color(0xFFD9B26A)
    val GoldDim = Color(0xFF3A3326)
    val Sub = Color(0xFF8E8E93)
}

@Composable
fun JailaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = JColors.Accent, onPrimary = Color.Black,
            background = JColors.Bg, onBackground = Color.White,
            surface = JColors.Card, onSurface = Color.White,
        ),
        content = content,
    )
}

/** Returns a function that fires a haptic tick when the Haptics setting is on. */
@Composable
fun rememberHaptic(vm: JailaViewModel): () -> Unit {
    val h = LocalHapticFeedback.current
    val on by vm.haptics.collectAsStateWithLifecycle()
    return { if (on) h.performHapticFeedback(HapticFeedbackType.LongPress) }
}

@Composable
fun Tile(icon: ImageVector, bg: Color, tint: Color, size: Dp = 56.dp, iconSize: Dp = 26.dp, radius: Dp = 16.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
fun PlayButton(isPlaying: Boolean, size: Dp, color: Color, filled: Boolean, onClick: () -> Unit) {
    val base = Modifier.size(size).clip(CircleShape)
    val styled = if (filled) base.background(color) else base.border(1.dp, JColors.Line, CircleShape)
    Box(styled.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
            tint = if (filled) Color.Black else Color.White,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

@Composable
fun Waveform(peaks: List<Float>, progress: Float, active: Color, inactive: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val n = peaks.size
        if (n == 0) return@Canvas
        val slot = size.width / n
        val bw = slot * 0.55f
        for (i in 0 until n) {
            val h = max(4.dp.toPx(), peaks[i] * size.height)
            val c = if ((i + 0.5f) / n <= progress) active else inactive
            drawRoundRect(
                c, Offset(i * slot + (slot - bw) / 2, (size.height - h) / 2),
                Size(bw, h), CornerRadius(bw / 2),
            )
        }
    }
}

fun formatTime(sec: Float): String {
    val s = sec.toInt()
    return "%d:%02d".format(s / 60, s % 60)
}
