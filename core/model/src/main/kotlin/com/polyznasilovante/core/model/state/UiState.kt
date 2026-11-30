package com.polyznasilovante.core.model.state

import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * Estado único que consumen todas las pantallas y paneles del teclado.
 * Cada vista debe pintar los cuatro casos: cargando, vacío, datos y error.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val error: AppError, val retryable: Boolean = true) : UiState<Nothing>
}

/** Valor actual si hay datos; `null` en cualquier otro estado. */
fun <T> UiState<T>.dataOrNull(): T? = (this as? UiState.Success)?.data

/** Criterio por defecto de "vacío": colecciones, mapas y textos sin contenido. */
fun defaultIsEmpty(value: Any?): Boolean = when (value) {
    null -> true
    is Collection<*> -> value.isEmpty()
    is Map<*, *> -> value.isEmpty()
    is CharSequence -> value.isEmpty()
    else -> false
}

fun <T> Outcome<T>.toUiState(isEmpty: (T) -> Boolean = ::defaultIsEmpty): UiState<T> = when (this) {
    is Outcome.Success -> if (isEmpty(value)) UiState.Empty else UiState.Success(value)
    is Outcome.Failure -> UiState.Error(error)
}

/** Datos que pueden ser nulos: `null` se pinta como [UiState.Empty], nunca como un fallo. */
fun <T : Any> T?.toUiState(isEmpty: (T) -> Boolean = ::defaultIsEmpty): UiState<T> = when {
    this == null -> UiState.Empty
    isEmpty(this) -> UiState.Empty
    else -> UiState.Success(this)
}

/**
 * Flujo de resultados → flujo de estados, empezando en [UiState.Loading].
 * Cualquier excepción que se escape del flujo se convierte en [UiState.Error].
 */
fun <T> Flow<Outcome<T>>.asUiState(isEmpty: (T) -> Boolean = ::defaultIsEmpty): Flow<UiState<T>> =
    map { it.toUiState(isEmpty) }
        .onStart { emit(UiState.Loading) }
        .catch { throwable ->
            emit(UiState.Error(AppError.Unexpected(throwable.message ?: "flujo interrumpido")))
        }
