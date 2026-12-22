package com.argos.networking

import android.content.Context
import android.content.ClipData
import android.widget.Toast
import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.net.ConnectivityManager
import android.net.Network
import android.net.LinkProperties
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.content.edit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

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
                colorScheme = if (darkMode) darkColorScheme(
                    primary = Color(0xFFED1765), secondary = Color(0xFF00C8D2), tertiary = Color(0xFFFFB52E),
                    background = Color(0xFF11121F), surface = Color(0xFF151522), surfaceVariant = Color(0xFF1E1E2E),
                    onPrimary = Color.White, onSecondary = Color(0xFF07191B), onBackground = Color(0xFFF4F3FA),
                    onSurface = Color(0xFFF4F3FA), onSurfaceVariant = Color(0xFFB8B7C8)
                ) else lightColorScheme(
                    primary = Color(0xFFED1765), secondary = Color(0xFF008F99), tertiary = Color(0xFFB87500),
                    background = Color(0xFFF7F6FA), surface = Color.White, surfaceVariant = Color(0xFFF0EDF4),
                    onPrimary = Color.White, onSecondary = Color.White, onBackground = Color(0xFF201B27),
                    onSurface = Color(0xFF201B27), onSurfaceVariant = Color(0xFF625B69)
                )
            ,
                shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp))
            ) {
                App(darkMode) { darkMode = it; prefs.edit { putBoolean("dark_mode", it) } }
            }
        }
    }
}
