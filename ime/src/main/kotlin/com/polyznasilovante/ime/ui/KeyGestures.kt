package com.polyznasilovante.ime.ui

import android.os.SystemClock
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.unit.dp
import kotlin.math.abs

enum class GestureMode {
    /** Toque y pulsación larga (letras, teclas de función). */
    TAP,
    /** Se repite mientras se mantiene; deslizar a la izquierda = acción alternativa (⌫). */
    REPEAT,
    /** Deslizar en horizontal mueve el cursor (barra espaciadora). */
    CURSOR,
    /**
     * Para celdas dentro de listas desplazables (emoji): no consume el toque ni los movimientos,
     * y si el dedo se desplaza antes de la pulsación larga se cancela para que la lista se mueva.
     */
    SCROLLABLE,
}

/** Lo que hace cada tecla ante cada fase del gesto. */
interface KeyGestureHandler {
    fun onDown() {}
    fun onTap() {}
    fun onLongPress(position: Offset) {}
    fun onLongDrag(position: Offset) {}
    fun onLongRelease() {}
    fun onRepeat() {}
    fun onCursor(steps: Int) {}
    fun onSwipeLeft() {}
    /** Siempre se llama al terminar, también si el gesto se cancela. */
    fun onEnd() {}
}

private enum class Phase { PRESSED, LONG, REPEATING, CURSOR, SWIPED }

private const val REPEAT_INTERVAL_MS = 50L
private const val CURSOR_STEP_DP = 12
private const val SWIPE_DP = 36

/**
 * Gestos de tecla escritos a mano para controlar los tiempos (pulsación larga, repetición)
 * sin depender de la detección de clics de Compose, que espera demasiado para un teclado.
 */
fun Modifier.keyGestures(
    longPressMs: Long,
    mode: GestureMode,
    handler: KeyGestureHandler,
): Modifier = pointerInput(longPressMs, mode, handler) {
    val stepPx = CURSOR_STEP_DP.dp.toPx()
    val swipePx = SWIPE_DP.dp.toPx()

    val slop = viewConfiguration.touchSlop

    awaitEachGesture {
        val scrollable = mode == GestureMode.SCROLLABLE
        val down = awaitFirstDown(requireUnconsumed = scrollable)
        if (!scrollable) down.consume()
        handler.onDown()
        if (mode == GestureMode.REPEAT) handler.onRepeat()

        var phase = Phase.PRESSED
        val longAt = down.uptimeMillis + longPressMs
        var nextRepeat = longAt
        var anchorX = down.position.x

        try {
            while (true) {
                val deadline: Long? = when (phase) {
                    Phase.PRESSED -> if (mode == GestureMode.REPEAT) nextRepeat else longAt
                    Phase.REPEATING -> nextRepeat
                    else -> null
                }
                val event: PointerEvent? = if (deadline != null) {
                    val wait = (deadline - SystemClock.uptimeMillis()).coerceAtLeast(1L)
                    withTimeoutOrNull(wait) { awaitPointerEvent() }
                } else {
                    awaitPointerEvent()
                }

                if (event == null) {
                    // Venció el tiempo sin moverse ni soltar.
                    if (mode == GestureMode.REPEAT) {
                        phase = Phase.REPEATING
                        handler.onRepeat()
                        nextRepeat = SystemClock.uptimeMillis() + REPEAT_INTERVAL_MS
                    } else if (phase == Phase.PRESSED) {
                        phase = Phase.LONG
                        handler.onLongPress(down.position)
                    }
                    continue
                }

                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (scrollable && phase == Phase.PRESSED) {
                    val moved = (change.position - down.position).getDistance()
                    // La lista ya está desplazándose o el dedo se movió: no es un toque.
                    if (change.isConsumed || moved > slop) break
                }
                if (!change.pressed) {
                    when (phase) {
                        Phase.PRESSED -> if (mode != GestureMode.REPEAT) handler.onTap()
                        Phase.LONG -> handler.onLongRelease()
                        Phase.SWIPED -> handler.onSwipeLeft()
                        Phase.REPEATING, Phase.CURSOR -> Unit
                    }
                    change.consume()
                    break
                }

                val dx = change.position.x - anchorX
                when {
                    phase == Phase.LONG -> handler.onLongDrag(change.position)
                    mode == GestureMode.CURSOR && abs(dx) >= stepPx &&
                        (phase == Phase.PRESSED || phase == Phase.CURSOR) -> {
                        val steps = (dx / stepPx).toInt()
                        handler.onCursor(steps)
                        anchorX += steps * stepPx
                        phase = Phase.CURSOR
                    }
                    mode == GestureMode.REPEAT && phase == Phase.PRESSED && dx <= -swipePx -> phase = Phase.SWIPED
                }
                if (!scrollable || phase == Phase.LONG) change.consume()
            }
        } finally {
            handler.onEnd()
        }
    }
}
