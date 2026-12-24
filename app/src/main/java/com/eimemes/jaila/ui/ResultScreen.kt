package com.eimemes.jaila.ui

import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.IconButton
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.LibraryEntry
import com.eimemes.jaila.data.Stem

@Composable
fun ResultScreen(vm: JailaViewModel, e: LibraryEntry) {
    val playing by vm.playing.collectAsStateWithLifecycle()
    val format by vm.format.collectAsStateWithLifecycle()
    val haptic = rememberHaptic(vm)
    val p = JColors
    val meta = "WAV · ${formatTime(e.durationSec)} · 44.1 kHz"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(20.dp))
        Row(Modifier.clickable { vm.close() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ArrowBackIosNew, null, tint = p.Accent, modifier = Modifier.width(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Home", fontSize = 16.sp, color = p.Accent)
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Rounded.MusicNote, p.Card, p.Sub, iconSize = 32.dp)
            Column(Modifier.padding(start = 20.dp)) {
                Text(e.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.Text, maxLines = 2, lineHeight = 30.sp)
                Spacer(Modifier.height(4.dp))
                Text("2 stems · separated on device", fontSize = 14.sp, color = p.Sub)
            }
        }
        Spacer(Modifier.height(28.dp))

        StemCard(
            label = "VOCALS", title = "Voice only", icon = Icons.Rounded.Mic,
            accent = p.Accent, dim = p.AccentDim, waveDim = p.WaveAccent,
            peaks = e.vocalPeaks, meta = meta, download = "Download · ${format.label}",
            state = playing?.takeIf { it.key == "${e.id}:${Stem.Vocals.name}" },
            onPlay = { haptic(); vm.toggle(e, Stem.Vocals) },
            durationSec = e.durationSec,
            onSeek = { vm.seek(e, Stem.Vocals, it) },
            onSkip = { haptic(); vm.skip(e, Stem.Vocals, it) },
            onDownload = { haptic(); vm.save(e, Stem.Vocals) },
        )
        Spacer(Modifier.height(16.dp))
        StemCard(
            label = "INSTRUMENTAL", title = "Music only", icon = Icons.Rounded.MusicNote,
            accent = p.Sage, dim = p.SageDim, waveDim = p.WaveSage,
            peaks = e.instPeaks, meta = meta, download = "Download · ${format.label}",
            state = playing?.takeIf { it.key == "${e.id}:${Stem.Instrumental.name}" },
            onPlay = { haptic(); vm.toggle(e, Stem.Instrumental) },
            durationSec = e.durationSec,
            onSeek = { vm.seek(e, Stem.Instrumental, it) },
            onSkip = { haptic(); vm.skip(e, Stem.Instrumental, it) },
            onDownload = { haptic(); vm.save(e, Stem.Instrumental) },
        )
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(p.Accent)
                .clickable { haptic(); vm.saveBoth(e) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Download, null, tint = p.OnAccent)
            Spacer(Modifier.width(10.dp))
            Text("Save both · ${format.label}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.OnAccent)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StemCard(
    label: String, title: String, icon: ImageVector, accent: Color, dim: Color, waveDim: Color,
    peaks: List<Float>, meta: String, download: String, state: Playing?, onPlay: () -> Unit, onDownload: () -> Unit,
    durationSec: Float, onSeek: (Float) -> Unit, onSkip: (Int) -> Unit,
) {
    val p = JColors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tile(icon, dim, accent, iconSize = 24.dp)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.Sub, letterSpacing = 1.5.sp)
                Text(title, fontSize = 17.sp, color = p.Text)
            }
            PlayButton(state?.isPlaying == true, 48.dp, accent, filled = true, onClick = onPlay)
        }
        Spacer(Modifier.height(20.dp))
        Waveform(peaks, state?.progress ?: 0f, accent, waveDim, Modifier.fillMaxWidth().height(48.dp), onSeek)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(formatTime((state?.progress ?: 0f) * durationSec), fontSize = 12.sp, color = p.Sub)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onSkip(-10) }) { Icon(Icons.Rounded.Replay10, "Back 10 seconds", tint = p.Text) }
            Spacer(Modifier.width(16.dp))
            IconButton(onClick = { onSkip(10) }) { Icon(Icons.Rounded.Forward10, "Forward 10 seconds", tint = p.Text) }
            Spacer(Modifier.weight(1f))
            Text(formatTime(durationSec), fontSize = 12.sp, color = p.Sub)
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = p.Line)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(meta, fontSize = 14.sp, color = p.Sub)
            Row(Modifier.clickable(onClick = onDownload), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Download, null, tint = p.Accent, modifier = Modifier.width(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(download, fontSize = 16.sp, color = p.Accent)
            }
        }
    }
}
