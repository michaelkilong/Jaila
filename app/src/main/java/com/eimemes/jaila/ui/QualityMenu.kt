package com.eimemes.jaila.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.data.LargeModel
import com.eimemes.jaila.data.Quality

/** Small "Quality: Fast" pill with a drop-down list. */
@Composable
fun QualityMenu(vm: JailaViewModel) {
    val p = JColors
    val blending by vm.blending.collectAsStateWithLifecycle()
    val large by vm.largeModel.collectAsStateWithLifecycle()
    val download by vm.download.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val current = if (large) Quality.Best else if (blending) Quality.Better else Quality.Fast

    Box {
        Row(
            Modifier.clip(CircleShape).background(p.Card).clickable { open = true }
                .height(40.dp).padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                download?.let { "Downloading $it%" } ?: "Quality: ${current.label}",
                fontSize = 14.sp, color = p.Text,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, null, tint = p.Sub)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = p.Card) {
            val ready = vm.bestReady()
            Quality.entries.forEach { q ->
                val note = when {
                    q != Quality.Best -> null
                    ready -> "Downloaded"
                    download != null -> "Downloading"
                    else -> "${LargeModel.SIZE_MB} MB"
                }
                val trailing: (@Composable () -> Unit)? = if (note == null) null else {
                    { Text(note, fontSize = 12.sp, color = p.Sub, modifier = Modifier.padding(end = 8.dp)) }
                }
                DropdownMenuItem(
                    text = { Text(q.label, color = p.Text) },
                    onClick = { open = false; vm.setQuality(q) },
                    leadingIcon = { if (q == current) Icon(Icons.Rounded.Check, "Selected", tint = p.Accent) },
                    trailingIcon = trailing,
                )
            }
        }
    }
}
