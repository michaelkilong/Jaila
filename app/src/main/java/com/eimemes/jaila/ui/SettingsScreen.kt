package com.eimemes.jaila.ui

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
fun SettingsScreen(vm: JailaViewModel, onDone: () -> Unit) {
    val p = JColors
    val format by vm.format.collectAsStateWithLifecycle()
    val folder by vm.saveFolder.collectAsStateWithLifecycle()
    var cacheBytes by remember { mutableLongStateOf(vm.cacheBytes()) }
    var dialog by remember { mutableStateOf(false) }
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
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card)) {
                SettingRow(Icons.Rounded.Description, "Format", value = format.label) { dialog = true }
                Divider()
                SettingRow(Icons.Rounded.Folder, "Save to", value = remember(folder) { vm.folderName() }) { picker.launch(null) }
                if (folder != null) {
                    Divider()
                    SettingRow(Icons.Rounded.Restore, "Use default folder") { vm.useDefaultFolder() }
                }
                Divider()
                SettingRow(
                    Icons.Rounded.CleaningServices, "Clear cache",
                    value = "%.0f MB".format(cacheBytes / 1_048_576.0),
                ) { vm.clearCache(); cacheBytes = vm.cacheBytes() }
            }
        }
    }

    if (dialog) {
        ChoiceDialog("Format", OutputFormat.available().map { it to it.label }, format, vm::setFormat) { dialog = false }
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
private fun Divider() = HorizontalDivider(Modifier.padding(start = 52.dp), thickness = 0.5.dp, color = JColors.Line)

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String? = null, onClick: () -> Unit) {
    val p = JColors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.Text, modifier = Modifier.size(22.dp))
        Text(title, fontSize = 16.sp, color = p.Text, modifier = Modifier.weight(1f).padding(start = 14.dp))
        if (value != null) {
            Text(value, fontSize = 15.sp, color = p.Sub, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
            Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub, modifier = Modifier.size(20.dp))
        }
    }
}
