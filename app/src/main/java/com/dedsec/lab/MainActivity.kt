package com.dedsec.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedsec.lab.core.design.DedSecTheme
import com.dedsec.lab.feature.command.AppViewModel
import com.dedsec.lab.feature.consent.ConsentScreen
import com.dedsec.lab.navigation.MainShell
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DedSecTheme {
                DedSecRoot()
            }
        }
    }
}

@Composable
private fun DedSecRoot(app: AppViewModel = hiltViewModel()) {
    val accepted by app.accepted.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = accepted,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "consent"
    ) { hasConsent ->
        if (hasConsent) {
            MainShell()
        } else {
            ConsentScreen(onAccept = app::acceptConsent)
        }
    }
}
