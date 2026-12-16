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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange

/** Un lugar del inicio: un elemento de una página o del dock. */
sealed interface Lugar {
    data class Pag(val pagina: Int, val indice: Int) : Lugar
    data class Dock(val indice: Int) : Lugar
}

/** Cómo se suelta: antes o después de otro, juntándolo (carpeta), o al final de una página o del dock. */
enum class Modo { ANTES, DESPUES, JUNTAR, FINAL_PAGINA, FINAL_DOCK }

/**
 * Arrastrar y soltar en el inicio: mantener presionada una app o carpeta y
 * moverla. Sobre otra app hace una carpeta; sobre una carpeta, entra; en un
 * borde de otro ícono, se pone antes o después; en un espacio vacío, al
 * final de la página; en el dock, al dock. Llevándola al borde de la
 * pantalla se pasa de página. Si se suelta sin moverla, sale su menú.
 *
 * La celda detecta el "mantener" y el resto del gesto lo sigue la pantalla
 * entera, para no perderlo si la página de origen deja de verse.
 */
class Arrastre {
    /** Lo que se mantuvo presionado (todavía puede ser solo "abrir el menú"). */
    var origen by mutableStateOf<Lugar?>(null)
        private set
    var elemento by mutableStateOf<Elemento?>(null)
        private set
    /** Ya se está moviendo. */
    var moviendo by mutableStateOf(false)
        private set
    var posicion by mutableStateOf(Offset.Zero)
        private set

    private var alMantener: (() -> Unit)? = null

    /** Dónde está cada celda en la pantalla (se anotan al dibujarse). */
    val celdas = HashMap<Lugar, Rect>()
    var zonaDock: Rect? = null

    fun preparar(lugar: Lugar, e: Elemento, mantener: () -> Unit) {
        origen = lugar; elemento = e; alMantener = mantener; moviendo = false
    }

    val preparado: Boolean get() = origen != null

    fun empezar(p: Offset) { moviendo = true; posicion = p }

    fun mover(p: Offset) { posicion = p }

    /** Se soltó sin moverse: el menú de siempre. */
    fun mantener() {
        val m = alMantener
        limpiar()
        m?.invoke()
    }

    fun limpiar() {
        origen = null; elemento = null; moviendo = false; alMantener = null
    }

    /** Qué pasa si se suelta en [p] estando en la página [pagina]: (destino, modo), o null si nada. */
    fun destino(p: Offset, pagina: Int): Pair<Lugar?, Modo>? {
        val o = origen ?: return null
        val encima = celdas.entries.firstOrNull { (l, r) ->
            (l is Lugar.Dock || (l is Lugar.Pag && l.pagina == pagina)) && r.contains(p)
        }
        if (encima != null) {
            val (lugar, r) = encima
            if (lugar == o) return null
            val dx = (p.x - r.left) / r.width
            val modo = when {
                dx in 0.25f..0.75f -> Modo.JUNTAR
                dx < 0.25f -> Modo.ANTES
                else -> Modo.DESPUES
            }
            return lugar to modo
        }
        if (zonaDock?.contains(p) == true) return null to Modo.FINAL_DOCK
        return null to Modo.FINAL_PAGINA
    }
}

/**
 * Tocar, mantener y empezar a arrastrar en una celda. Con [arrastre] null
 * (inicio bloqueado) mantener solo abre el menú.
 */
fun Modifier.gestosDeCelda(
    clave: Any,
    hapticos: HapticFeedback,
    alTocar: () -> Unit,
    alMantener: () -> Unit,
    arrastre: Arrastre?,
    lugar: Lugar?,
    elemento: Elemento?,
): Modifier = pointerInput(clave, arrastre != null) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        // 0 = se mantuvo, 1 = toque, 2 = se canceló (otra cosa tomó el gesto).
        var resultado = 0
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            val arriba = waitForUpOrCancellation()
            resultado = if (arriba != null) { arriba.consume(); 1 } else 2
        }
        when (resultado) {
            1 -> alTocar()
            0 -> {
                hapticos.performHapticFeedback(HapticFeedbackType.LongPress)
                if (arrastre != null && lugar != null && elemento != null) {
                    // De aquí en adelante lo sigue la pantalla (seguirArrastre).
                    arrastre.preparar(lugar, elemento, alMantener)
                } else {
                    alMantener()
                }
            }
        }
    }
}

/**
 * En la pantalla entera: sigue el dedo cuando una celda preparó un
 * arrastre. Mira los eventos antes que nadie (pase Initial) y los consume
 * solo mientras arrastra, así las páginas no se mueven debajo.
 */
fun Modifier.seguirArrastre(arrastre: Arrastre, umbral: Float, alSoltar: (Offset) -> Unit): Modifier = pointerInput(arrastre) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var recorrido = 0f
        while (true) {
            val evento = awaitPointerEvent(PointerEventPass.Initial)
            val c = evento.changes.firstOrNull() ?: break
            if (!c.pressed) {
                if (arrastre.preparado) {
                    if (arrastre.moviendo) {
                        c.consume()
                        alSoltar(c.position)
                        arrastre.limpiar()
                    } else {
                        arrastre.mantener()
                    }
                }
                break
            }
            if (arrastre.preparado) {
                recorrido += c.positionChange().getDistance()
                if (!arrastre.moviendo && recorrido > umbral) arrastre.empezar(c.position)
                if (arrastre.moviendo) {
                    arrastre.mover(c.position)
                    c.consume()
                }
            }
        }
    }
}

/** Suelta [origen] según [modo]. Si no se puede (dock lleno, un widget al dock...), queda igual. */
fun Escritorio.soltar(origen: Lugar, destino: Lugar?, modo: Modo, paginaActual: Int): Escritorio {
    val pags = paginas.map { it.toMutableList() }.toMutableList()
    val dk = dock.toMutableList()
    fun lista(l: Lugar): MutableList<Elemento> = when (l) { is Lugar.Pag -> pags[l.pagina]; is Lugar.Dock -> dk }
    fun get(l: Lugar): Elemento? = when (l) { is Lugar.Pag -> pags.getOrNull(l.pagina)?.getOrNull(l.indice); is Lugar.Dock -> dk.getOrNull(l.indice) }

    val e = get(origen) ?: return this
    val alDock = destino is Lugar.Dock || modo == Modo.FINAL_DOCK
    if (alDock && e is Elemento.Widget) return this
    val desdeDock = origen is Lugar.Dock
    val t = destino?.let { get(it) ?: return this }
    // Al dock solo si hay lugar (o si ya estaba en el dock), salvo que entre en una carpeta del dock.
    val entraEnCarpeta = modo == Modo.JUNTAR && e is Elemento.App && (t is Elemento.App || t is Elemento.Carpeta)
    if (alDock && !desdeDock && !entraEnCarpeta && dk.size >= tamanoDock) return this

    lista(origen).let { l -> l.removeAt(l.indexOfFirst { it === e }) }

    when {
        entraEnCarpeta && t != null && destino != null -> {
            val l = lista(destino)
            val i = l.indexOfFirst { it === t }
            l[i] = when (t) {
                is Elemento.Carpeta -> t.copy(claves = (t.claves + (e as Elemento.App).clave).distinct())
                is Elemento.App -> Elemento.Carpeta("Carpeta", listOf(t.clave, (e as Elemento.App).clave))
                else -> t
            }
        }
        t != null && destino != null -> {
            val l = lista(destino)
            val i = l.indexOfFirst { it === t }
            l.add(if (modo == Modo.ANTES) i else i + 1, e)
        }
        modo == Modo.FINAL_DOCK -> dk.add(e)
        else -> {
            // Al final de la página que se ve; si está llena, a la siguiente (nueva si hace falta).
            var p = paginaActual.coerceIn(0, pags.lastIndex)
            while (pags[p].sumOf { celdas(it) } + celdas(e) > celdasPorPagina && pags[p].isNotEmpty()) {
                p++
                if (p > pags.lastIndex) pags.add(mutableListOf())
            }
            pags[p].add(e)
        }
    }
    return conPaginas(pags).copy(dock = dk.filter { it !is Elemento.Widget })
}
