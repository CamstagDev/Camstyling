package com.camstagdev.camstyling.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.AjustesPanel
import com.camstagdev.camstyling.temas.AnimacionPanel
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.ParteVidrio
import com.camstagdev.camstyling.temas.bordeDeVidrio
import com.camstagdev.camstyling.temas.imagenDelTema
import kotlin.math.roundToInt

/**
 * El panel de Camstyling: baja desde arriba, en el inicio o (con el servicio
 * de accesibilidad) sobre cualquier app. Qué piezas muestra, en qué orden y
 * con qué colores y formas lo decide el tema elegido.
 *
 * Sigue el dedo con [estado]: se puede cerrar arrastrándolo hacia arriba
 * (desde la manija, desde lo oscuro de abajo o cuando el contenido ya no
 * se desplaza más) y volver a bajarlo antes de soltar.
 *
 * Tiene dos paradas, como la cortina de Android: el mini (una fila de
 * botones, el brillo y las últimas notificaciones) y el completo. Entre las
 * dos la tarjeta crece con el dedo y el mini se funde con el completo.
 */
@Composable
fun PanelRapido(estado: EstadoPanel, enSistema: Boolean, alCerrar: () -> Unit) {
    val tema = LocalTema.current
    val col = tema.colores
    val contextoAndroid = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val contexto = ContextoPieza(
        tema, version, refrescar = { version++ }, cerrar = alCerrar, enSistema = enSistema,
        abrirCompleto = { estado.abrir() },
    )
    // Una respuesta a medio escribir no sigue abierta la próxima vez que baje el panel.
    LaunchedEffect(estado.visible) { if (!estado.visible) olvidarRespuesta() }
    val fondo = remember(tema.id, tema.panel.imagenFondo) { imagenDelTema(tema, tema.panel.imagenFondo) }
    val alto = LocalConfiguration.current.screenHeightDp.dp
    val arrastre = rememberDraggableState { estado.arrastrar(it) }
    val anidado = remember(estado) { ArrastreAnidado(estado) }
    // Los ajustes de la persona mandan sobre el tema: si quiere el mini y qué botones lleva.
    val (conMini, botonesMini) = remember(tema.id) {
        val ajustes = AjustesDelPanel(contextoAndroid)
        (ajustes.dosPasos && tema.panel.mini.activo) to (ajustes.interruptoresMini ?: tema.panel.mini.interruptores)
    }
    val medidas = remember(estado) { Medidas(estado) }
    val animacion = tema.panel.animacion
    SideEffect { estado.rebote = animacion == AnimacionPanel.REBOTE }
    // Solo cambia al cruzar de un lado al otro, no en cada cuadro del arrastre.
    // Mientras no se sepa cuánto mide el mini, se arma para medirlo.
    val miniALaVista by remember(estado) { derivedStateOf { estado.mini >= 1f || estado.expansion < 1f } }

    // Tocar fuera del panel lo cierra; arrastrar ahí hacia abajo o hacia arriba lo mueve.
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.35f * estado.avance.value)) }
            .pointerInput(Unit) { detectTapGestures { alCerrar() } }
            .draggable(arrastre, Orientation.Vertical, onDragStopped = { estado.soltar(it) }),
    ) {
        // Esta caja no se mueve: mide dónde empieza la tarjeta.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
                .onGloballyPositioned { medidas.arriba = it.positionInRoot().y },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    // Hasta el mini la tarjeta baja entera (o aparece, según el tema); después se queda y crece.
                    .graphicsLayer {
                        if (medidas.tarjetaMini <= 0f) {
                            translationY = -size.height - medidas.arriba // todavía sin medir: fuera de la pantalla
                            return@graphicsLayer
                        }
                        val bajada = (estado.avance.value * estado.alto - medidas.arriba - medidas.tarjetaMini).coerceAtMost(0f)
                        // De 0 (cerrado) a 1 (ya en el mini).
                        val llegada = (1f + bajada / (medidas.arriba + medidas.tarjetaMini)).coerceIn(0f, 1f)
                        when (animacion) {
                            AnimacionPanel.DESLIZAR, AnimacionPanel.REBOTE -> translationY = bajada
                            AnimacionPanel.DESVANECER -> {
                                translationY = bajada * 0.15f
                                alpha = llegada
                            }
                            AnimacionPanel.ESCALA -> {
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                val e = 0.8f + 0.2f * llegada
                                scaleX = e
                                scaleY = e
                                alpha = llegada
                            }
                        }
                    }
                    .clip(RoundedCornerShape(tema.formas.panel.dp))
                    .background(col.fondoPanel)
                    .bordeDeVidrio(RoundedCornerShape(tema.formas.panel.dp), ParteVidrio.PANEL)
                    // Los toques dentro del panel no lo cierran.
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                if (fondo != null) {
                    Image(fondo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                }
                TarjetaDosPasos(
                    estado = estado,
                    medidas = medidas,
                    completo = {
                        Column(
                            Modifier
                                .graphicsLayer { alpha = estado.expansion }
                                .heightIn(max = alto * 0.85f)
                                .nestedScroll(anidado)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Si el tema trae adorno y no dice dónde, va arriba de todo.
                            val piezas = piezasDelCompleto(tema.panel)
                            piezas.forEach { id -> Piezas.todas[id]?.invoke(contexto) }
                        }
                    },
                    mini = if (conMini && miniALaVista) {
                        {
                            Box(
                                Modifier
                                    .graphicsLayer { alpha = 1f - estado.expansion }
                                    // Tapa al completo: lo que se toque aquí es del mini.
                                    .pointerInput(Unit) { detectTapGestures { } }
                                    .draggable(arrastre, Orientation.Vertical, onDragStopped = { estado.soltar(it) })
                                    .padding(16.dp),
                            ) { ContenidoMini(contexto, botonesMini) }
                        }
                    } else {
                        null
                    },
                    manija = {
                        // La manija: arrastrarla sube o baja el panel con el dedo.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .draggable(arrastre, Orientation.Vertical, onDragStopped = { estado.soltar(it) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(col.textoSuave))
                        }
                    },
                )
            }
        }
    }
}

/** Lo que mide el panel, en px, para saber dónde quedan sus paradas. */
private class Medidas(private val estado: EstadoPanel) {
    private var arribaMedido by mutableFloatStateOf(0f)
    var arriba: Float
        get() = arribaMedido
        set(v) {
            if (v == arribaMedido) return
            arribaMedido = v
            if (tarjetaCompleta > 0f) estado.medir(v, tarjetaCompleta, if (tarjetaMini < tarjetaCompleta) tarjetaMini else 0f)
        }
    var tarjetaCompleta by mutableFloatStateOf(0f)

    /** Lo que mide la tarjeta en el mini, o la completa si no hay mini. */
    var tarjetaMini by mutableFloatStateOf(0f)

    fun avisar(completa: Float, enMini: Float?) {
        // Sin mini a la vista (panel completo) se guarda la última medida del mini.
        val nuevoMini = enMini ?: if (tarjetaMini >= 1f && tarjetaMini < completa) tarjetaMini else completa
        if (completa == tarjetaCompleta && nuevoMini == tarjetaMini) return
        tarjetaCompleta = completa
        tarjetaMini = nuevoMini
        estado.medir(arriba, completa, if (nuevoMini < completa) nuevoMini else 0f)
    }
}

/**
 * La tarjeta del panel: el contenido completo y el mini uno encima del otro,
 * y la manija abajo. Su alto va del mini al completo según
 * [EstadoPanel.expansion]; como solo se lee al acomodar, arrastrar no
 * vuelve a armar el contenido.
 */
@Composable
private fun TarjetaDosPasos(
    estado: EstadoPanel,
    medidas: Medidas,
    completo: @Composable () -> Unit,
    mini: (@Composable () -> Unit)?,
    manija: @Composable () -> Unit,
) {
    Layout(contents = listOf(completo, mini ?: {}, manija)) { (deCompleto, deMini, deManija), restricciones ->
        val libre = restricciones.copy(minHeight = 0)
        val pCompleto = deCompleto.map { it.measure(libre) }
        val pMini = deMini.map { it.measure(libre) }
        val pManija = deManija.map { it.measure(libre) }
        val altoCompleto = pCompleto.maxOfOrNull { it.height } ?: 0
        val altoManija = pManija.maxOfOrNull { it.height } ?: 0
        val altoMini = pMini.maxOfOrNull { it.height }?.coerceAtMost(altoCompleto)
        medidas.avisar((altoCompleto + altoManija).toFloat(), altoMini?.let { (it + altoManija).toFloat() })
        val base = altoMini ?: altoCompleto
        val t = estado.expansion
        val visible = (base + (altoCompleto - base) * t).roundToInt()
        val alto = visible + altoManija
        layout(restricciones.maxWidth, alto) {
            pCompleto.forEach { it.place(0, 0) }
            // Ya en el completo, el mini ni se dibuja ni recibe toques.
            if (t < 1f) pMini.forEach { it.place(0, 0) }
            pManija.forEach { it.place(0, visible) }
        }
    }
}

/**
 * Arrastrar el contenido del panel: primero se desplaza; lo que sobra hacia
 * arriba (ya llegó al final) cierra el panel con el dedo, y si está a medio
 * cerrar, bajar el dedo lo vuelve a abrir antes de desplazar.
 */
private class ArrastreAnidado(private val estado: EstadoPanel) : NestedScrollConnection {
    private val aMedias get() = estado.avance.value < 1f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !aMedias || available.y <= 0f) return Offset.Zero
        estado.arrastrar(available.y)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
        estado.arrastrar(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!aMedias) return Velocity.Zero
        estado.soltar(available.y)
        return available
    }
}

/**
 * Las piezas del panel completo, en el orden del tema. Si el tema trae adorno y no dice dónde, va arriba.
 * Lo "en curso" (las notificaciones fijas, como un pedido o un viaje) y lo que suena nunca entran en
 * "notificaciones": si el mini los muestra y el tema no los nombra, se ponen antes de las notificaciones, para
 * que lo que se vio en el mini no desaparezca al bajar el panel.
 */
internal fun piezasDelCompleto(panel: AjustesPanel): List<String> {
    var piezas = panel.piezas
    if (panel.adorno != null && "adorno" !in piezas) piezas = listOf("adorno") + piezas
    if (panel.mini.enCurso) {
        val faltan = listOf("multimedia", "encurso").filter { it !in piezas }
        val donde = piezas.indexOf("notificaciones").takeIf { it >= 0 } ?: piezas.size
        piezas = piezas.take(donde) + faltan + piezas.drop(donde)
    }
    return piezas
}
