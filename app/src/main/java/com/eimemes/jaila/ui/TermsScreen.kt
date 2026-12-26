package com.eimemes.jaila.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val TERMS_URL = "https://jaila-ai.vercel.app/terms/"
private const val PRIVACY_URL = "https://jaila-ai.vercel.app/privacy/"

/** Rows that open the full Terms and Privacy Policy in the browser. */
@Composable
fun LegalRows() {
    val p = JColors
    val browser = LocalUriHandler.current
    listOf("Terms of Use" to TERMS_URL, "Privacy Policy" to PRIVACY_URL).forEach { (label, url) ->
        Row(
            Modifier.fillMaxWidth().clickable { runCatching { browser.openUri(url) } }.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, fontSize = 16.sp, color = p.Text)
            Icon(Icons.Rounded.ChevronRight, null, tint = p.Sub)
        }
    }
}

/** Shown before anything else until the person agrees. Back leaves the app. */
@Composable
fun TermsScreen(onAccept: () -> Unit) {
    val p = JColors
    var agreed by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(p.Bg).systemBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(40.dp))
                Row {
                    Text("Jaila", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = p.Text)
                    Text(".Ai", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = p.Accent)
                }
                Spacer(Modifier.height(8.dp))
                Text("Before you start", fontSize = 20.sp, color = p.Sub)
                Spacer(Modifier.height(24.dp))
                listOf(
                    "Your songs" to "They stay on your device. No accounts, ads or tracking.",
                    "Internet" to "Used to download the Advanced model, to send reports you choose to send, and to open links.",
                    "Music rights" to "Only use songs you are allowed to use, especially when sharing or performing.",
                    "Beta app" to "Provided as it is. Results may not be perfect.",
                ).forEach { (title, text) ->
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
                    Text(text, fontSize = 14.sp, lineHeight = 20.sp, color = p.Sub)
                    Spacer(Modifier.height(16.dp))
                }
                Spacer(Modifier.height(4.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.Card)) {
                    LegalRows()
                }
                Spacer(Modifier.height(16.dp))
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .toggleable(value = agreed, role = Role.Checkbox) { agreed = it }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = agreed, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = p.Accent, uncheckedColor = p.Sub, checkmarkColor = p.OnAccent),
                )
                Text(
                    "I have read and agree to the Terms of Use and Privacy Policy",
                    fontSize = 14.sp, lineHeight = 20.sp, color = p.Text,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Button(
                onClick = onAccept,
                enabled = agreed,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.Accent, contentColor = p.OnAccent,
                    disabledContainerColor = p.Card, disabledContentColor = p.Sub,
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp).height(52.dp),
            ) {
                Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
