package com.eimemes.jaila.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.ThemeMode
import kotlin.math.max

@Immutable
class Palette(
    val dark: Boolean,
    val Bg: Color, val Card: Color, val Line: Color,
    val Text: Color, val Sub: Color,
    val Accent: Color, val AccentDim: Color, val OnAccent: Color,
    val Sage: Color, val SageDim: Color,
    val Gold: Color, val GoldDim: Color,
    val Violet: Color, val VioletDim: Color,
    val WaveAccent: Color, val WaveSage: Color,
    val SwitchOff: Color,
)

val DarkPalette = Palette(
    dark = true,
    Bg = Color(0xFF000000), Card = Color(0xFF1C1C1E), Line = Color(0xFF38383A),
    Text = Color(0xFFFFFFFF), Sub = Color(0xFF8E8E93),
    Accent = Color(0xFFD98560), AccentDim = Color(0xFF3A2A24), OnAccent = Color(0xFF000000),
    Sage = Color(0xFFA3B596), SageDim = Color(0xFF2B3029),
    Gold = Color(0xFFD9B26A), GoldDim = Color(0xFF3A3326),
    Violet = Color(0xFF9D8CF0), VioletDim = Color(0xFF2A2840),
    WaveAccent = Color(0xFF5A3A2C), WaveSage = Color(0xFF454D40),
    SwitchOff = Color(0xFF39393D),
)

val LightPalette = Palette(
    dark = false,
    Bg = Color(0xFFF2F2F7), Card = Color(0xFFFFFFFF), Line = Color(0xFFE5E5EA),
    Text = Color(0xFF1C1C1E), Sub = Color(0xFF6C6C70),
    Accent = Color(0xFFC2623B), AccentDim = Color(0xFFF6E4DC), OnAccent = Color(0xFFFFFFFF),
    Sage = Color(0xFF6F8761), SageDim = Color(0xFFE3EADD),
    Gold = Color(0xFFA8802F), GoldDim = Color(0xFFF3EAD3),
    Violet = Color(0xFF6E5BD6), VioletDim = Color(0xFFE6E2F8),
    WaveAccent = Color(0xFFE8CFC2), WaveSage = Color(0xFFD3DBCB),
    SwitchOff = Color(0xFFD1D1D6),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** Current theme colours. Use inside composables: JColors.Accent, JColors.Card ... */
val JColors: Palette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

@Composable
fun JailaTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
    }
    val p = if (dark) DarkPalette else LightPalette
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }
    val scheme = if (dark) {
        darkColorScheme(primary = p.Accent, onPrimary = p.OnAccent, background = p.Bg, onBackground = p.Text, surface = p.Card, onSurface = p.Text)
    } else {
        lightColorScheme(primary = p.Accent, onPrimary = p.OnAccent, background = p.Bg, onBackground = p.Text, surface = p.Card, onSurface = p.Text)
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** Returns a function that fires a haptic tick when the Haptics setting is on. */
@Composable
fun rememberHaptic(vm: JailaViewModel): () -> Unit {
    val h = LocalHapticFeedback.current
    val on by vm.haptics.collectAsStateWithLifecycle()
    return { if (on) h.performHapticFeedback(HapticFeedbackType.LongPress) }
}

/** Bare icon, no background tile. (bg/size/radius kept so old call sites keep compiling.) */
@Composable
fun Tile(icon: ImageVector, bg: Color, tint: Color, size: Dp = 56.dp, iconSize: Dp = 26.dp, radius: Dp = 16.dp) {
    Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
}

@Composable
fun PlayButton(isPlaying: Boolean, size: Dp, color: Color, filled: Boolean, onClick: () -> Unit) {
    val base = Modifier.size(size).clip(CircleShape)
    val styled = if (filled) base.background(color) else base.border(1.dp, JColors.Line, CircleShape)
    Box(styled.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(
            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
            tint = if (filled) JColors.OnAccent else JColors.Text,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

@Composable
fun Waveform(
    peaks: List<Float>, progress: Float, active: Color, inactive: Color,
    modifier: Modifier = Modifier, onSeek: ((Float) -> Unit)? = null,
) {
    val seek by rememberUpdatedState(onSeek)
    var drag by remember { mutableStateOf<Float?>(null) }
    // tap to jump, or slide left/right and let go
    val touch = if (onSeek == null) Modifier else Modifier
        .pointerInput(Unit) {
            detectTapGestures { at -> seek?.invoke((at.x / size.width).coerceIn(0f, 1f)) }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = { drag?.let { seek?.invoke(it) }; drag = null },
                onDragCancel = { drag = null },
            ) { change, _ ->
                change.consume()
                drag = (change.position.x / size.width).coerceIn(0f, 1f)
            }
        }
    Canvas(modifier.then(touch)) {
        val n = peaks.size
        if (n == 0) return@Canvas
        val shown = drag ?: progress
        val slot = size.width / n
        val bw = slot * 0.55f
        for (i in 0 until n) {
            val h = max(4.dp.toPx(), peaks[i] * size.height)
            val c = if ((i + 0.5f) / n <= shown) active else inactive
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
