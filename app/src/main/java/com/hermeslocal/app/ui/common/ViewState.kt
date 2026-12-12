package com.hermeslocal.app.ui.common

/**
 * Patrón de estado obligatorio para toda pantalla que depende de red: evita que una
 * pantalla "simule" datos mientras carga o tras un error (ver ARCHITECTURE.md §3).
 */
sealed interface ViewState<out T> {
    data object Loading : ViewState<Nothing>
    data class Loaded<T>(val data: T) : ViewState<T>
    data class Error(val message: String) : ViewState<Nothing>
    data object Empty : ViewState<Nothing>
}
