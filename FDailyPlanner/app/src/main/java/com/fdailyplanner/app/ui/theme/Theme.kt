package com.fdailyplanner.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.fdailyplanner.app.data.Settings
import com.fdailyplanner.app.data.ThemeMode

data class Accent(val name: String, val color: Color)

val Accents = listOf(
    Accent("Teal", Color(0xFF2E7D6B)),
    Accent("Blue", Color(0xFF1E6FD9)),
    Accent("Indigo", Color(0xFF5C5BD6)),
    Accent("Purple", Color(0xFF8E3FB5)),
    Accent("Rose", Color(0xFFC2185B)),
    Accent("Orange", Color(0xFFE0661B)),
    Accent("Green", Color(0xFF3B8C2F)),
    Accent("Graphite", Color(0xFF455A64)),
    Accent("System colours", Color(0xFF888888)),
)

val PriorityHigh = Color(0xFFE53935)
val PriorityMedium = Color(0xFFFB8C00)
val PriorityLow = Color(0xFF1E88E5)

@Composable
fun FDailyPlannerTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val accentIndex = settings.accent.coerceIn(0, Accents.lastIndex)
    val useDynamic = accentIndex == Accents.lastIndex && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val seed = Accents[if (accentIndex == Accents.lastIndex) 0 else accentIndex].color
    val scheme = when {
        useDynamic && dark -> dynamicDarkColorScheme(LocalContext.current)
        useDynamic -> dynamicLightColorScheme(LocalContext.current)
        dark -> {
            val p = lerp(seed, Color.White, 0.35f)
            darkColorScheme(
                primary = p, onPrimary = Color(0xFF0B1F1A),
                primaryContainer = lerp(seed, Color.Black, 0.45f), onPrimaryContainer = lerp(seed, Color.White, 0.8f),
                secondary = p, secondaryContainer = lerp(seed, Color(0xFF1B1B1F), 0.7f),
                onSecondaryContainer = lerp(seed, Color.White, 0.85f),
                tertiary = p,
            )
        }
        else -> lightColorScheme(
            primary = seed, onPrimary = Color.White,
            primaryContainer = lerp(seed, Color.White, 0.82f), onPrimaryContainer = lerp(seed, Color.Black, 0.55f),
            secondary = seed, secondaryContainer = lerp(seed, Color.White, 0.86f),
            onSecondaryContainer = lerp(seed, Color.Black, 0.6f),
            tertiary = seed,
            surface = Color(0xFFFCFCFD), background = Color(0xFFFCFCFD),
            surfaceContainer = lerp(seed, Color.White, 0.94f),
            surfaceContainerLow = lerp(seed, Color.White, 0.965f),
            surfaceContainerHigh = lerp(seed, Color.White, 0.91f),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
