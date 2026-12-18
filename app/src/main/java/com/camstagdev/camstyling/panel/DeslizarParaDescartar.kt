package com.camstagdev.camstyling.panel

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sign

/**
 * Deslizar a un lado para descartar, como en Android: la fila sigue al
 * dedo y se va desvaneciendo; si se soltó lejos (más de 40 % del ancho) o
 * rápido hacia afuera, sale y se descarta; si no, vuelve a su lugar. Con
 * [habilitado] en false (notificaciones fijas) la fila no se mueve.
 * Los toques siguen llegando a la fila: solo un gesto de lado la mueve.
 */
@Composable
fun DeslizarParaDescartar(habilitado: Boolean, alDescartar: () -> Unit, contenido: @Composable () -> Unit) {
    val hapticos = LocalHapticFeedback.current
    val rapido = with(LocalDensity.current) { 600.dp.toPx() } // por segundo
    val descartar by rememberUpdatedState(alDescartar)
    var x by remember { mutableFloatStateOf(0f) }
    var ancho by remember { mutableIntStateOf(1) }
    var saliendo by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { ancho = it.width.coerceAtLeast(1) }
            .graphicsLayer {
                translationX = x
                alpha = 1f - (abs(x) / ancho).coerceIn(0f, 1f) * 0.9f
            }
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = habilitado && saliendo == 0f,
                state = rememberDraggableState { d -> x += d },
                onDragStopped = { velocidad ->
                    val lejos = abs(x) > ancho * 0.4f
                    val tiron = abs(velocidad) > rapido && (x == 0f || sign(velocidad) == sign(x))
                    if (lejos || tiron) {
                        val lado = if (x != 0f) sign(x) else sign(velocidad)
                        saliendo = lado
                        animate(x, lado * ancho, initialVelocity = velocidad, animationSpec = tween(160)) { v, _ -> x = v }
                        hapticos.performHapticFeedback(HapticFeedbackType.LongPress)
                        descartar()
                        // Si la app no la dejó borrar y sigue ahí, que vuelva a verse.
                        delay(1500)
                        saliendo = 0f
                        animate(x, 0f, animationSpec = spring()) { v, _ -> x = v }
                    } else {
                        animate(x, 0f, initialVelocity = velocidad, animationSpec = spring()) { v, _ -> x = v }
                    }
                },
            ),
    ) { contenido() }
}
