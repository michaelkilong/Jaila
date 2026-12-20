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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.eimemes.jaila.data.OutputFormat
import com.eimemes.jaila.data.ThemeMode

@Composable
fun SettingsScreen(vm: JailaViewModel, onDone: () -> Unit, onLicenses: () -> Unit) {
    val ctx = LocalContext.current
    val p = JColors
    val haptics by vm.haptics.collectAsStateWithLifecycle()
    val neural by vm.neuralEngine.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val format by vm.format.collectAsStateWithLifecycle()
    val kbps by vm.mp3Kbps.collectAsStateWithLifecycle()
    var cacheBytes by remember { mutableLongStateOf(vm.cacheBytes()) }
    var dialog by remember { mutableStateOf<String?>(null) }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "0.2.0"
    }

    Column(Modifier.fillMaxSize().background(p.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = p.Text)
            Text("Done", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = p.Accent, modifier = Modifier.clickable { onDone() })
        }
        HorizontalDivider(color = p.Line)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Section("OUTPUT") {
                SettingRow(Icons.Rounded.Description, p.AccentDim, p.Accent, "Format", value = format.label, onClick = { dialog = "format" })
                if (format == OutputFormat.MP3) {
                    Divider()
                    SettingRow(Icons.Rounded.GraphicEq, p.SageDim, p.Sage, "MP3 quality", value = "$kbps kbps", onClick = { dialog = "kbps" })
                }
            }
            Caption("Stems are separated at 44.1 kHz. They are converted to this format when you tap Download or Save both.")

            Section("PROCESSING") {
                SettingRow(Icons.Rounded.Memory, p.VioletDim, p.Violet, "Neural Engine", toggle = neural, onToggle = vm::setNeuralEngine)
            }
            Caption("Uses hardware acceleration (NNAPI) when your phone supports it and falls back to the CPU automatically. Turn it off if separation crashes.")

            Section("APPEARANCE") {
                SettingRow(Icons.Rounded.DarkMode, p.VioletDim, p.Violet, "Theme", value = theme.label, onClick = { dialog = "theme" })
                Divider()
                SettingRow(Icons.Rounded.MusicNote, p.AccentDim, p.Accent, "Haptics", toggle = haptics, onToggle = vm::setHaptics)
            }

            Section("STORAGE") {
                SettingRow(Icons.Rounded.Folder, p.Bg, p.Sub, "Saved to", value = "Music/Jaila")
                Divider()
                SettingRow(
                    Icons.Rounded.CleaningServices, p.Bg, p.Sub, "Clear cache",
                    value = "%.0f MB".format(cacheBytes / 1_048_576.0),
                    onClick = { vm.clearCache(); cacheBytes = vm.cacheBytes() },
                )
            }

            Section("PRIVACY") {
                Column(Modifier.padding(20.dp)) {
                    Text("Data collection", fontSize = 20.sp, color = p.Text)
                    Spacer(Modifier.height(6.dp))
                    Text("None. Everything stays on your device.", fontSize = 16.sp, color = p.Sub)
                }
            }
            Caption("Jaila has no analytics, no tracking, no accounts and no internet permission. Your audio never leaves your phone.")

            Section("ABOUT") {
                SettingRow(Icons.Rounded.Tune, p.Bg, p.Sub, "Version", value = version)
                Divider()
                SettingRow(Icons.Rounded.Description, p.Bg, p.Sub, "Open source licenses", onClick = onLicenses, chevron = true)
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    when (dialog) {
        "format" -> ChoiceDialog("Format", OutputFormat.available().map { it to it.label }, format, vm::setFormat) { dialog = null }
        "theme" -> ChoiceDialog("Theme", ThemeMode.entries.map { it to it.label }, theme, vm::setTheme) { dialog = null }
        "kbps" -> ChoiceDialog("MP3 quality", listOf(128, 192, 256, 320).map { it to "$it kbps" }, kbps, vm::setMp3Kbps) { dialog = null }
    }
}

@Composable
private fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, onDismiss: () -> Unit) {
    val p = JColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.Card,
        title = { Text(title, color = p.Text) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(value); onDismiss() }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value); onDismiss() },
                            colors = RadioButtonDefaults.colors(selectedColor = p.Accent, unselectedColor = p.Sub),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, fontSize = 18.sp, color = p.Text)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = p.Accent) } },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val p = JColors
    Text(
        title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.Sub, letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp),
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(p.Card)) { content() }
}

@Composable
private fun Caption(text: String) {
    Text(
        text, fontSize = 15.sp, color = JColors.Sub, lineHeight = 21.sp,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp),
    )
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = 76.dp), color = JColors.Line)

@Composable
private fun SettingRow(
    icon: ImageVector, bg: Color, tint: Color, title: String,
    value: String? = null, toggle: Boolean? = null, onToggle: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null, chevron: Boolean = onClick != null && value != null,
) {
    val p = JColors
    val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().then(click).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(icon, bg, tint, size = 44.dp, iconSize = 22.dp, radius = 12.dp)
        Text(title, fontSize = 20.sp, color = p.Text, modifier = Modifier.weight(1f).padding(start = 16.dp))
        if (value != null) Text(value, fontSize = 18.sp, color = p.Sub)
        if (chevron) Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
        if (toggle != null && onToggle != null) {
            Switch(
                checked = toggle, onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = p.Accent, checkedThumbColor = Color.White,
                    uncheckedTrackColor = p.SwitchOff, uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
    }
}
