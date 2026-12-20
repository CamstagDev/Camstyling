package com.camstagdev.camstyling.temas

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * El efecto "vidrio": sirve con cualquier tema. Los contenedores (el panel,
 * sus tarjetas, el cajón, el dock y las carpetas) dejan sus imágenes de fondo
 * y quedan como vidrio esmerilado: el color base del tema, semitransparente,
 * con lo de atrás desenfocado y un borde de luz fino. Los colores de la letra,
 * los botones prendidos y los íconos siguen siendo los del tema.
 *
 * El desenfoque de verdad necesita Android 12 o más; antes queda solo el
 * vidrio translúcido. Solo se dibuja mientras se ve el panel o el cajón.
 */
object Vidrio {

    /** Cuánto se desenfoca lo de atrás, en dp. */
    const val DESENFOQUE = 24

    /** Si este teléfono puede desenfocar lo de atrás (Android 12 o más). */
    val puedeDesenfocar: Boolean get() = Build.VERSION.SDK_INT >= 31

    /** El lado más largo, en px, con que se lee el fondo de atrás del cajón: chiquito, para que al estirarlo quede desenfocado. */
    const val LADO_DEL_FONDO = 48

    /** La imagen que el tema tiene puesta de fondo de pantalla ahora (fondos por hora), o null si no la pone él. */
    fun fondoDePantallaDe(tema: Tema): String? {
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.enUso) return null
        val parte = FondosDelTema.parteVista ?: FondosDelTema.parteActual(tema)
        return fondos.franjas[parte]?.imagen
    }

    /** [tema] con los contenedores en vidrio. */
    fun aplicar(tema: Tema): Tema {
        val c = tema.colores
        fun vidrio(color: Color, alfa: Float) = color.copy(alpha = minOf(color.alpha, alfa))
        return tema.copy(
            colores = c.copy(
                fondoPanel = vidrio(c.fondoPanel, 0.42f),
                tarjeta = vidrio(c.tarjeta, 0.38f),
                tarjetaAlta = vidrio(c.tarjetaAlta, 0.48f),
                apagado = vidrio(c.apagado, 0.45f),
                dock = vidrio(c.tarjeta, 0.30f),
                cajon = vidrio(c.cajon, 0.55f),
                carpeta = vidrio(c.tarjeta, 0.36f),
                carpetaAbierta = vidrio(c.carpetaAbierta, 0.62f),
            ),
            panel = tema.panel.copy(imagenFondo = null, desenfoque = maxOf(tema.panel.desenfoque, DESENFOQUE)),
            inicio = tema.inicio.copy(fondoDock = null, fondoCajon = null),
            iconos = tema.iconos.copy(fondoCarpeta = null),
        )
    }
}

/** El borde de luz del vidrio, solo con el efecto prendido. */
fun Modifier.bordeDeVidrio(forma: Shape): Modifier {
    if (!Temas.vidrio) return this
    val claro = (Temas.actual?.colores?.fondo?.luminance() ?: 0f) > 0.5f
    val luz = Color.White.copy(alpha = if (claro) 0.75f else 0.35f)
    val sombra = Color.White.copy(alpha = if (claro) 0.25f else 0.08f)
    return border(1.dp, Brush.verticalGradient(listOf(luz, sombra)), forma)
}
