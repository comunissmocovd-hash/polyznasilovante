package com.polyznasilovante.core.data.util

import javax.inject.Qualifier

/** Reloj inyectable para que los tests controlen el tiempo. */
fun interface Clock {
    fun nowMillis(): Long

    companion object {
        val System: Clock = Clock { java.lang.System.currentTimeMillis() }
    }
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Ámbito de aplicación para trabajo que debe sobrevivir a una pantalla (DataStore, limpiezas). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
