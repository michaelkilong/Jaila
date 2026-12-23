package com.eimemes.jaila.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.LibraryEntry
import com.eimemes.jaila.data.Stem
import java.text.DateFormat
import java.util.Date

@Composable
fun StemsScreen(vm: JailaViewModel) {
    val library by vm.library.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<LibraryEntry?>(null) }
    val haptic = rememberHaptic(vm)
    val p = JColors

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Stems", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.Text)
        Spacer(Modifier.height(20.dp))
        if (library.isEmpty()) {
            Text("Nothing here yet. Separate a song from Home and it will be kept here.", color = p.Sub, fontSize = 14.sp)
        }
        library.forEach { e ->
            val isPlaying = playing?.key == "${e.id}:${Stem.Instrumental.name}" && playing?.isPlaying == true
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(p.Card)
                    .clickable { haptic(); vm.open(e) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.MusicNote, p.AccentDim, p.Sub, iconSize = 22.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(e.title, fontSize = 16.sp, color = p.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatTime(e.durationSec)} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(e.createdAt))}",
                        fontSize = 12.sp, color = p.Sub,
                    )
                }
                PlayButton(isPlaying, 36.dp, p.Accent, filled = false) { haptic(); vm.toggle(e, Stem.Instrumental) }
                Icon(
                    Icons.Rounded.Delete, "Delete", tint = p.Sub,
                    modifier = Modifier.clickable { toDelete = e }.padding(start = 14.dp, end = 4.dp),
                )
            }
        }
    }

    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete \"${e.title}\"?", color = p.Text) },
            text = { Text("Both stems will be removed from this device. Copies saved to Music/Jaila stay.", color = p.Sub) },
            confirmButton = { TextButton({ vm.delete(e); toDelete = null }) { Text("Delete", color = p.Accent) } },
            dismissButton = { TextButton({ toDelete = null }) { Text("Cancel", color = p.Text) } },
            containerColor = p.Card,
        )
    }
}

@Composable
fun AboutScreen(vm: JailaViewModel, onLicenses: () -> Unit) {
    val p = JColors
    var report by rememberSaveable { mutableStateOf<String?>(null) }
    report?.let { ReportDialog(vm, it) { report = null } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("About", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = p.Text)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).padding(16.dp)) {
            Text("Jaila.Ai", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
            Spacer(Modifier.height(8.dp))
            Text(
                "Splits any song into vocals and instrumental using a neural network that runs entirely on your phone. " +
                    "Your audio is never uploaded. No accounts, no analytics, no tracking.",
                color = p.Sub, fontSize = 14.sp, lineHeight = 20.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).padding(16.dp)) {
            Text("How it works", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
            Spacer(Modifier.height(8.dp))
            Text(
                "Your song is decoded, cut into short windows, passed through an ONNX Runtime model and stitched " +
                    "back together. Stems are kept as WAV inside the app and converted to your chosen format when you save them to Music/Jaila.",
                color = p.Sub, fontSize = 14.sp, lineHeight = 20.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card)) {
            listOf("Bug" to "Report a bug", "Feedback" to "Send feedback").forEach { (kind, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable { report = kind }.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, fontSize = 16.sp, color = p.Text)
                    Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).clickable(onClick = onLicenses).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Open source licenses", fontSize = 16.sp, color = p.Text)
            Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
        }
        Spacer(Modifier.height(24.dp))
    }
}
