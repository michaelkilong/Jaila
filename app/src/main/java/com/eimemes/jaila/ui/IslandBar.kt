package com.eimemes.jaila.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Room the floating bar covers; scrolling screens add this at their end so nothing stays hidden. */
val LocalBarSpace = compositionLocalOf { 0.dp }

/** Floating tab "island". The highlight behaves like liquid: its front edge runs ahead, the back one follows. */
@Composable
fun IslandBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val p = JColors
    val edge = if (p.dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f)))
    } else {
        Brush.verticalGradient(listOf(p.Line, p.Line))
    }
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().height(64.dp)
                .shadow(14.dp, CircleShape).clip(CircleShape)
                .background(p.Card.copy(alpha = 0.92f)).border(1.dp, edge, CircleShape).padding(6.dp),
        ) {
            val slot = maxWidth / Tab.entries.size
            val move = updateTransition(selected.ordinal, label = "tab")
            val left by move.animateDp(
                transitionSpec = { spring(0.82f, if (targetState > initialState) 220f else 420f) },
                label = "left",
            ) { slot * it }
            val right by move.animateDp(
                transitionSpec = { spring(0.82f, if (targetState > initialState) 420f else 220f) },
                label = "right",
            ) { slot * (it + 1) }

            Box(
                Modifier.offset(x = left).width((right - left).coerceAtLeast(0.dp)).fillMaxHeight()
                    .clip(CircleShape).background(p.AccentDim),
            )
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { t ->
                    val on = t == selected
                    val tint by animateColorAsState(if (on) p.Accent else p.Sub, tween(260), label = "tint")
                    val grow by animateFloatAsState(if (on) 1.12f else 1f, spring(0.6f, 400f), label = "grow")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(selected = on, role = Role.Tab) { onSelect(t) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(t.icon, null, tint = tint, modifier = Modifier.size(22.dp).graphicsLayer { scaleX = grow; scaleY = grow })
                        Text(t.label, fontSize = 11.sp, color = tint, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}
