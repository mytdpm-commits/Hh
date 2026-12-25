package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val JarvisColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidObsidian,
    primaryContainer = NavyElevated,
    onPrimaryContainer = CyanBright,
    secondary = HoloSapphire,
    onSecondary = IceWhite,
    secondaryContainer = NavyPanel,
    onSecondaryContainer = MistCyan,
    tertiary = PlasmaAmber,
    onTertiary = VoidObsidian,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = PlasmaAmber,
    background = VoidObsidian,
    onBackground = IceWhite,
    surface = NavyPanel,
    onSurface = IceWhite,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = MistCyan,
    outline = CyanBorder,
    outlineVariant = DividerNavy,
    error = AlertCrimson,
    onError = IceWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = AlertCrimson
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
