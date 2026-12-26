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
import androidx.compose.ui.unit.sp

private val ArgosLightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF102B62),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFFAFBFE),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFE9EEF6),
    onSurfaceVariant = Color(0xFF536176),
    outline = Color(0xFF9AA8BC),
    outlineVariant = Color(0xFFD8E0EC),
    error = Color(0xFFDC4242)
)

private val ArgosDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF082B63),
    primaryContainer = Color(0xFF174A91),
    onPrimaryContainer = Color(0xFFDCE9FF),
    secondary = Color(0xFFB7C5DA),
    onSecondary = Color(0xFF263449),
    secondaryContainer = Color(0xFF34445C),
    onSecondaryContainer = Color(0xFFDCE5F2),
    tertiary = Color(0xFF67D5E8),
    onTertiary = Color(0xFF003640),
    tertiaryContainer = Color(0xFF075767),
    onTertiaryContainer = Color(0xFFC8F5FA),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE7EDF7),
    surface = Color(0xFF111C2D),
    onSurface = Color(0xFFE7EDF7),
    surfaceVariant = Color(0xFF202D41),
    onSurfaceVariant = Color(0xFFB4C1D4),
    outline = Color(0xFF718198),
    outlineVariant = Color(0xFF34445A),
    error = Color(0xFFFF7777)
)

private val ArgosTypography = Typography(
    headlineLarge = Typography().headlineLarge.copy(fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = Typography().headlineMedium.copy(fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = Typography().titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = Typography().titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = Typography().bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = Typography().bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = Typography().labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp)
)

private val ArgosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArgosTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkMode) ArgosDarkColors else ArgosLightColors,
        typography = ArgosTypography,
        shapes = ArgosShapes,
        content = content
    )
}
