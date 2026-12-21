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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eimemes.jaila.BuildConfig

private class Lib(val name: String, val license: String, val holder: String, val url: String, val text: String)

private const val MIT_TEXT =
    "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and " +
        "associated documentation files (the \"Software\"), to deal in the Software without restriction, including " +
        "without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell " +
        "copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the " +
        "following conditions:\n\n" +
        "The above copyright notice and this permission notice shall be included in all copies or substantial " +
        "portions of the Software.\n\n" +
        "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT " +
        "LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO " +
        "EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER " +
        "IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR " +
        "THE USE OR OTHER DEALINGS IN THE SOFTWARE."

private const val APACHE_TEXT =
    "Licensed under the Apache License, Version 2.0. You may not use these files except in compliance with " +
        "the License. You may obtain a copy of the License at https://www.apache.org/licenses/LICENSE-2.0\n\n" +
        "Unless required by applicable law or agreed to in writing, software distributed under the License is " +
        "distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied."

private const val LGPL_TEXT =
    "This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser " +
        "General Public License version 3. Full text: https://www.gnu.org/licenses/lgpl-3.0.html\n\n" +
        "LAME source code: https://lame.sourceforge.io/ and the Android wrapper https://gitlab.com/axet/android-lame"

private fun libraries(): List<Lib> = buildList {
    add(Lib("ONNX Runtime", "MIT", "Copyright (c) Microsoft Corporation", "https://github.com/microsoft/onnxruntime", MIT_TEXT))
    add(
        Lib(
            "UVR MDX-Net vocal model", "MIT",
            "Anjok07 and Kimberley Jensen, Ultimate Vocal Remover project",
            "https://github.com/TRvlvr/model_repo", MIT_TEXT,
        ),
    )
    add(Lib("AndroidX, Jetpack Compose and Material 3", "Apache License 2.0", "Google LLC", "https://developer.android.com/jetpack", APACHE_TEXT))
    add(Lib("Material Icons", "Apache License 2.0", "Google LLC", "https://fonts.google.com/icons", APACHE_TEXT))
    add(Lib("Kotlin and kotlinx.coroutines", "Apache License 2.0", "JetBrains s.r.o.", "https://kotlinlang.org", APACHE_TEXT))
    if (BuildConfig.MP3_ENABLED) {
        add(Lib("LAME MP3 encoder", "LGPL 3.0", "The LAME Project; Android wrapper by Alexey Kuznetsov (axet)", "https://lame.sourceforge.io/", LGPL_TEXT))
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val p = JColors
    val uri = LocalUriHandler.current
    val libs = remember { libraries() }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(p.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Licenses", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = p.Text)
            Text("Done", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = p.Accent, modifier = Modifier.clickable { onBack() })
        }
        HorizontalDivider(color = p.Line)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                "Jaila is built on these open source projects. Tap one to read its licence.",
                color = p.Sub, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            libs.forEach { lib ->
                val open = expanded == lib.name
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(p.Card)
                        .clickable { expanded = if (open) null else lib.name }.padding(16.dp),
                ) {
                    Text(lib.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.Text)
                    Spacer(Modifier.height(2.dp))
                    Text(lib.license, fontSize = 13.sp, color = p.Accent)
                    if (open) {
                        Spacer(Modifier.height(10.dp))
                        Text(lib.holder, fontSize = 12.sp, color = p.Sub)
                        Spacer(Modifier.height(8.dp))
                        Text(lib.text, fontSize = 12.sp, color = p.Sub, lineHeight = 16.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            lib.url, fontSize = 12.sp, color = p.Accent,
                            modifier = Modifier.clickable { runCatching { uri.openUri(lib.url) } },
                        )
                    }
                }
            }
        }
    }
}
