package com.argos.networking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.content.edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    override fun onDestroy() {
        MobileInfo.unregisterDisplayCallback(this)
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("argos_settings", MODE_PRIVATE)
        setContent {
            var darkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !darkMode
            }
            MaterialTheme(colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()) {
                App(darkMode) { darkMode = it; prefs.edit { putBoolean("dark_mode", it) } }
            }
        }
    }
}
