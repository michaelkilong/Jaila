package com.eimemes.jaila.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** "Quality ⌄" button next to the brand name; tap for the list of models. */
@Composable
fun QualityMenu(vm: JailaViewModel, enabled: Boolean) {
    val p = JColors
    val blending by vm.blending.collectAsStateWithLifecycle()
    val large by vm.largeModel.collectAsStateWithLifecycle()
    val download by vm.download.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val current = if (large) Quality.Advanced else if (blending) Quality.Good else Quality.Standard

    Box {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, p.Line, RoundedCornerShape(10.dp))
                .clickable(enabled = enabled) { open = true }
                .heightIn(min = 36.dp).padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(download?.let { "Quality $it%" } ?: "Quality", fontSize = 14.sp, color = p.Sub)
            Spacer(Modifier.width(2.dp))
            Icon(Icons.Rounded.ExpandMore, "Change quality", tint = p.Sub, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = p.Card) {
            val ready = vm.advancedReady()
            Quality.entries.forEach { q ->
                val note = when (q) {
                    Quality.Standard -> "Fastest"
                    Quality.Good -> "Smoother, slower"
                    Quality.Advanced -> when {
                        download != null -> "Downloading"
                        ready -> "Cleanest · Downloaded"
                        else -> "Cleanest · ${LargeModel.SIZE_MB} MB"
                    }
                }
                DropdownMenuItem(
                    text = {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Text(q.label, fontSize = 16.sp, color = p.Text)
                            Text(note, fontSize = 12.sp, color = p.Sub)
                        }
                    },
                    onClick = { open = false; vm.setQuality(q) },
                    trailingIcon = if (q != current) null else {
                        { Icon(Icons.Rounded.Check, "Selected", tint = p.Accent) }
                    },
                )
            }
        }
    }
}
