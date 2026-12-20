package com.eimemes.jaila

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eimemes.jaila.ui.JailaRoot
import com.eimemes.jaila.ui.JailaTheme
import com.eimemes.jaila.ui.JailaViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JailaTheme {
                val vm: JailaViewModel = viewModel()
                JailaRoot(vm)
            }
        }
    }
}
