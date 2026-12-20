package com.eimemes.jaila

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eimemes.jaila.ui.JailaRoot
import com.eimemes.jaila.ui.JailaTheme
import com.eimemes.jaila.ui.JailaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: JailaViewModel = viewModel()
            val theme by vm.theme.collectAsStateWithLifecycle()
            JailaTheme(theme) {
                JailaRoot(vm)
            }
        }
    }
}
