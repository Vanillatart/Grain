package com.grain.app

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private fun hsl(h: Float, s: Float, l: Float): Color =
    Color.hsl(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))

private fun hueOf(p: Palette): Float = when (p) {
    Palette.WHEAT -> 42f
    Palette.OCEAN -> 205f
    Palette.FOREST -> 140f
    Palette.BERRY -> 335f
    Palette.SUNSET -> 14f
    Palette.SLATE -> 220f
}

private fun satOf(p: Palette): Float = if (p == Palette.SLATE) 0.20f else 1f

/** Colour dot shown in the palette picker. */
fun palettePreview(p: Palette): Color = hsl(hueOf(p), 0.55f * satOf(p), 0.45f)

/** Builds a full Material 3 scheme from one hue, so every palette is consistent and readable. */
fun paletteScheme(p: Palette, dark: Boolean, amoled: Boolean): ColorScheme {
    val h = hueOf(p)
    val k = satOf(p)
    fun c(s: Float, l: Float, dh: Float = 0f) = hsl(h + dh, s * k, l)

    if (!dark) {
        return lightColorScheme(
            primary = c(.50f, .36f), onPrimary = Color.White,
            primaryContainer = c(.60f, .88f), onPrimaryContainer = c(.70f, .12f),
            secondary = c(.28f, .38f), onSecondary = Color.White,
            secondaryContainer = c(.35f, .89f), onSecondaryContainer = c(.45f, .12f),
            tertiary = c(.40f, .38f, 40f), onTertiary = Color.White,
            tertiaryContainer = c(.50f, .88f, 40f), onTertiaryContainer = c(.60f, .12f, 40f),
            background = c(.45f, .97f), onBackground = c(.20f, .10f),
            surface = c(.45f, .97f), onSurface = c(.20f, .10f),
            surfaceVariant = c(.30f, .90f), onSurfaceVariant = c(.15f, .30f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = c(.40f, .95f),
            surfaceContainer = c(.38f, .93f),
            surfaceContainerHigh = c(.35f, .91f),
            surfaceContainerHighest = c(.33f, .89f),
            outline = c(.10f, .45f), outlineVariant = c(.20f, .80f)
        )
    }
    val base = darkColorScheme(
        primary = c(.65f, .76f), onPrimary = c(.70f, .14f),
        primaryContainer = c(.45f, .26f), onPrimaryContainer = c(.70f, .90f),
        secondary = c(.30f, .75f), onSecondary = c(.40f, .15f),
        secondaryContainer = c(.22f, .26f), onSecondaryContainer = c(.40f, .90f),
        tertiary = c(.45f, .75f, 40f), onTertiary = c(.60f, .15f, 40f),
        tertiaryContainer = c(.35f, .26f, 40f), onTertiaryContainer = c(.60f, .90f, 40f),
        background = c(.18f, .09f), onBackground = c(.15f, .90f),
        surface = c(.18f, .09f), onSurface = c(.15f, .90f),
        surfaceVariant = c(.12f, .22f), onSurfaceVariant = c(.12f, .75f),
        surfaceContainerLowest = c(.18f, .06f),
        surfaceContainerLow = c(.18f, .11f),
        surfaceContainer = c(.17f, .13f),
        surfaceContainerHigh = c(.16f, .16f),
        surfaceContainerHighest = c(.15f, .19f),
        outline = c(.08f, .60f), outlineVariant = c(.12f, .30f)
    )
    return if (amoled) base.copy(
        background = Color.Black, surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = c(.10f, .05f),
        surfaceContainer = c(.10f, .08f),
        surfaceContainerHigh = c(.10f, .11f),
        surfaceContainerHighest = c(.10f, .14f)
    ) else base
}

@Composable
fun GrainTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val ctx = LocalContext.current
    val scheme = if (settings.dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val s = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        if (dark && settings.amoled) s.copy(background = Color.Black, surface = Color.Black) else s
    } else {
        paletteScheme(settings.palette, dark, settings.amoled)
    }

    // Status/navigation bar icon colour follows the app theme, not just the system theme.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}
