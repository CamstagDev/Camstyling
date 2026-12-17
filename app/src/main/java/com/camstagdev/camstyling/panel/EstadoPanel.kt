package com.camstagdev.camstyling.panel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Cuánto está abierto el panel, de 0 (cerrado) a 1 (abierto), para que siga
 * el dedo como la cortina de Android: mientras se arrastra baja o sube con
 * el dedo, y al soltar termina de abrirse o de cerrarse según dónde quedó y
 * qué tan rápido iba.
 *
 * [avance] se lee solo al dibujar (graphicsLayer, drawBehind), así que
 * arrastrar no vuelve a armar la pantalla en cada cuadro.
 *
 * [alcance] tiene que tener reloj de cuadros: el de una pantalla de Compose
 * o AndroidUiDispatcher.Main (el servicio de accesibilidad).
 */
@Stable
class EstadoPanel(
    private val alcance: CoroutineScope,
    altoInicial: Float,
    /** Cuando termina de cerrarse (el servicio quita su ventana). */
    private val alCerrarse: () -> Unit = {},
) {
    val avance = Animatable(0f)

    /** Lo que recorre el panel al abrirse, en px: de arriba de la pantalla hasta su borde de abajo. */
    var alto by mutableFloatStateOf(altoInicial.coerceAtLeast(1f))

    /** Si hay que dibujarlo (abierto, abriéndose, cerrándose o arrastrándose). */
    var visible by mutableStateOf(false)
        private set

    private var arrastrando = false
    private var objetivo = 0f

    /** El dedo se movió [dy] px (positivo = hacia abajo). */
    fun arrastrar(dy: Float) {
        if (!arrastrando) {
            arrastrando = true
            objetivo = avance.value
        }
        visible = true
        objetivo = (objetivo + dy / alto).coerceIn(0f, 1f)
        val valor = objetivo
        alcance.launch { avance.snapTo(valor) }
    }

    /** El dedo se levantó yendo a [velocidad] px/s (positivo = hacia abajo). */
    fun soltar(velocidad: Float) {
        if (!arrastrando) return
        val v = velocidad / alto
        val abrir = when {
            v > RAPIDO -> true
            v < -RAPIDO -> false
            else -> objetivo > 0.5f
        }
        if (abrir) abrir(v) else cerrar(v)
    }

    fun abrir(velocidad: Float = 0f) {
        arrastrando = false
        visible = true
        alcance.launch { avance.animateTo(1f, RESORTE, initialVelocity = velocidad) }
    }

    fun cerrar(velocidad: Float = 0f) {
        arrastrando = false
        if (!visible) return
        alcance.launch {
            avance.animateTo(0f, RESORTE, initialVelocity = velocidad)
            // Si otro arrastre lo interrumpió, animateTo se cancela y no llega aquí.
            visible = false
            alCerrarse()
        }
    }

    /** Cerrado al instante, sin animación (por ejemplo, al volver al inicio). */
    fun cerrarYa() {
        arrastrando = false
        visible = false
        alcance.launch { avance.snapTo(0f) }
    }

    private companion object {
        /** Más de esta velocidad (altos del panel por segundo) decide aunque no haya pasado la mitad. */
        const val RAPIDO = 0.8f
        val RESORTE = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    }
}
