package com.eimemes.jaila

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eimemes.jaila.ui.JailaRoot
import com.eimemes.jaila.ui.JailaTheme
import com.eimemes.jaila.ui.JailaViewModel
import com.eimemes.jaila.ui.SplashIntro
import com.eimemes.jaila.ui.TermsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: JailaViewModel = viewModel()
            JailaTheme {
                var splash by rememberSaveable { mutableStateOf(true) }
                val accepted by vm.termsAccepted.collectAsStateWithLifecycle()
                // 0 = intro, 1 = terms (nothing else is reachable until agreed), 2 = the app
                val screen = if (splash) 0 else if (!accepted) 1 else 2
                Crossfade(screen, label = "screen") { s ->
                    when (s) {
                        0 -> SplashIntro { splash = false }
                        1 -> TermsScreen(onAccept = vm::acceptTerms)
                        else -> JailaRoot(vm)
                    }
                }
            }
        }
    }
}
