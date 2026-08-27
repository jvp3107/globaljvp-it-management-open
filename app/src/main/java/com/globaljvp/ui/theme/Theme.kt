package com.globaljvp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF1A1C1E),
    onSurface = Color(0xFFE2E2E6),
    outline = Color(0xFF8C9199),
    surfaceVariant = Color(0xFF42474E),
    onSurfaceVariant = Color(0xFFC2C7CF)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0061A4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF), secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFDFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1A1C1E),
    outline = Color(0xFF73777F),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF42474E)
)

@Composable
fun MyApplicationTheme(
    themeMode: com.globaljvp.ui.ThemeMode = com.globaljvp.ui.ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        com.globaljvp.ui.ThemeMode.LIGHT -> false
        com.globaljvp.ui.ThemeMode.DARK -> true
        com.globaljvp.ui.ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val targetColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    // Performance Optimized Theme Transition
    // We only animate critical background and primary colors to reduce recomposition pressure
    // while maintaining the smooth "liquid" feel.
    val duration = 400
    
    val primary = animateColorAsState(targetColorScheme.primary, tween(duration), label = "p").value
    val primaryContainer = animateColorAsState(targetColorScheme.primaryContainer, tween(duration), label = "pc").value
    val background = animateColorAsState(targetColorScheme.background, tween(duration), label = "bg").value
    val surface = animateColorAsState(targetColorScheme.surface, tween(duration), label = "s").value
    val surfaceVariant = animateColorAsState(targetColorScheme.surfaceVariant, tween(duration), label = "sv").value
    val onSurface = animateColorAsState(targetColorScheme.onSurface, tween(duration), label = "os").value
    val secondary = animateColorAsState(targetColorScheme.secondary, tween(duration), label = "sc").value

    val animatedColorScheme = targetColorScheme.copy(
        primary = primary,
        primaryContainer = primaryContainer,
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        onSurface = onSurface,
        secondary = secondary,
    )

    MaterialTheme(
        colorScheme = animatedColorScheme,
        typography = Typography,
        content = content
    )
}
