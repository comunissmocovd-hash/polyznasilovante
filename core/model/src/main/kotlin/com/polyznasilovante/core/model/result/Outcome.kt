package com.polyznasilovante.core.model.result

import kotlin.coroutines.cancellation.CancellationException

/**
 * Error tipado de la app. Ningún repositorio lanza excepciones hacia arriba:
 * todo fallo se convierte en un [AppError] dentro de [Outcome.Failure].
 */
sealed interface AppError {
    val message: String

    /** Un recurso (distribución, tema, asset…) no existe. */
    data class NotFound(val what: String) : AppError {
        override val message: String get() = "No encontrado: $what"
    }

    /** Un JSON u otro formato no se pudo leer. */
    data class Parse(val source: String, val detail: String) : AppError {
        override val message: String get() = "Error al leer $source: $detail"
    }

    /** El contenido se leyó, pero no cumple las reglas (filas vacías, anchos inválidos…). */
    data class Validation(val source: String, val problems: List<String>) : AppError {
        override val message: String
            get() = "Datos no válidos en $source: ${problems.joinToString("; ")}"
    }

    /** Fallo de disco, de permisos o de lectura de recursos. */
    data class Io(val detail: String) : AppError {
        override val message: String get() = "Error de E/S: $detail"
    }

    /** Cualquier otra cosa inesperada. */
    data class Unexpected(val detail: String) : AppError {
        override val message: String get() = "Error inesperado: $detail"
    }
}

/** Resultado explícito: éxito con valor o fallo con [AppError]. */
sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>

    val isSuccess: Boolean get() = this is Success
}

fun <T> T.asSuccess(): Outcome<T> = Outcome.Success(this)

fun AppError.asFailure(): Outcome<Nothing> = Outcome.Failure(this)

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

inline fun <T, R> Outcome<T>.flatMap(transform: (T) -> Outcome<R>): Outcome<R> = when (this) {
    is Outcome.Success -> transform(value)
    is Outcome.Failure -> this
}

inline fun <T> Outcome<T>.getOrElse(fallback: (AppError) -> T): T = when (this) {
    is Outcome.Success -> value
    is Outcome.Failure -> fallback(error)
}

fun <T> Outcome<T>.getOrNull(): T? = (this as? Outcome.Success)?.value

fun <T> Outcome<T>.errorOrNull(): AppError? = (this as? Outcome.Failure)?.error

inline fun <T> Outcome<T>.onSuccess(action: (T) -> Unit): Outcome<T> {
    if (this is Outcome.Success) action(value)
    return this
}

inline fun <T> Outcome<T>.onFailure(action: (AppError) -> Unit): Outcome<T> {
    if (this is Outcome.Failure) action(error)
    return this
}

/**
 * Ejecuta [block] y convierte cualquier excepción en [Outcome.Failure].
 * Las [CancellationException] se relanzan para no romper la cancelación de corrutinas.
 */
inline fun <T> outcomeOf(
    mapError: (Throwable) -> AppError = { AppError.Unexpected(it.message ?: it::class.simpleName.orEmpty()) },
    block: () -> T,
): Outcome<T> = try {
    Outcome.Success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (throwable: Throwable) {
    Outcome.Failure(mapError(throwable))
}

/** Convierte una lista de resultados en un resultado de lista; falla con el primer error. */
fun <T> List<Outcome<T>>.sequence(): Outcome<List<T>> {
    val values = ArrayList<T>(size)
    for (item in this) {
        when (item) {
            is Outcome.Success -> values += item.value
            is Outcome.Failure -> return item
        }
    }
    return Outcome.Success(values)
}
