package com.eimemes.jaila.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val TERMS_URL = "https://jaila-ai.vercel.app/terms/"
internal const val PRIVACY_URL = "https://jaila-ai.vercel.app/privacy/"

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
    // one slow loop; every movement below uses a whole number of turns, so it repeats without a jump
    val drift = rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0f, targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
        label = "drift",
    )
    val glow = p.Accent
    val strength = if (p.dark) 1f else 0.7f
    val link = TextLinkStyles(style = SpanStyle(color = p.Accent, fontWeight = FontWeight.SemiBold))
    val sentence = buildAnnotatedString {
        append("I have read and agree to the ")
        withLink(LinkAnnotation.Url(TERMS_URL, link)) { append("Terms of Use") }
        append(" and ")
        withLink(LinkAnnotation.Url(PRIVACY_URL, link)) { append("Privacy Policy") }
    }
    Box(
        Modifier.fillMaxSize().background(p.Bg)
            // drawn before the system-bar padding, so the glow reaches the very bottom edge
            .drawBehind { drawGlow(glow, drift.value, strength) }
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            // scrolls only if the screen is very short, for example in landscape
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row {
                        Text("Jaila", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = p.Text)
                        Text(".Ai", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = p.Accent)
                    }
                    Spacer(Modifier.height(20.dp))
                    DancingWave()
                    Spacer(Modifier.height(28.dp))
                    Text("Sing.", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.Text)
                    Text("Nothing in the way.", fontSize = 26.sp, fontWeight = FontWeight.Light, color = p.Sub)
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = agreed, onCheckedChange = { agreed = it },
                    colors = CheckboxDefaults.colors(checkedColor = p.Accent, uncheckedColor = p.Sub, checkmarkColor = p.OnAccent),
                )
                Text(sentence, fontSize = 14.sp, lineHeight = 20.sp, color = p.Text, modifier = Modifier.padding(start = 4.dp))
            }
            Button(
                onClick = onAccept,
                enabled = agreed,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.Accent, contentColor = p.OnAccent,
                    disabledContainerColor = p.Card, disabledContentColor = p.Sub,
                ),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(52.dp),
            ) {
                Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The intro's little waveform, gently dancing while the person decides. */
@Composable
private fun DancingWave() {
    val color = JColors.Accent
    val heights = listOf(0.25f, 0.4f, 0.6f, 0.45f, 0.8f, 0.65f, 1f, 0.65f, 0.8f, 0.45f, 0.6f, 0.4f, 0.25f)
    val time = rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f, targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "time",
    )
    Canvas(Modifier.size(width = 150.dp, height = 40.dp)) {
        val slot = size.width / heights.size
        val w = slot * 0.45f
        heights.forEachIndexed { i, share ->
            // each bar moves a little after its neighbour, which reads as a travelling wave
            val swing = 0.65f + 0.35f * sin(time.value * 2f + i * 0.7f)
            val h = (size.height * share * swing).coerceAtLeast(w)
            drawRoundRect(color, Offset(i * slot + (slot - w) / 2f, (size.height - h) / 2f), Size(w, h), CornerRadius(w / 2f))
        }
    }
}

/** Three soft copper clouds that slide and breathe along the bottom of the screen. */
private fun DrawScope.drawGlow(color: Color, t: Float, strength: Float) {
    fun cloud(x: Float, y: Float, radius: Float, alpha: Float) {
        val center = Offset(size.width * x, size.height * y)
        val r = maxOf(size.width, size.height * 0.6f) * radius
        drawCircle(
            Brush.radialGradient(
                0f to color.copy(alpha = alpha * strength),
                0.5f to color.copy(alpha = alpha * strength * 0.4f),
                1f to color.copy(alpha = 0f),
                center = center, radius = r,
            ),
            radius = r, center = center,
        )
    }
    cloud(0.20f + 0.18f * sin(t), 1.02f + 0.04f * cos(t), 0.80f, 0.34f + 0.08f * sin(t * 2f))
    cloud(0.82f + 0.16f * cos(t), 0.98f + 0.05f * sin(t * 2f), 0.70f, 0.26f + 0.08f * cos(t))
    cloud(0.50f + 0.30f * sin(t + 2f), 1.10f + 0.03f * sin(t), 0.90f, 0.28f)
}
