package com.eimemes.jaila.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eimemes.jaila.data.LabClient

private val MOODS = listOf("Calm", "Happy", "Sad", "Romantic", "Energetic", "Worship")
private val STYLES = listOf("Acoustic", "Pop", "Lo-fi", "Gospel", "Rock", "Cinematic")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScreen(onBack: () -> Unit, lab: LabViewModel = viewModel()) {
    val p = JColors
    val token by lab.token.collectAsStateWithLifecycle()
    val busy by lab.busy.collectAsStateWithLifecycle()
    val error by lab.error.collectAsStateWithLifecycle()
    val track by lab.track.collectAsStateWithLifecycle()

    var vocals by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }
    var lyrics by rememberSaveable { mutableStateOf("") }
    var moods by rememberSaveable { mutableStateOf("") } // comma separated, so it survives rotation
    var style by rememberSaveable { mutableStateOf<String?>(null) }
    var seconds by rememberSaveable { mutableStateOf(30) }
    var editToken by rememberSaveable { mutableStateOf(false) }

    val picked = moods.split(',').filter { it.isNotEmpty() }
    val ready = (text.isNotBlank() || style != null || picked.isNotEmpty()) && (!vocals || lyrics.isNotBlank())

    DisposableEffect(Unit) { onDispose { lab.release() } }

    if (editToken) TokenDialog(token, onSave = { lab.setToken(it); editToken = false }, onClose = { editToken = false })

    Column(
        Modifier.fillMaxSize().background(p.Bg).systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = p.Text)
            }
            Text("Create", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.Text, modifier = Modifier.weight(1f).padding(start = 8.dp))
            TextButton(onClick = { editToken = true }) { Text(if (token.isEmpty()) "Connect" else "Token", color = p.Accent) }
        }
        Spacer(Modifier.height(16.dp))
        Text("Make something to sing.", fontSize = 14.sp, color = p.Sub)
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Backing track", !vocals) { vocals = false }
            Chip("With vocals", vocals) { vocals = true }
        }

        Label("Describe it")
        Field(text, { text = it.take(300) }, "Soft acoustic guitar, slow, warm", lines = 2)

        Label("Mood")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MOODS.forEach { m ->
                Chip(m, m in picked) { moods = (if (m in picked) picked - m else picked + m).joinToString(",") }
            }
        }

        Label("Style")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            STYLES.forEach { s -> Chip(s, style == s) { style = if (style == s) null else s } }
        }

        if (vocals) {
            Label("Lyrics")
            Field(lyrics, { lyrics = it.take(2000) }, "[verse]\n…\n[chorus]\n…", lines = 5)
        }

        Label("Length")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("30 sec", seconds == 30) { seconds = 30 }
            Chip("60 sec", seconds == 60) { seconds = 60 }
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (busy) lab.cancel()
                else if (token.isEmpty()) editToken = true
                else lab.create(LabClient.Request(vocals, text.trim(), picked, style, if (vocals) lyrics else "", seconds))
            },
            enabled = busy || ready,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (busy) p.Card else p.Accent, contentColor = if (busy) p.Text else p.OnAccent,
                disabledContainerColor = p.Card, disabledContentColor = p.Sub,
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text(if (busy) "Cancel" else "Create", fontSize = 16.sp, fontWeight = FontWeight.Bold) }

        Spacer(Modifier.height(16.dp))
        if (busy) GhostCard()
        error?.let { Text(it, color = p.Sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp)) }
        track?.let { TrackCard(lab, it) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 13.sp, color = JColors.Sub, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = JColors
    Text(
        label,
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) p.OnAccent else p.Text,
        modifier = Modifier.clip(CircleShape).background(if (selected) p.Accent else p.Card)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, hint: String, lines: Int) {
    val p = JColors
    OutlinedTextField(
        value = value, onValueChange = onChange, minLines = lines, maxLines = lines + 4,
        placeholder = { Text(hint, color = p.Sub, fontSize = 15.sp) },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.Card, unfocusedContainerColor = p.Card,
            focusedBorderColor = p.Accent, unfocusedBorderColor = Color.Transparent,
            focusedTextColor = p.Text, unfocusedTextColor = p.Text, cursorColor = p.Accent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** A placeholder shaped like the result, shimmering while the Space works. */
@Composable
private fun GhostCard() {
    val p = JColors
    val x by rememberInfiniteTransition(label = "ghost").animateFloat(
        initialValue = -400f, targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "shimmer",
    )
    val shine = Brush.linearGradient(listOf(p.Line.copy(alpha = 0.35f), p.Line, p.Line.copy(alpha = 0.35f)), Offset(x, 0f), Offset(x + 400f, 0f))
    val bars = remember { listOf(0.28f, 0.44f, 0.63f, 0.4f, 0.78f, 0.55f, 0.92f, 0.6f, 0.74f, 0.38f, 0.58f, 0.3f) }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.Card).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(shine))
            Column(Modifier.padding(start = 12.dp)) {
                Box(Modifier.width(160.dp).height(12.dp).clip(CircleShape).background(shine))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.width(96.dp).height(10.dp).clip(CircleShape).background(shine))
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(48) { i -> Box(Modifier.weight(1f).height(56.dp * bars[i % bars.size]).clip(CircleShape).background(shine)) }
        }
        Spacer(Modifier.height(12.dp))
        Text("Making your track. This can take a minute.", fontSize = 13.sp, color = p.Sub, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun TrackCard(lab: LabViewModel, t: LabTrack) {
    val p = JColors
    val playing by lab.playing.collectAsStateWithLifecycle()
    val progress by lab.progress.collectAsStateWithLifecycle()
    val note by lab.note.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.Card).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayButton(playing, 44.dp, p.Accent, filled = true) { lab.toggle() }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(t.title, fontSize = 16.sp, color = p.Text, maxLines = 1)
                Text(formatTime(t.seconds), fontSize = 13.sp, color = p.Sub)
            }
            TextButton(onClick = lab::save) { Text("Save", color = p.Accent) }
        }
        Spacer(Modifier.height(12.dp))
        Waveform(t.peaks, progress, p.Accent, p.WaveAccent, Modifier.fillMaxWidth().height(56.dp), onSeek = lab::seek)
        note?.let { Text(it, fontSize = 13.sp, color = p.Sub, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun TokenDialog(current: String, onSave: (String) -> Unit, onClose: () -> Unit) {
    val p = JColors
    var value by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = p.Card,
        title = { Text("Hugging Face token", color = p.Text) },
        text = {
            Column {
                Text("Paste a Read token. It stays on this device.", fontSize = 13.sp, color = p.Sub)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value, { value = it }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value) }) { Text("Save", color = p.Accent) } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel", color = p.Sub) } },
    )
}
