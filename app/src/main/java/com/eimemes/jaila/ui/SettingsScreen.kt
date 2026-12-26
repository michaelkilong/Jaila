package com.eimemes.jaila.ui

import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.Restore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.OutputFormat

@Composable
fun SettingsScreen(vm: JailaViewModel, onDone: () -> Unit, onLicenses: () -> Unit) {
    val ctx = LocalContext.current
    val p = JColors
    val browser = LocalUriHandler.current
    val format by vm.format.collectAsStateWithLifecycle()
    val kbps by vm.mp3Kbps.collectAsStateWithLifecycle()
    val neural by vm.neuralEngine.collectAsStateWithLifecycle()
    val folder by vm.saveFolder.collectAsStateWithLifecycle()
    var cacheBytes by remember { mutableLongStateOf(vm.cacheBytes()) }
    var dialog by remember { mutableStateOf<String?>(null) }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.chooseFolder(uri)
    }

    Column(Modifier.fillMaxSize().background(p.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.Text)
            Text("Done", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = p.Accent, modifier = Modifier.clickable { onDone() })
        }
        HorizontalDivider(color = p.Line)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Section("OUTPUT") {
                SettingRow(Icons.Rounded.Description, "Format", value = format.label, onClick = { dialog = "format" })
                if (format == OutputFormat.MP3) {
                    Divider()
                    SettingRow(Icons.Rounded.GraphicEq, "MP3 quality", value = "$kbps kbps", onClick = { dialog = "kbps" })
                }
            }

            Section("PROCESSING") {
                SettingRow(Icons.Rounded.Memory, "Speed boost", toggle = neural, onToggle = vm::setNeuralEngine)
            }
            Caption("Faster on some phones. Turn off if it crashes.")

            Section("STORAGE") {
                SettingRow(
                    Icons.Rounded.Folder, "Save to",
                    value = remember(folder) { vm.folderName() }, onClick = { picker.launch(null) },
                )
                if (folder != null) {
                    Divider()
                    SettingRow(Icons.Rounded.Restore, "Use default folder", onClick = { vm.useDefaultFolder() })
                }
                Divider()
                SettingRow(
                    Icons.Rounded.CleaningServices, "Clear cache",
                    value = "%.0f MB".format(cacheBytes / 1_048_576.0),
                    onClick = { vm.clearCache(); cacheBytes = vm.cacheBytes() },
                )
            }

            Section("PRIVACY") {
                SettingRow(Icons.Rounded.Lock, "Data collection", value = "None")
            }
            Caption("Your audio stays on your phone.")

            Section("ABOUT") {
                SettingRow(Icons.Rounded.Info, "Version", value = version)
                Divider()
                SettingRow(Icons.Rounded.Gavel, "Terms of Use", onClick = { runCatching { browser.openUri(TERMS_URL) } }, chevron = true)
                Divider()
                SettingRow(Icons.Rounded.PrivacyTip, "Privacy Policy", onClick = { runCatching { browser.openUri(PRIVACY_URL) } }, chevron = true)
                Divider()
                SettingRow(Icons.Rounded.Description, "Open source licenses", onClick = onLicenses, chevron = true)
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    when (dialog) {
        "format" -> ChoiceDialog("Format", OutputFormat.available().map { it to it.label }, format, vm::setFormat) { dialog = null }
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
                        Text(label, fontSize = 16.sp, color = p.Text)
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
        title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = p.Sub, letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 6.dp),
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card)) { content() }
}

@Composable
private fun Caption(text: String) {
    Text(
        text, fontSize = 12.sp, color = JColors.Sub, lineHeight = 16.sp,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp),
    )
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(start = 52.dp), thickness = 0.5.dp, color = JColors.Line)

@Composable
private fun SettingRow(
    icon: ImageVector, title: String,
    value: String? = null, toggle: Boolean? = null, onToggle: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null, chevron: Boolean = onClick != null && value != null,
) {
    val p = JColors
    val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).then(click).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.Text, modifier = Modifier.size(22.dp))
        Text(title, fontSize = 16.sp, color = p.Text, modifier = Modifier.weight(1f).padding(start = 14.dp))
        if (value != null) {
            Text(value, fontSize = 15.sp, color = p.Sub, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
        }
        if (chevron) Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub, modifier = Modifier.size(20.dp))
        if (toggle != null && onToggle != null) {
            Switch(
                checked = toggle, onCheckedChange = onToggle,
                modifier = Modifier.scale(0.85f),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = p.Accent, checkedThumbColor = Color.White,
                    uncheckedTrackColor = p.SwitchOff, uncheckedThumbColor = Color.White,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
    }
}
