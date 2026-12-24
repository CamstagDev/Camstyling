package com.camstagdev.camstyling.temas

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Las partes que el vidrio puede cambiar; cada una se prende o se apaga aparte. */
enum class ParteVidrio(val nombre: String) {
    PANEL("Panel"),
    TARJETAS("Tarjetas y botones del panel"),
    CAJON("Cajón de apps"),
    DOCK("Dock"),
    CARPETAS("Carpetas"),
    ICONOS("Fondo de los íconos del tema"),
}

/**
 * Cómo se ve el vidrio: [intensidad] de 0 (casi transparente, poco
 * desenfoque) a 100 (muy esmerilado) y en qué [partes] se usa.
 */
data class AjustesVidrio(
    val intensidad: Int = POR_DEFECTO,
    val partes: Set<ParteVidrio> = ParteVidrio.entries.toSet(),
) {
    val esElDeSiempre: Boolean get() = this == AjustesVidrio()

    companion object {
        const val POR_DEFECTO = 50
    }
}

/**
 * El efecto "vidrio": sirve con cualquier tema. Las partes elegidas dejan sus
 * imágenes de fondo y quedan como vidrio esmerilado: el color base del tema,
 * semitransparente, con lo de atrás desenfocado y un borde de luz fino. Los
 * colores de la letra, los botones prendidos y los íconos siguen siendo los
 * del tema.
 *
 * El desenfoque de verdad necesita Android 12 o más; antes queda solo el
 * vidrio translúcido. Solo se dibuja mientras se ve el panel o el cajón.
 */
object Vidrio {

    /** Si este teléfono puede desenfocar lo de atrás (Android 12 o más). */
    val puedeDesenfocar: Boolean get() = Build.VERSION.SDK_INT >= 31

    /** Si el vidrio está prendido y se usa en [parte]. */
    fun en(parte: ParteVidrio): Boolean = Temas.vidrio && parte in Temas.ajustesVidrio.partes

    /** Cuánto se desenfoca lo de atrás, en dp, según la intensidad (24 en la de siempre). */
    fun desenfoque(a: AjustesVidrio = Temas.ajustesVidrio): Int = (a.intensidad * 0.48f).roundToInt().coerceIn(4, 48)

    /** El lado más largo, en px, con que se lee el fondo de atrás del cajón (más chico = más desenfocado al estirarlo). */
    fun ladoDelFondo(a: AjustesVidrio = Temas.ajustesVidrio): Int =
        if (puedeDesenfocar) 360 else (72 - a.intensidad * 0.5f).roundToInt().coerceIn(24, 72)

    /**
     * La imagen que el tema tiene de fondo de pantalla ahora: la de la parte del día si usa fondos por hora,
     * si no su fondo de pantalla fijo (`inicio.fondoPantalla`), o null si no trae ninguno.
     */
    fun fondoDePantallaDe(tema: Tema): String? {
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.enUso) return tema.inicio.fondoPantalla
        val parte = FondosDelTema.parteVista ?: FondosDelTema.parteActual(tema)
        return fondos.franjas[parte]?.imagen
    }

    /** [tema] con las partes elegidas en vidrio. */
    fun aplicar(tema: Tema, a: AjustesVidrio): Tema {
        val c = tema.colores
        // Más intensidad: más esmerilado (más lechoso); menos: más transparente.
        val factor = 0.6f + a.intensidad / 125f
        fun vidrio(color: Color, alfa: Float) = color.copy(alpha = minOf(color.alpha, (alfa * factor).coerceAtMost(0.95f)))
        val p = a.partes
        fun <T> si(parte: ParteVidrio, conVidrio: T, sin: T) = if (parte in p) conVidrio else sin
        return tema.copy(
            colores = c.copy(
                fondoPanel = si(ParteVidrio.PANEL, vidrio(c.fondoPanel, 0.42f), c.fondoPanel),
                tarjeta = si(ParteVidrio.TARJETAS, vidrio(c.tarjeta, 0.38f), c.tarjeta),
                tarjetaAlta = si(ParteVidrio.TARJETAS, vidrio(c.tarjetaAlta, 0.48f), c.tarjetaAlta),
                apagado = si(ParteVidrio.TARJETAS, vidrio(c.apagado, 0.62f), c.apagado),
                dock = si(ParteVidrio.DOCK, vidrio(c.tarjeta, 0.30f), c.dock),
                cajon = si(ParteVidrio.CAJON, vidrio(c.cajon, 0.55f), c.cajon),
                carpeta = si(ParteVidrio.CARPETAS, vidrio(c.tarjeta, 0.36f), c.carpeta),
                carpetaAbierta = si(ParteVidrio.CARPETAS, vidrio(c.carpetaAbierta, 0.62f), c.carpetaAbierta),
            ),
            panel = if (ParteVidrio.PANEL in p) {
                tema.panel.copy(imagenFondo = null, desenfoque = maxOf(tema.panel.desenfoque, desenfoque(a)))
            } else tema.panel,
            inicio = tema.inicio.copy(
                fondoDock = si(ParteVidrio.DOCK, null, tema.inicio.fondoDock),
                fondoCajon = si(ParteVidrio.CAJON, null, tema.inicio.fondoCajon),
            ),
            iconos = tema.iconos.copy(fondoCarpeta = si(ParteVidrio.CARPETAS, null, tema.iconos.fondoCarpeta)),
        )
    }
}

/** El borde de luz del vidrio, solo si el vidrio está prendido en [parte]. */
fun Modifier.bordeDeVidrio(forma: Shape, parte: ParteVidrio): Modifier {
    if (!Vidrio.en(parte)) return this
    val claro = (Temas.actual?.colores?.fondo?.luminance() ?: 0f) > 0.5f
    val luz = Color.White.copy(alpha = if (claro) 0.75f else 0.35f)
    val sombra = Color.White.copy(alpha = if (claro) 0.25f else 0.08f)
    return border(1.dp, Brush.verticalGradient(listOf(luz, sombra)), forma)
}
