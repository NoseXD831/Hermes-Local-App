package com.hermeslocal.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

// Oscuro por defecto (pedido explícito). El esquema claro existe por completitud de
// Material 3 pero no es el modo principal de esta app.
private val HermesDarkColors = darkColorScheme(
    primary = HermesOrange,
    onPrimary = OnHermesOrange,
    secondary = HermesOrangeDim,
    onSecondary = OnHermesOrange,
    background = Carbon950,
    onBackground = OnCarbonHigh,
    surface = Carbon900,
    onSurface = OnCarbonHigh,
    surfaceVariant = Carbon800,
    onSurfaceVariant = OnCarbonMedium,
    outline = Carbon600,
    error = StatusError,
)

private val HermesLightColors = lightColorScheme(
    primary = HermesOrangeDim,
    onPrimary = Color.White,
    secondary = HermesOrange,
)

@Composable
fun HermesLocalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HermesDarkColors else HermesLightColors
    val statusColors = DefaultHermesStatusColors // único set por ahora; ver HermesStatusColors.kt

    CompositionLocalProvider(LocalHermesStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HermesTypography,
            content = content,
        )
    }
}
