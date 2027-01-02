package com.eimemes.jaila.ui

import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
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

@Composable
fun HomeScreen(vm: JailaViewModel, onPick: () -> Unit, onSettings: () -> Unit, onCreate: () -> Unit) {
    val job by vm.job.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val p = JColors
    val tints = listOf(p.AccentDim to p.Accent, p.SageDim to p.Sage, p.GoldDim to p.Gold)
    val title = buildAnnotatedString {
        append("Jaila")
        withStyle(SpanStyle(color = p.Accent)) { append(".Ai") }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.Text)
                Spacer(Modifier.width(12.dp))
                QualityMenu(vm, enabled = job !is JobState.Running)
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable { onSettings() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Settings, "Settings", tint = p.Text) }
        }
        Spacer(Modifier.height(20.dp))
        Text("Sing.", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = p.Text)
        Text("Nothing in the way.", fontSize = 32.sp, fontWeight = FontWeight.Light, color = p.Sub, lineHeight = 36.sp)
        Spacer(Modifier.height(12.dp))
        Text("Remove vocals from any song. On your device.", fontSize = 14.sp, color = p.Sub)
        Spacer(Modifier.height(20.dp))

        when (val j = job) {
            is JobState.Running -> RunningCard(j, onCancel = vm::cancel)
            is JobState.Failed -> ErrorCard(j.message, onDismiss = vm::consumeJob)
            else -> PickCard { onPick() }
        }
        Spacer(Modifier.height(10.dp))
        CreateCard(onCreate)

        Spacer(Modifier.height(32.dp))
        Text("RECENT", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.Sub, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card)) {
            if (library.isEmpty()) {
                Text("Your separated songs will appear here.", color = p.Sub, modifier = Modifier.padding(16.dp))
            }
            library.take(3).forEachIndexed { idx, e ->
                val (bg, fg) = tints[idx % tints.size]
                val isThis = playing?.key == "${e.id}:${Stem.Instrumental.name}" && playing?.isPlaying == true
                Row(
                    Modifier.fillMaxWidth().clickable { vm.open(e) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tile(Icons.Rounded.MusicNote, bg, p.Sub, iconSize = 22.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        Text(e.title, fontSize = 16.sp, color = p.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Instrumental", fontSize = 13.sp, color = p.Sub)
                    }
                    PlayButton(isThis, 36.dp, fg, filled = false) { vm.toggle(e, Stem.Instrumental) }
                }
                if (idx < minOf(library.size, 3) - 1) HorizontalDivider(Modifier.padding(start = 54.dp), thickness = 0.5.dp, color = p.Line)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PickCard(onClick: () -> Unit) {
    val p = JColors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(Icons.Rounded.MusicNote, p.AccentDim, p.Accent, iconSize = 24.dp)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text("Pick a song", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
            Text("From your library", fontSize = 14.sp, color = p.Sub)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
    }
}

@Composable
private fun CreateCard(onClick: () -> Unit) {
    val p = JColors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(Icons.Rounded.AutoAwesome, p.AccentDim, p.Accent, iconSize = 24.dp)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text("Create a track", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
            Text("Lab prototype, needs internet", fontSize = 14.sp, color = p.Sub)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
    }
}

@Composable
private fun ErrorCard(msg: String, onDismiss: () -> Unit) {
    val p = JColors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).padding(16.dp)) {
        Text("Couldn't separate this song", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
        Spacer(Modifier.height(6.dp))
        Text(msg, color = p.Sub, fontSize = 13.sp)
        TextButton(onClick = onDismiss) { Text("Dismiss", color = p.Accent) }
    }
}
