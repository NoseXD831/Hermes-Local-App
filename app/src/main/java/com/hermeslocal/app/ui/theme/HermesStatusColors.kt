package com.hermeslocal.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores semánticos de estado (éxito/advertencia/error/info), independientes de si el
 * esquema de color activo es claro u oscuro. Acceder siempre vía
 * `LocalHermesStatusColors.current.success`, nunca vía `MaterialTheme.colorScheme`
 * (ese esquema no tiene semántica de "estado del gateway" o "resultado de un cron job").
 */
data class HermesStatusColors(
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
)

val DefaultHermesStatusColors = HermesStatusColors(
    success = StatusSuccess,
    warning = StatusWarning,
    error = StatusError,
    info = StatusInfo,
)

val LocalHermesStatusColors = staticCompositionLocalOf { DefaultHermesStatusColors }
