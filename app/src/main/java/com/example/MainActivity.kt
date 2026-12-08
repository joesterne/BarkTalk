package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.firebase.configureAppCheck
import com.example.ui.BarkTalkApp
import com.example.ui.BarkTalkViewModel
import com.example.ui.theme.BarkTalkTheme
import com.example.ui.theme.ThemeDarkMode
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val viewModel: BarkTalkViewModel by viewModels()
    private val currentIntentFlow = MutableStateFlow<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        currentIntentFlow.value = intent

        enableEdgeToEdge()

        setContent {
            val selectedPalette by viewModel.selectedColorPalette.collectAsStateWithLifecycle()
            val selectedDarkMode by viewModel.selectedDarkMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (selectedDarkMode) {
                ThemeDarkMode.LIGHT -> false
                ThemeDarkMode.DARK -> true
                ThemeDarkMode.SYSTEM -> systemDark
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            BarkTalkTheme(
                colorPalette = selectedPalette,
                darkMode = selectedDarkMode
            ) {
                BarkTalkApp(
                    viewModel = viewModel,
                    intentFlow = currentIntentFlow
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntentFlow.value = intent
    }
}
