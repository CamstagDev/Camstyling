package com.camstagdev.camstyling.lanzador

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange

/**
 * Arrastrar dentro de una carpeta abierta: mantener una app y moverla la
 * cambia de lugar mientras se arrastra; llevarla fuera de la carpeta y
 * soltarla la saca. Todo en coordenadas de la ventana del diálogo.
 */
class ArrastreEnCarpeta(claves: List<String>) {
    /** El orden que se ve ahora (cambia en vivo al arrastrar). */
    var orden by mutableStateOf(claves)
    /** La app que se está arrastrando. */
    var tomada by mutableStateOf<String?>(null)
        private set
    var moviendo by mutableStateOf(false)
        private set
    /** El dedo, en la ventana del diálogo. */
    var dedo by mutableStateOf(Offset.Zero)
        private set
    /** El dedo está fuera de la carpeta: al soltar, la app sale. */
    var fuera by mutableStateOf(false)
        private set

    /** Dónde está cada app (se anotan al dibujarse). */
    val celdas = HashMap<String, Rect>()
    /** Dónde empieza la cuadrícula (para pasar del toque a la ventana). */
    var origenCuadricula = Offset.Zero
    /** La carpeta entera (nombre y apps): fuera de esto, la app sale. */
    var zona = Rect.Zero

    fun enPunto(p: Offset): String? = celdas.entries.firstOrNull { it.value.contains(p) }?.key

    fun tomar(clave: String, p: Offset) { tomada = clave; dedo = p; moviendo = false; fuera = false }

    /** Mueve el dedo y acomoda la app. Devuelve true si cambió de lugar (para el tic). */
    fun mover(p: Offset): Boolean {
        val t = tomada ?: return false
        moviendo = true
        dedo = p
        fuera = zona != Rect.Zero && !zona.contains(p)
        if (fuera) return false
        val sobre = enPunto(p) ?: return false
        if (sobre == t) return false
        val l = orden.toMutableList()
        val i = l.indexOf(sobre)
        l.remove(t)
        l.add(i, t)
        orden = l
        return true
    }

    fun soltar() { tomada = null; moviendo = false; fuera = false }
}

/**
 * Los gestos de toda la cuadrícula de una carpeta: tocar abre, mantener y
 * soltar sin mover abre el menú de siempre, y mantener y mover arrastra.
 * Va en la cuadrícula y no en cada ícono para que el gesto siga aunque la
 * app cambie de fila.
 */
fun Modifier.gestosDeCarpeta(
    a: ArrastreEnCarpeta,
    hapticos: HapticFeedback,
    puedeArrastrar: Boolean,
    alTocar: (String) -> Unit,
    alMantener: (String) -> Unit,
    alSoltar: (clave: String, fuera: Boolean) -> Unit,
): Modifier = pointerInput(a, puedeArrastrar) {
    awaitEachGesture {
        val abajo = awaitFirstDown(requireUnconsumed = false)
        val clave = a.enPunto(abajo.position + a.origenCuadricula) ?: return@awaitEachGesture
        // 0 = se mantuvo, 1 = toque, 2 = se canceló (por ejemplo, se desplazó la lista).
        var resultado = 0
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            val arriba = waitForUpOrCancellation()
            resultado = if (arriba != null) { arriba.consume(); 1 } else 2
        }
        if (resultado == 1) { alTocar(clave); return@awaitEachGesture }
        if (resultado == 2) return@awaitEachGesture

        hapticos.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!puedeArrastrar) { alMantener(clave); return@awaitEachGesture }

        a.tomar(clave, abajo.position + a.origenCuadricula)
        var recorrido = 0f
        while (true) {
            val evento = awaitPointerEvent()
            val c = evento.changes.firstOrNull { it.id == abajo.id } ?: break
            if (!c.pressed) { c.consume(); break }
            recorrido += c.positionChange().getDistance()
            c.consume()
            if (recorrido > viewConfiguration.touchSlop || a.moviendo) {
                if (a.mover(c.position + a.origenCuadricula)) hapticos.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        val movio = a.moviendo
        val fuera = a.fuera
        a.soltar()
        if (movio) {
            hapticos.performHapticFeedback(HapticFeedbackType.LongPress)
            alSoltar(clave, fuera)
        } else {
            alMantener(clave)
        }
    }
}
