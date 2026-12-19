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
import kotlin.math.abs

/**
 * Cuánto está abierto el panel, de 0 (cerrado) a 1 (abierto del todo), para
 * que siga el dedo como la cortina de Android: mientras se arrastra baja o
 * sube con el dedo, y al soltar se queda en la parada más cercana según dónde
 * quedó y qué tan rápido iba.
 *
 * Como en Android, hay una parada intermedia: el panel mini ([mini]), con
 * unos pocos botones. Un deslizamiento corto lo deja ahí; seguir bajando (o
 * deslizar otra vez) lo abre completo.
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

    /**
     * Dónde queda el panel mini, en fracción de [alto]. 1 = sin parada mini
     * (el tema o los ajustes la apagaron, o todavía no se midió).
     */
    var mini by mutableFloatStateOf(1f)
        private set

    /** De 0 (en el mini o más arriba) a 1 (completo): cuánto pasó del mini al panel completo. */
    val expansion: Float
        get() = if (mini >= 1f) 1f else ((avance.value - mini) / (1f - mini)).coerceIn(0f, 1f)

    /** Si hay que dibujarlo (abierto, abriéndose, cerrándose o arrastrándose). */
    var visible by mutableStateOf(false)
        private set

    /** Si al abrirse rebota un poco al llegar (la animación "rebote" del tema). */
    var rebote = false

    private var arrastrando = false
    private var objetivo = 0f

    /**
     * Lo que mide el panel ya dibujado, en px: [arriba] es dónde empieza su
     * tarjeta, [completa] y [enMini] cuánto mide abierto del todo y en el mini
     * (0 = sin mini).
     */
    fun medir(arriba: Float, completa: Float, enMini: Float) {
        if (completa <= 0f) return
        val antes = mini
        val enElMini = !arrastrando && visible && antes < 1f && abs(avance.value - antes) < 0.002f && !avance.isRunning
        alto = arriba + completa
        mini = if (enMini > 0f && enMini < completa - 1f) (arriba + enMini) / alto else 1f
        // Quieto en el mini y el contenido cambió de alto (llegó o se fue una notificación):
        // [avance] es una fracción de [alto], así que se corre a la nueva parada para no quedar movido.
        if (enElMini && mini < 1f && mini != antes) {
            val nuevo = mini
            alcance.launch { avance.snapTo(nuevo) }
        }
    }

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
        val paradas = if (mini < 1f) listOf(0f, mini, 1f) else listOf(0f, 1f)
        // Rápido hacia un lado: la siguiente parada en esa dirección, aunque no haya pasado la mitad.
        val posibles = when {
            v > RAPIDO -> paradas.filter { it > objetivo }.ifEmpty { listOf(1f) }
            v < -RAPIDO -> paradas.filter { it < objetivo }.ifEmpty { listOf(0f) }
            else -> paradas
        }
        val adonde = objetivo + v * PROYECCION
        val destino = posibles.minBy { abs(it - adonde) }
        if (destino <= 0f) cerrar(v) else ir(destino, v)
    }

    /** Abre el panel completo. */
    fun abrir(velocidad: Float = 0f) = ir(1f, velocidad)

    /** Lo deja en el mini (o completo si no hay mini). */
    fun abrirMini(velocidad: Float = 0f) = ir(mini, velocidad)

    private fun ir(destino: Float, velocidad: Float) {
        arrastrando = false
        visible = true
        alcance.launch { avance.animateTo(destino, if (rebote) REBOTE else RESORTE, initialVelocity = velocidad) }
    }

    fun cerrar(velocidad: Float = 0f) {
        arrastrando = false
        // La respuesta a medio escribir no queda abierta para la próxima vez.
        olvidarRespuesta()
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
        olvidarRespuesta()
        visible = false
        alcance.launch { avance.snapTo(0f) }
    }

    private companion object {
        /** Más de esta velocidad (altos del panel por segundo) decide aunque no haya pasado la mitad. */
        const val RAPIDO = 0.8f

        /** Para elegir la parada: dónde quedaría si siguiera a esa velocidad este tiempo (s). */
        const val PROYECCION = 0.15f
        val RESORTE = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        val REBOTE = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
    }
}
