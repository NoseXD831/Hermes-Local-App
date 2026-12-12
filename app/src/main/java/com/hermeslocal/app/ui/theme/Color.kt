package com.hermeslocal.app.ui.theme

import androidx.compose.ui.graphics.Color

// Identidad visual Hermes Local: grafito + naranja. Ver ARCHITECTURE.md §2 y el pedido
// original (tema oscuro predeterminado, fondo gris carbón, detalles naranjas).

// Superficies (grafito, de más oscuro a más claro)
val Carbon950 = Color(0xFF121212)
val Carbon900 = Color(0xFF1A1A1A)
val Carbon800 = Color(0xFF242424)
val Carbon700 = Color(0xFF2E2E2E)
val Carbon600 = Color(0xFF3A3A3A)

// Texto sobre grafito
val OnCarbonHigh = Color(0xFFF2F2F2)
val OnCarbonMedium = Color(0xFFB8B8B8)
val OnCarbonLow = Color(0xFF7A7A7A)

// Acento Hermes
val HermesOrange = Color(0xFFFF7A33)
val HermesOrangeDim = Color(0xFFCC5F22)
val OnHermesOrange = Color(0xFF1A1A1A)

// Colores semánticos de estado (independientes del tema claro/oscuro), consultados vía
// LocalHermesStatusColors — nunca desde MaterialTheme.colorScheme directamente.
val StatusSuccess = Color(0xFF4CAF7D)
val StatusWarning = Color(0xFFE0A84A)
val StatusError = Color(0xFFE05A4A)
val StatusInfo = Color(0xFF4A9FE0)
