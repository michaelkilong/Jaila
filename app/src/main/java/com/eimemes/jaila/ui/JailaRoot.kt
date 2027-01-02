package com.eimemes.jaila.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.sp
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eimemes.jaila.service.JobState

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Stems("Stems", Icons.Rounded.Layers),
    About("About", Icons.Rounded.Info),
}

@Composable
fun JailaRoot(vm: JailaViewModel) {
    val ctx = LocalContext.current
    val p = JColors
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    val open by vm.openEntry.collectAsStateWithLifecycle()
    val job by vm.job.collectAsStateWithLifecycle()

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.startJob(uri)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(job) {
        val j = job
        if (j is JobState.Done) {
            tab = Tab.Home
            vm.open(j.entry)
            vm.consumeJob()
        }
    }

    val crash by vm.crashReport.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var crashToSend by rememberSaveable { mutableStateOf<String?>(null) }
    crashToSend?.let { ReportDialog(vm, "Bug", it) { crashToSend = null } }
    crash?.let { report ->
        AlertDialog(
            onDismissRequest = { vm.dismissCrash() },
            containerColor = p.Card,
            title = { Text("Last separation stopped", color = p.Text) },
            text = {
                Text(
                    "Safer settings are now on.\n\n$report",
                    fontSize = 12.sp, color = p.Sub,
                )
            },
            confirmButton = {
                TextButton(onClick = { crashToSend = report; vm.dismissCrash() }) { Text("Send report", color = p.Accent) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(report)) }) { Text("Copy", color = p.Sub) }
                    TextButton(onClick = { vm.dismissCrash() }) { Text("Close", color = p.Sub) }
                }
            },
        )
    }

    if (showLicenses) {
        BackHandler { showLicenses = false }
        LicensesScreen(onBack = { showLicenses = false })
        return
    }
    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(vm, onDone = { showSettings = false }, onLicenses = { showLicenses = true })
        return
    }
    if (showCreate) {
        BackHandler { showCreate = false }
        CreateScreen(onBack = { showCreate = false })
        return
    }
    if (open != null) BackHandler { vm.close() }

    Scaffold(
        containerColor = p.Bg,
        bottomBar = {
            NavigationBar(containerColor = p.Card, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { vm.close(); tab = t },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = p.Accent, selectedTextColor = p.Accent,
                            unselectedIconColor = p.Sub, unselectedTextColor = p.Sub,
                            indicatorColor = Color.Transparent,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            val e = open
            when {
                e != null -> ResultScreen(vm, e)
                tab == Tab.Home -> HomeScreen(vm, onPick = { picker.launch(arrayOf("audio/*")) }, onSettings = { showSettings = true }, onCreate = { showCreate = true })
                tab == Tab.Stems -> StemsScreen(vm)
                else -> AboutScreen(vm, onLicenses = { showLicenses = true })
            }
        }
    }
}
