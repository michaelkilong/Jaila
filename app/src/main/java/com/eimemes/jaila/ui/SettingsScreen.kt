package com.eimemes.jaila.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(vm: JailaViewModel, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val haptics by vm.haptics.collectAsStateWithLifecycle()
    val neural by vm.neuralEngine.collectAsStateWithLifecycle()
    var cacheBytes by remember { mutableLongStateOf(vm.cacheBytes()) }
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "0.1.0" }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Done", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = JColors.Accent, modifier = Modifier.clickable { onDone() })
        }
        HorizontalDivider(color = JColors.Line)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Section("OUTPUT") {
                Row2(Icons.Rounded.Description, JColors.AccentDim, JColors.Accent, "Format", value = "WAV")
                Divider()
                Row2(Icons.Rounded.Tune, JColors.SageDim, JColors.Sage, "Sample rate", value = "44.1 kHz")
            }
            Section("PROCESSING") {
                Row2(Icons.Rounded.Memory, Color(0xFF2A2840), Color(0xFF9D8CF0), "Neural Engine", toggle = neural, onToggle = vm::setNeuralEngine)
            }
            Caption("Uses hardware acceleration (NNAPI) when your phone supports it and falls back to the CPU automatically.")
            Section("APPEARANCE") {
                Row2(Icons.Rounded.MusicNote, JColors.AccentDim, JColors.Accent, "Haptics", toggle = haptics, onToggle = vm::setHaptics)
            }
            Section("STORAGE") {
                Row2(Icons.Rounded.Folder, JColors.Card, JColors.Sub, "Save to", value = "Music/Jaila")
                Divider()
                Row2(
                    Icons.Rounded.CleaningServices, JColors.Card, JColors.Sub, "Clear cache",
                    value = "%.0f MB".format(cacheBytes / 1_048_576.0),
                    onClick = { vm.clearCache(); cacheBytes = vm.cacheBytes() },
                )
            }
            Section("PRIVACY") {
                Column(Modifier.padding(20.dp)) {
                    Text("Data collection", fontSize = 20.sp, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text("None. Everything stays on your device.", fontSize = 16.sp, color = JColors.Sub)
                }
            }
            Caption("Jaila has no analytics, no tracking, no accounts and no internet permission. Your audio never leaves your phone.")
            Section("ABOUT") {
                Row2(Icons.Rounded.Description, JColors.Card, JColors.Sub, "Version", value = version)
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = JColors.Sub, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(JColors.Card)) { content() }
}

@Composable
private fun Caption(text: String) {
    Text(text, fontSize = 15.sp, color = JColors.Sub, lineHeight = 21.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp))
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = 76.dp), color = JColors.Line)

@Composable
private fun Row2(
    icon: ImageVector, bg: Color, tint: Color, title: String,
    value: String? = null, toggle: Boolean? = null, onToggle: ((Boolean) -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    val m = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(Modifier.fillMaxWidth().then(m).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(icon, bg, tint, size = 44.dp, iconSize = 22.dp, radius = 12.dp)
        Text(title, fontSize = 20.sp, color = Color.White, modifier = Modifier.weight(1f).padding(start = 16.dp))
        if (value != null) Text(value, fontSize = 18.sp, color = JColors.Sub)
        if (toggle != null && onToggle != null) {
            Switch(
                checked = toggle, onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = JColors.Accent, checkedThumbColor = Color.White, uncheckedTrackColor = Color(0xFF39393D), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color.Transparent),
            )
        }
    }
}
