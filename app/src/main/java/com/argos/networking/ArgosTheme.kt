package com.argos.networking

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArgosLightColors = lightColorScheme(
    primary = Color(0xFF006B63),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9CF2E5),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF41645F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC4EAE3),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFF426278),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC5E7FF),
    onTertiaryContainer = Color(0xFF001E2D),
    background = Color(0xFFF7FAF9),
    onBackground = Color(0xFF191C1B),
    surface = Color(0xFFF7FAF9),
    onSurface = Color(0xFF191C1B),
    surfaceVariant = Color(0xFFDBE5E1),
    onSurfaceVariant = Color(0xFF404946),
    outline = Color(0xFF707A75)
)

private val ArgosDarkColors = darkColorScheme(
    primary = Color(0xFF80D5C8),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005047),
    onPrimaryContainer = Color(0xFF9CF2E5),
    secondary = Color(0xFFA8CEC6),
    onSecondary = Color(0xFF103731),
    secondaryContainer = Color(0xFF284B45),
    onSecondaryContainer = Color(0xFFC4EAE3),
    tertiary = Color(0xFFA9CBE2),
    onTertiary = Color(0xFF0D3448),
    tertiaryContainer = Color(0xFF294B60),
    onTertiaryContainer = Color(0xFFC5E7FF),
    background = Color(0xFF101413),
    onBackground = Color(0xFFE0E5E2),
    surface = Color(0xFF101413),
    onSurface = Color(0xFFE0E5E2),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBEC9C3),
    outline = Color(0xFF89938D)
)

private val ArgosShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ArgosTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkMode) ArgosDarkColors else ArgosLightColors,
        typography = Typography(),
        shapes = ArgosShapes,
        content = content
    )
}
