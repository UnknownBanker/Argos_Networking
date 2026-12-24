package com.argos.networking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.content.edit
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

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
            MaterialTheme(
                typography = MaterialTheme.typography.copy(
                    bodySmall = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    titleSmall = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp)
                ),
                colorScheme = if (darkMode) darkColorScheme() else lightColorScheme(),
                shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp))
            ) {
                App(darkMode) { darkMode = it; prefs.edit { putBoolean("dark_mode", it) } }
            }
        }
    }
}
