package com.eimemes.jaila.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** kind is "Bug" or "Feedback". Typing is optional for bug reports. */
@Composable
fun ReportDialog(vm: JailaViewModel, kind: String, crash: String = "", onDismiss: () -> Unit) {
    val p = JColors
    var message by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.Card,
        title = { Text(if (kind == "Bug") "Report a bug" else "Send feedback", color = p.Text) },
        text = {
            Column {
                OutlinedTextField(
                    value = message, onValueChange = { message = it.take(2000) },
                    placeholder = { Text(if (kind == "Bug") "What happened? (optional)" else "Your idea or comment") },
                    minLines = 3, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Also sends app version, phone model, Android version, RAM and quality settings" +
                        (if (crash.isNotBlank()) " and the crash report" else "") + ". Never your songs.",
                    fontSize = 12.sp, color = p.Sub,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = kind == "Bug" || message.isNotBlank(),
                onClick = { vm.sendReport(kind, message, crash); onDismiss() },
            ) { Text("Send") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = p.Sub) } },
    )
}
