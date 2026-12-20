package com.eimemes.jaila.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("Stems", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(20.dp))
        if (library.isEmpty()) {
            Text("Nothing here yet. Separate a song from Home and it will be kept here.", color = JColors.Sub, fontSize = 17.sp)
        }
        library.forEach { e ->
            val isPlaying = playing?.key == "${e.id}:${Stem.Instrumental.name}" && playing?.isPlaying == true
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(JColors.Card)
                    .clickable { haptic(); vm.open(e) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Rounded.MusicNote, JColors.AccentDim, JColors.Accent, size = 48.dp, iconSize = 22.dp, radius = 12.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(e.title, fontSize = 18.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatTime(e.durationSec)} · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(e.createdAt))}",
                        fontSize = 14.sp, color = JColors.Sub,
                    )
                }
                PlayButton(isPlaying, 40.dp, JColors.Accent, filled = false) { haptic(); vm.toggle(e, Stem.Instrumental) }
                Icon(
                    Icons.Rounded.Delete, "Delete", tint = JColors.Sub,
                    modifier = Modifier.clickable { toDelete = e }.padding(start = 14.dp, end = 4.dp),
                )
            }
        }
    }

    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete \"${e.title}\"?") },
            text = { Text("Both stems will be removed from this device. Copies saved to Music/Jaila stay.") },
            confirmButton = { TextButton({ vm.delete(e); toDelete = null }) { Text("Delete", color = JColors.Accent) } },
            dismissButton = { TextButton({ toDelete = null }) { Text("Cancel", color = Color.White) } },
            containerColor = JColors.Card,
        )
    }
}

@Composable
fun AboutScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(16.dp))
        Text("About", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card).padding(20.dp)) {
            Text("Jaila.Ai", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                "Splits any song into vocals and instrumental using a neural network that runs entirely on your phone. " +
                    "This app has no internet permission, so your audio cannot leave the device.",
                color = JColors.Sub, fontSize = 16.sp, lineHeight = 22.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card).padding(20.dp)) {
            Text("How it works", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(
                "Your song is decoded, cut into short windows, passed through an ONNX Runtime model and stitched " +
                    "back together. Stems are saved as WAV files to Music/Jaila.",
                color = JColors.Sub, fontSize = 16.sp, lineHeight = 22.sp,
            )
        }
    }
}
