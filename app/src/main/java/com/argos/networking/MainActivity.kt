package com.argos.networking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.content.edit
import androidx.compose.runtime.*
import androidx.compose.foundation.isSystemInDarkTheme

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
            var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", if (prefs.contains("dark_mode")) { if (prefs.getBoolean("dark_mode", false)) "dark" else "light" } else "system") ?: "system") }\n            var numberNotation by remember { mutableStateOf(prefs.getString("number_notation", "international") ?: "international") }\n            var customIpKeypad by remember { mutableStateOf(prefs.getBoolean("custom_ip_keypad", false)) }
            val systemDarkMode = isSystemInDarkTheme()
            val darkMode = when (themeMode) { "dark" -> true; "light" -> false; else -> systemDarkMode }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !darkMode
            }
            ArgosTheme(darkMode = darkMode) {
                App(themeMode, numberNotation, customIpKeypad, { mode -> themeMode = mode; prefs.edit { putString("theme_mode", mode); putBoolean("dark_mode", mode == "dark") } }, { notation -> numberNotation = notation; prefs.edit { putString("number_notation", notation) } }, { enabled -> customIpKeypad = enabled; prefs.edit { putBoolean("custom_ip_keypad", enabled) } })
            }
        }
    }
}
