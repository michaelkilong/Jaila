package com.eimemes.jaila.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.Stem
import com.eimemes.jaila.service.JobState

private val tints = listOf(
    Triple(JColors.AccentDim, JColors.Accent, 0),
    Triple(JColors.SageDim, JColors.Sage, 1),
    Triple(JColors.GoldDim, JColors.Gold, 2),
)

@Composable
fun HomeScreen(vm: JailaViewModel, onPick: () -> Unit, onSettings: () -> Unit) {
    val job by vm.job.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val haptic = rememberHaptic(vm)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                buildAnnotatedString {
                    append("Jaila")
                    withStyle(SpanStyle(color = JColors.Accent)) { append(".Ai") }
                },
                fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White,
            )
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(JColors.Card).clickable { haptic(); onSettings() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Tune, "Settings", tint = Color.White) }
        }
        Spacer(Modifier.height(28.dp))
        Text("Sing.", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Nothing in the way.", fontSize = 44.sp, fontWeight = FontWeight.Light, color = JColors.Sub, lineHeight = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("Remove vocals from any song. On your device.", fontSize = 17.sp, color = JColors.Sub)
        Spacer(Modifier.height(28.dp))

        when (val j = job) {
            is JobState.Running -> RunningCard(j, onCancel = vm::cancel)
            is JobState.Failed -> ErrorCard(j.message, onDismiss = vm::consumeJob)
            else -> PickCard { haptic(); onPick() }
        }

        Spacer(Modifier.height(32.dp))
        Text("RECENT", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = JColors.Sub, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card)) {
            if (library.isEmpty()) {
                Text("Your separated songs will appear here.", color = JColors.Sub, modifier = Modifier.padding(20.dp))
            }
            library.take(3).forEachIndexed { idx, e ->
                val (bg, fg, _) = tints[idx % tints.size]
                val isThis = playing?.key == "${e.id}:${Stem.Instrumental.name}" && playing?.isPlaying == true
                Row(
                    Modifier.fillMaxWidth().clickable { haptic(); vm.open(e) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tile(Icons.Rounded.MusicNote, bg, fg, size = 48.dp, iconSize = 22.dp, radius = 12.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        Text(e.title, fontSize = 18.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Instrumental", fontSize = 15.sp, color = JColors.Sub)
                    }
                    PlayButton(isThis, 44.dp, fg, filled = false) { haptic(); vm.toggle(e, Stem.Instrumental) }
                }
                if (idx < minOf(library.size, 3) - 1) HorizontalDivider(Modifier.padding(start = 80.dp), color = JColors.Line)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PickCard(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(Icons.Rounded.MusicNote, JColors.AccentDim, JColors.Accent, size = 60.dp, iconSize = 28.dp)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text("Pick a song", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text("From your library", fontSize = 17.sp, color = JColors.Sub)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = JColors.Sub)
    }
}

@Composable
private fun RunningCard(j: JobState.Running, onCancel: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card).padding(20.dp)) {
        Text(j.title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text("${j.stage} · ${(j.progress * 100).toInt()}%", color = JColors.Sub, fontSize = 15.sp)
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { j.progress }, color = JColors.Accent, trackColor = JColors.AccentDim,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        )
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onCancel) { Text("Cancel", color = JColors.Accent) }
    }
}

@Composable
private fun ErrorCard(msg: String, onDismiss: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card).padding(20.dp)) {
        Text("Couldn't separate this song", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(msg, color = JColors.Sub, fontSize = 15.sp)
        TextButton(onClick = onDismiss) { Text("Dismiss", color = JColors.Accent) }
    }
}
