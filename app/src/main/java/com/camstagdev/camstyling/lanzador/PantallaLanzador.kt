@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.camstagdev.camstyling.lanzador

import android.content.Intent
import android.provider.AlarmClock
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.camstagdev.camstyling.panel.EstadoPanel
import com.camstagdev.camstyling.panel.Interruptores
import com.camstagdev.camstyling.panel.PanelRapido
import com.camstagdev.camstyling.panel.ServicioPanel
import com.camstagdev.camstyling.temas.FondosDelTema
import com.camstagdev.camstyling.temas.LadoCalcomania
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.ParteVidrio
import com.camstagdev.camstyling.temas.Temas
import com.camstagdev.camstyling.temas.Vidrio
import com.camstagdev.camstyling.temas.bordeDeVidrio
import com.camstagdev.camstyling.temas.colorTextoInicio
import com.camstagdev.camstyling.temas.formaDeIcono
import com.camstagdev.camstyling.temas.rememberImagenDelTema
import com.camstagdev.camstyling.temas.tipoDeLetra
import com.camstagdev.camstyling.temas.tipoDeLetraReloj
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Dónde está lo que se mantuvo presionado, para saber qué ofrecer en el menú. */
sealed interface Objetivo {
    data class EnPagina(val pagina: Int, val indice: Int) : Objetivo
    data class EnDock(val indice: Int) : Objetivo
    data class EnCajon(val clave: String) : Objetivo
    /** Una app dentro de una carpeta (del inicio, del dock o del cajón). */
    data class EnCarpeta(val carpeta: String, val clave: String) : Objetivo
    /** Una carpeta del cajón. */
    data class CarpetaDelCajon(val carpeta: String) : Objetivo
}

/** Lo que va sobre el fondo de pantalla: hora, páginas, dock y cajón. */
@Composable
fun PantallaLanzador(lanzador: Lanzador) {
    val escritorio = lanzador.escritorio
    val catalogo = lanzador.catalogo
    val alcance = rememberCoroutineScope()
    val paginas = rememberPagerState(pageCount = { escritorio.paginas.size })
    var cajon by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Objetivo?>(null) }
    var carpeta by remember { mutableStateOf<String?>(null) }
    var eligiendoWidget by remember { mutableStateOf(false) }
    var ajustes by remember { mutableStateOf(false) }
    val altoPantalla = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val panel = remember { EstadoPanel(alcance, altoInicial = altoPantalla * 0.6f) }
    var buscar by remember { mutableStateOf(false) }
    val umbral = with(LocalDensity.current) { 80.dp.toPx() }
    val arrastre = remember { Arrastre() }
    val pasoArrastre = with(LocalDensity.current) { 12.dp.toPx() }
    val bordeArrastre = with(LocalDensity.current) { 28.dp.toPx() }
    var anchoPantalla by remember { mutableIntStateOf(0) }

    // Arrastrando hasta un borde un rato, se pasa de página (y al pasar la última, se crea una).
    LaunchedEffect(arrastre.moviendo) {
        var enBorde = 0
        while (arrastre.moviendo) {
            delay(100)
            val x = arrastre.posicion.x
            val lado = when {
                x < bordeArrastre -> -1
                anchoPantalla > 0 && x > anchoPantalla - bordeArrastre -> 1
                else -> 0
            }
            enBorde = if (lado == 0) 0 else enBorde + 1
            if (enBorde >= 6) {
                enBorde = 0
                val destino = paginas.currentPage + lado
                if (destino > lanzador.escritorio.paginas.lastIndex && destino >= 0) lanzador.cambiar(lanzador.escritorio.nuevaPagina())
                if (destino >= 0) { delay(50); paginas.animateScrollToPage(destino.coerceAtMost(lanzador.escritorio.paginas.lastIndex)) }
            }
        }
    }

    // Los fondos por hora: saber qué parte del día se ve, para los colores del texto. Despierta solo al cambiar de parte.
    val temaAhora = LocalTema.current
    LaunchedEffect(temaAhora.inicio.fondosPorHora, lanzador.vecesAlFrente) {
        val fondos = temaAhora.inicio.fondosPorHora
        if (!fondos.activo) {
            FondosDelTema.parteVista = null
            return@LaunchedEffect
        }
        while (true) {
            FondosDelTema.parteVista = FondosDelTema.parteActual(temaAhora)
            val ahora = java.time.LocalTime.now()
            delay(fondos.minutosHastaElCambio(ahora.hour * 60 + ahora.minute) * 60_000L - ahora.second * 1000L + 1000L)
        }
    }

    // Íconos de la barra de estado oscuros sobre lo claro (el cajón rosado, un inicio con letra oscura) y claros sobre lo oscuro.
    val barrasClaras = if (cajon) temaAhora.colores.cajon.luminance() > 0.5f else colorTextoInicio(temaAhora).luminance() < 0.5f
    LaunchedEffect(barrasClaras) {
        val ventana = lanzador.window
        WindowCompat.getInsetsController(ventana, ventana.decorView).apply {
            isAppearanceLightStatusBars = barrasClaras
            isAppearanceLightNavigationBars = barrasClaras
        }
    }

    // Efecto vidrio: con el panel del inicio abierto, el inicio de atrás se desenfoca. El cajón tapa el inicio
    // con su propio fondo de pantalla desenfocado (ver Cajon), así no se ven manchas de los íconos.
    val desenfocar = Vidrio.en(ParteVidrio.PANEL) && Vidrio.puedeDesenfocar && panel.visible && !cajon
    val desenfoqueInicio by animateDpAsState(if (desenfocar) Vidrio.desenfoque().dp else 0.dp, label = "desenfoque")

    // Barra de estado escondida (aparece un rato al deslizar desde arriba).
    LaunchedEffect(escritorio.ocultarBarraEstado) {
        val ventana = lanzador.window
        WindowCompat.getInsetsController(ventana, ventana.decorView).apply {
            if (escritorio.ocultarBarraEstado) {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.statusBars())
            } else {
                show(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    LaunchedEffect(catalogo.cargado) { lanzador.armarSiHaceFalta() }
    // El paquete de íconos del tema (o el elegido aparte en Temas).
    LaunchedEffect(Temas.paqueteEnUso) { catalogo.usarPaquete(Temas.paqueteEnUso) }
    // Los íconos por app que trae el tema (iconos.apps).
    LaunchedEffect(Temas.actual) { catalogo.usarIconosDelTema(Temas.actual) }
    LaunchedEffect(lanzador.vueltasAlInicio) {
        cajon = false; menu = null; carpeta = null; eligiendoWidget = false; ajustes = false; panel.cerrarYa()
        if (paginas.pageCount > 0) paginas.animateScrollToPage(0)
    }

    // Lo que lee el gesto de deslizar sin reiniciarlo.
    val ocupado by rememberUpdatedState(cajon || ajustes)
    val gestoAbajo by rememberUpdatedState(escritorio.gestoAbajo)
    val gestoArriba by rememberUpdatedState(escritorio.gestoArriba)
    val dosDedosAbajo by rememberUpdatedState(escritorio.dosDedosAbajo)
    val dosDedosArriba by rememberUpdatedState(escritorio.dosDedosArriba)
    // Lo marca el gesto de dos dedos para que el de un dedo no haga lo suyo con el mismo deslizamiento.
    var huboDosDedos by remember { mutableStateOf(false) }

    // El inicio nunca se cierra con "atrás".
    BackHandler {}

    fun hacer(accion: Accion, gesto: String) {
        when (accion) {
            Accion.PANEL -> panel.abrir()
            Accion.CAJON -> { buscar = escritorio.tecladoCajon; cajon = true }
            Accion.BUSCAR -> { buscar = true; cajon = true }
            Accion.NOTIFICACIONES -> SistemaDeInicio.bajarNotificaciones(lanzador)
            Accion.AJUSTES_RAPIDOS -> SistemaDeInicio.bajarAjustesRapidos(lanzador)
            Accion.BLOQUEAR -> if (!ServicioPanel.bloquear()) {
                Toast.makeText(lanzador, "Para bloquear con un gesto, prende Camstyling en Ajustes > Accesibilidad.", Toast.LENGTH_LONG).show()
            }
            Accion.LINTERNA -> runCatching { Interruptores.todos["linterna"]?.tocar?.invoke(lanzador) }
            Accion.APP -> {
                val app = lanzador.escritorio.appsDeGestos[gesto]?.let { lanzador.catalogo.buscar(it) }
                if (app != null) lanzador.abrir(app)
                else Toast.makeText(lanzador, "Elige la app de este gesto en los ajustes del inicio (Gestos).", Toast.LENGTH_LONG).show()
            }
            Accion.NADA -> Unit
        }
    }
    val hacerAhora by rememberUpdatedState<(Accion, String) -> Unit> { a, g -> hacer(a, g) }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { anchoPantalla = it.width }
            .seguirArrastre(arrastre, pasoArrastre) { punto ->
                val o = arrastre.origen ?: return@seguirArrastre
                val (destino, modo) = arrastre.destino(punto, paginas.currentPage) ?: return@seguirArrastre
                lanzador.cambiar(lanzador.escritorio.soltar(o, destino, modo, paginas.currentPage))
            }
            // Deslizar con dos dedos: solo mira (no consume), así el resto de gestos sigue igual.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    huboDosDedos = false
                    var inicio: Float? = null
                    var fin = 0f
                    do {
                        val evento = awaitPointerEvent(PointerEventPass.Initial)
                        val dedos = evento.changes.filter { it.pressed }
                        if (dedos.size >= 2) {
                            huboDosDedos = true
                            val y = dedos.map { it.position.y }.average().toFloat()
                            if (inicio == null) inicio = y
                            fin = y
                        }
                    } while (evento.changes.any { it.pressed })
                    val desde = inicio
                    if (huboDosDedos && desde != null && !ocupado && !panel.visible) {
                        val d = fin - desde
                        if (d > umbral) hacerAhora(dosDedosAbajo, "dosDedosAbajo")
                        else if (d < -umbral) hacerAhora(dosDedosArriba, "dosDedosArriba")
                    }
                }
            }
            // Sin claves que cambien a mitad del gesto: si se reiniciara, el panel dejaría de seguir el dedo.
            .pointerInput(panel) {
                var recorrido = 0f
                var siguiendo = false
                val velocidad = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { recorrido = 0f; siguiendo = false; velocidad.resetTracking() },
                    onVerticalDrag = { cambio, paso ->
                        velocidad.addPosition(cambio.uptimeMillis, cambio.position)
                        recorrido += paso
                        // Con dos dedos manda el otro gesto: si el panel ya había empezado a bajar, se recoge.
                        if (huboDosDedos) {
                            if (siguiendo) panel.cerrarYa()
                            siguiendo = false
                            return@detectVerticalDragGestures
                        }
                        // Hacia abajo, si el gesto es "Panel", el panel baja con el dedo.
                        if (!siguiendo && recorrido > 0f && !ocupado && !panel.visible && gestoAbajo == Accion.PANEL) siguiendo = true
                        if (siguiendo) panel.arrastrar(paso)
                    },
                    onDragEnd = {
                        if (siguiendo) {
                            panel.soltar(velocidad.calculateVelocity().y)
                        } else if (!ocupado && !panel.visible && !huboDosDedos) {
                            // Con el cajón, el panel o los ajustes abiertos, los gestos del inicio no hacen nada.
                            if (recorrido < -umbral) hacerAhora(gestoArriba, "gestoArriba")
                            else if (recorrido > umbral) hacerAhora(gestoAbajo, "gestoAbajo")
                        }
                        siguiendo = false
                    },
                    onDragCancel = {
                        if (siguiendo) panel.soltar(0f)
                        siguiendo = false
                    },
                )
            },
    ) {
        Column(
            Modifier.fillMaxSize()
                .then(if (desenfoqueInicio > 0.dp) Modifier.blur(desenfoqueInicio) else Modifier)
                .margenesDeInicio(escritorio.margen.dp),
        ) {
            if (escritorio.mostrarReloj) RelojConCalcomania() else Spacer(Modifier.height(16.dp))
            if (escritorio.vistazo) DeUnVistazo(lanzador, conFecha = !escritorio.mostrarReloj)
            HorizontalPager(state = paginas, modifier = Modifier.weight(1f).fillMaxWidth()) { numero ->
                Pagina(
                    lanzador = lanzador,
                    numero = numero,
                    arrastre = arrastre.takeIf { !escritorio.bloqueado },
                    alMantenerFondo = { ajustes = true },
                    alDobleToque = { hacer(escritorio.dobleToque, "dobleToque") },
                    alMantener = { if (!escritorio.bloqueado) menu = it },
                    alAbrirCarpeta = { carpeta = it },
                )
            }
            if (escritorio.paginas.size > 1 && escritorio.mostrarIndicador) Indicador(escritorio.paginas.size, paginas.currentPage)
            Dock(
                lanzador,
                arrastre = arrastre.takeIf { !escritorio.bloqueado },
                alMantener = { if (!escritorio.bloqueado) menu = it },
                alAbrirCarpeta = { carpeta = it },
            )
        }

        // Lo que se arrastra, bajo el dedo.
        if (arrastre.moviendo) {
            val lado = escritorio.tamanoIcono.dp
            val medio = with(LocalDensity.current) { (lado / 2).toPx() }
            Box(
                Modifier
                    .offset { IntOffset((arrastre.posicion.x - medio).roundToInt(), (arrastre.posicion.y - medio * 2).roundToInt()) }
                    .size(lado),
            ) {
                when (val e = arrastre.elemento) {
                    is Elemento.App -> catalogo.buscar(e.clave)?.let { Image(it.icono, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                    is Elemento.Carpeta -> Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(percent = LocalTema.current.formas.carpeta))
                            .background(e.color?.let { Color(it) } ?: LocalTema.current.colores.carpeta),
                    )
                    else -> Unit
                }
            }
        }

        AnimatedVisibility(cajon, enter = slideInVertically { it / 3 } + fadeIn(), exit = slideOutVertically { it / 3 } + fadeOut()) {
            BackHandler { cajon = false }
            Cajon(lanzador, conTeclado = buscar, alCerrar = { cajon = false }, alMantener = { menu = it }, alAbrirCarpeta = { carpeta = it })
        }
        if (panel.visible) {
            BackHandler { panel.cerrar() }
            PanelRapido(panel, enSistema = false, alCerrar = { panel.cerrar() })
        }
    }

    menu?.let { objetivo ->
        MenuDeApp(lanzador, objetivo, alCerrar = { menu = null }, alAbierto = { cajon = false })
    }
    carpeta?.let { id ->
        val e = escritorio.carpeta(id)
        if (e == null) LaunchedEffect(Unit) { carpeta = null }
        else DialogoCarpeta(lanzador, e, alCerrar = { carpeta = null }, alMantener = { menu = it })
    }
    if (ajustes) {
        BackHandler { ajustes = false }
        AjustesDelInicio(
            lanzador,
            paginaActual = paginas.currentPage,
            alCerrar = { ajustes = false },
            alAgregarWidget = { ajustes = false; eligiendoWidget = true },
        )
    }
    if (eligiendoWidget) {
        SelectorDeWidget(lanzador.widgets, alElegir = { eligiendoWidget = false; lanzador.agregarWidget(it) }, alCerrar = { eligiendoWidget = false })
    }
    lanzador.widgetMantenido?.let { id -> DialogoQuitarWidget(lanzador, id, alCerrar = { lanzador.widgetMantenido = null }) }

    // Para que "inicio" desde una página lejana vuelva sin saltos raros.
    LaunchedEffect(escritorio.paginas.size) {
        if (paginas.currentPage > escritorio.paginas.lastIndex) alcance.launch { paginas.scrollToPage(escritorio.paginas.lastIndex) }
    }
}

/**
 * Márgenes para la barra de estado, la cámara y la barra de gestos, más los
 * bordes donde Android escucha el gesto "atrás". En el Motorola edge 50 y 60
 * la pantalla es curva a los costados: así ningún ícono queda en la curva ni
 * choca con el gesto de atrás.
 */
@Composable
fun Modifier.margenesDeInicio(extra: Dp = 4.dp): Modifier = this
    .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.systemGestures.only(WindowInsetsSides.Horizontal)))
    .padding(horizontal = extra)

/** El reloj y, si el tema trae una, su calcomanía arriba, abajo o a un lado. */
@Composable
private fun RelojConCalcomania() {
    val tema = LocalTema.current
    val inicio = tema.inicio
    val imagen = rememberImagenDelTema(tema, inicio.calcomania, maximo = 720)
    if (imagen == null) {
        Reloj()
        return
    }
    val calcomania = @Composable {
        Image(
            imagen, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.sizeIn(maxWidth = inicio.tamanoCalcomania.dp, maxHeight = inicio.tamanoCalcomania.dp),
        )
    }
    when (inicio.ladoCalcomania) {
        LadoCalcomania.ARRIBA, LadoCalcomania.ABAJO -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (inicio.ladoCalcomania == LadoCalcomania.ARRIBA) Box(Modifier.padding(top = 16.dp)) { calcomania() }
            Reloj(arriba = if (inicio.ladoCalcomania == LadoCalcomania.ARRIBA) 4.dp else 24.dp)
            if (inicio.ladoCalcomania == LadoCalcomania.ABAJO) Box(Modifier.padding(bottom = 12.dp)) { calcomania() }
        }
        LadoCalcomania.IZQUIERDA, LadoCalcomania.DERECHA -> Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (inicio.ladoCalcomania == LadoCalcomania.IZQUIERDA) calcomania()
            Box(Modifier.wrapContentWidth()) { Reloj(anchoCompleto = false) }
            if (inicio.ladoCalcomania == LadoCalcomania.DERECHA) calcomania()
        }
    }
}

/** Hora y fecha. TextClock se actualiza solo una vez por minuto, sin trabajo extra. */
@Composable
private fun Reloj(arriba: Dp = 24.dp, anchoCompleto: Boolean = true) {
    val tema = LocalTema.current
    val reloj = tema.reloj
    // Una parte del día con su propio color (la noche, con fondo oscuro) manda sobre los del reloj.
    val dePorHora = FondosDelTema.colorTextoAhora(tema)
    val colorHora = (dePorHora ?: reloj.color ?: tema.colores.textoInicio).toArgb()
    val colorFecha = (dePorHora ?: reloj.colorFecha ?: reloj.color ?: tema.colores.textoInicio).toArgb()
    val sombra = if (tema.inicio.sombraTexto) 0x66000000 else 0
    val tamano = tema.inicio.tamanoReloj.toFloat()
    val letraHora = remember(tema) { tipoDeLetraReloj(tema) }
    val letra = remember(tema) { tipoDeLetra(tema) }
    // Centrado igual que "De un vistazo": la vista de Android va en una caja de todo el ancho.
    Box(if (anchoCompleto) Modifier.fillMaxWidth() else Modifier, contentAlignment = Alignment.TopCenter) {
        AndroidView(
            update = { v ->
                val grupo = v as LinearLayout
                (0 until grupo.childCount).map { grupo.getChildAt(it) as TextClock }.forEachIndexed { i, t ->
                    t.setTextColor(if (i == 0) colorHora else colorFecha)
                    t.typeface = if (i == 0) letraHora else letra
                    t.setShadowLayer(if (i == 0) 8f else 6f, 0f, if (i == 0) 2f else 1f, sombra)
                    t.setAllCaps(reloj.mayusculas)
                    if (i == 0) {
                        t.textSize = tamano
                        t.format12Hour = reloj.formatoHora
                        t.format24Hour = reloj.formatoHora24
                    } else {
                        t.textSize = reloj.tamanoFecha.toFloat()
                        t.format12Hour = reloj.formatoFecha
                        t.format24Hour = reloj.formatoFecha
                        t.visibility = if (reloj.mostrarFecha) android.view.View.VISIBLE else android.view.View.GONE
                    }
                }
            },
            factory = { ctx ->
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    addView(TextClock(ctx).apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        textSize = 64f
                        setTextColor(colorHora)
                        format12Hour = "h:mm"
                        format24Hour = "H:mm"
                        setShadowLayer(8f, 0f, 2f, 0x66000000)
                    })
                    addView(TextClock(ctx).apply {
                        gravity = Gravity.CENTER_HORIZONTAL
                        textSize = 16f
                        setTextColor(colorHora)
                        format12Hour = "EEEE d 'de' MMMM"
                        format24Hour = "EEEE d 'de' MMMM"
                        setShadowLayer(6f, 0f, 1f, 0x66000000)
                    })
                    setOnClickListener {
                        runCatching { ctx.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            },
            modifier = Modifier.padding(top = arriba, bottom = 16.dp),
        )
    }
}

/** Una fila de la cuadrícula: celdas (apps y carpetas) o un widget de todo el ancho. */
private sealed interface Fila {
    data class Celdas(val elementos: List<IndexedValue<Elemento>>) : Fila
    data class DeWidget(val indice: Int, val widget: Elemento.Widget) : Fila
}

/** Reparte los elementos de una página en filas de [columnas]. */
private fun filasDe(elementos: List<Elemento>, columnas: Int): List<Fila> {
    val filas = mutableListOf<Fila>()
    var actual = mutableListOf<IndexedValue<Elemento>>()
    elementos.forEachIndexed { i, e ->
        if (e is Elemento.Widget) {
            if (actual.isNotEmpty()) { filas += Fila.Celdas(actual); actual = mutableListOf() }
            filas += Fila.DeWidget(i, e)
        } else {
            actual += IndexedValue(i, e)
            if (actual.size == columnas) { filas += Fila.Celdas(actual); actual = mutableListOf() }
        }
    }
    if (actual.isNotEmpty()) filas += Fila.Celdas(actual)
    return filas
}

/** Una página: una cuadrícula de columnas x filas que llena el alto disponible. */
@Composable
private fun Pagina(
    lanzador: Lanzador,
    numero: Int,
    arrastre: Arrastre?,
    alMantenerFondo: () -> Unit,
    alDobleToque: () -> Unit,
    alMantener: (Objetivo) -> Unit,
    alAbrirCarpeta: (String) -> Unit,
) {
    val escritorio = lanzador.escritorio
    val catalogo = lanzador.catalogo
    val elementos = escritorio.paginas.getOrNull(numero).orEmpty()
    val hapticos = LocalHapticFeedback.current
    // Las celdas de esta página se vuelven a anotar al dibujarse.
    DisposableEffect(numero, elementos.size) {
        onDispose { arrastre?.celdas?.keys?.removeAll { it is Lugar.Pag && it.pagina == numero } }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val celda = maxHeight / escritorio.filas
        // Detrás de todo: mantener presionado un espacio vacío abre los ajustes; doble toque, su gesto.
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onLongPress = { alMantenerFondo() }, onDoubleTap = { alDobleToque() })
            },
        )
        Column(Modifier.fillMaxWidth()) {
            filasDe(elementos, escritorio.columnas).forEach { fila ->
                when (fila) {
                    is Fila.DeWidget -> VistaDeWidget(
                        lanzador, fila.widget,
                        Modifier.fillMaxWidth().height(celda * fila.widget.filas.coerceAtMost(escritorio.filas)).onGloballyPositioned {
                            arrastre?.celdas?.set(Lugar.Pag(numero, fila.indice), it.boundsInRoot())
                        },
                    )
                    is Fila.Celdas -> Row(Modifier.fillMaxWidth().height(celda), verticalAlignment = Alignment.CenterVertically) {
                        fila.elementos.forEach { (i, e) ->
                            val lugar = Lugar.Pag(numero, i)
                            val arrastrado = arrastre?.moviendo == true && arrastre.origen == lugar
                            Box(
                                Modifier.weight(1f).alpha(if (arrastrado) 0.3f else 1f).onGloballyPositioned {
                                    arrastre?.celdas?.set(lugar, it.boundsInRoot())
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                when (e) {
                                    is Elemento.App -> catalogo.buscar(e.clave)?.takeIf { e.clave !in escritorio.ocultas }?.let { app ->
                                        val alTocar = { lanzador.abrir(app) }
                                        val alMantenerla = { alMantener(Objetivo.EnPagina(numero, i)) }
                                        IconoApp(
                                            app, escritorio,
                                            alTocar = alTocar,
                                            alMantener = alMantenerla,
                                            gestos = Modifier.gestosDeCelda(lugar to e, hapticos, alTocar, alMantenerla, arrastre, lugar, e),
                                        )
                                    }
                                    is Elemento.Carpeta -> {
                                        val alTocar = { alAbrirCarpeta(e.id) }
                                        val alMantenerla = { alMantener(Objetivo.EnPagina(numero, i)) }
                                        IconoCarpeta(
                                            lanzador, e, escritorio,
                                            alTocar = alTocar,
                                            alMantener = alMantenerla,
                                            gestos = Modifier.gestosDeCelda(lugar to e, hapticos, alTocar, alMantenerla, arrastre, lugar, e),
                                        )
                                    }
                                    is Elemento.Widget -> Unit
                                }
                            }
                        }
                        repeat(escritorio.columnas - fila.elementos.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (elementos.isEmpty() && numero == 0 && catalogo.cargado) {
            Text(
                "Desliza hacia arriba para ver tus apps.\nMantén presionada una para agregarla aquí.\n" +
                    "Mantén presionado un espacio vacío para los ajustes y los widgets.",
                color = colorTextoInicio(LocalTema.current).copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        }
    }
}

@Composable
private fun VistaDeWidget(lanzador: Lanzador, e: Elemento.Widget, modifier: Modifier) {
    val info = remember(e.id) { lanzador.widgets.info(e.id) }
    if (info == null) {
        Box(modifier.padding(8.dp).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.35f))
            .combinedClickable(onClick = {}, onLongClick = { lanzador.widgetMantenido = e.id })) {
            Text("Widget no disponible", color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        return
    }
    AndroidView(
        factory = { ctx -> lanzador.widgets.host.createView(ctx, e.id, info) },
        modifier = modifier.padding(4.dp),
    )
}

@Composable
fun IconoApp(
    app: AppDeInicio,
    escritorio: Escritorio,
    alTocar: () -> Unit,
    alMantener: () -> Unit,
    colorTexto: Color? = null,
    /** Si se da, reemplaza al toque y al mantener de siempre (para arrastrar). */
    gestos: Modifier? = null,
) {
    val tema = LocalTema.current
    val forma = remember(tema.iconos.forma) { formaDeIcono(tema.iconos.forma) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(gestos ?: Modifier.combinedClickable(onClick = alTocar, onLongClick = alMantener))
            .padding(vertical = 10.dp, horizontal = 2.dp),
    ) {
        Box {
            FondoDeIcono(app, escritorio.tamanoIcono.dp, forma) { lado ->
                Image(
                    app.icono, contentDescription = app.etiqueta,
                    modifier = Modifier.size(lado).let { m -> if (forma != null && lado == escritorio.tamanoIcono.dp) m.clip(forma) else m },
                )
            }
            if (escritorio.puntos) Punto(Puntos.cuentas[app.paquete] ?: 0, escritorio, Modifier.align(Alignment.TopEnd))
        }
        if (escritorio.conNombres) {
            Text(
                app.etiqueta,
                color = colorTexto ?: colorTextoInicio(tema),
                fontSize = escritorio.tamanoLetra.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/**
 * Los íconos del tema que van sin fondo llevan detrás el fondo de íconos del tema (iconos.fondoIcono) o,
 * con el vidrio, un fondo de vidrio esmerilado; el ícono va un poco más chico, adentro. Los demás, igual que siempre.
 */
@Composable
private fun FondoDeIcono(app: AppDeInicio, lado: Dp, forma: Shape?, icono: @Composable (Dp) -> Unit) {
    val tema = LocalTema.current
    val ruta = tema.iconos.fondoIcono
    val color = tema.colores.fondoIcono
    // Sin imagen ni color de fondo, los íconos del tema traen el suyo: se ven tal cual.
    val conFondo = app.delTema && (ruta != null || color != null)
    val vidrio = conFondo && Vidrio.en(ParteVidrio.ICONOS)
    val imagen = rememberImagenDelTema(tema, ruta.takeIf { conFondo && !vidrio }, maximo = 256)
    if (!conFondo) {
        icono(lado)
        return
    }
    val figura = forma ?: CircleShape
    val fondo = when {
        vidrio -> Modifier.clip(figura).background(tema.colores.tarjeta.copy(alpha = 0.38f)).bordeDeVidrio(figura, ParteVidrio.ICONOS)
        imagen != null -> Modifier.paint(BitmapPainter(imagen), contentScale = ContentScale.Fit)
        // Falta la imagen (o el tema solo trae el color): una figura del color del tema.
        else -> Modifier.clip(figura).background(color ?: tema.colores.tarjeta)
    }
    Box(Modifier.size(lado).then(fondo), contentAlignment = Alignment.Center) { icono(lado * 0.8f) }
}

/** El punto de notificación: con el número (hasta 99+) o solo el punto. Colores del tema. */
@Composable
private fun Punto(cuantas: Int, escritorio: Escritorio, modifier: Modifier) {
    if (cuantas <= 0) return
    val tema = LocalTema.current
    val conNumero = escritorio.numeroEnPunto
    val lado = (escritorio.tamanoIcono * if (conNumero) 0.36f else 0.22f).dp
    Box(
        modifier.offset(x = lado / 4, y = -lado / 4).height(lado).widthIn(min = lado).clip(CircleShape).background(tema.colores.punto)
            .padding(horizontal = if (conNumero && cuantas > 9) 4.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (conNumero) {
            Text(
                if (cuantas > 99) "99+" else "$cuantas",
                color = tema.colores.sobrePunto,
                fontSize = (escritorio.tamanoIcono * 0.2f).sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * Una carpeta: su ícono propio, o hasta cuatro íconos chiquitos en un
 * cuadro. El fondo es su color o el del tema ("carpeta"), y la esquina, la
 * del tema (formas.carpeta).
 */
@Composable
fun IconoCarpeta(
    lanzador: Lanzador,
    carpeta: Elemento.Carpeta,
    escritorio: Escritorio,
    alTocar: () -> Unit,
    alMantener: () -> Unit,
    colorTexto: Color? = null,
    gestos: Modifier? = null,
) {
    val tema = LocalTema.current
    val apps = carpeta.claves.filter { it !in escritorio.ocultas }.mapNotNull { lanzador.catalogo.buscar(it) }.take(4)
    val propio = iconoDeCarpeta(lanzador, carpeta.id)
    val fondoCarpeta = rememberImagenDelTema(LocalTema.current, LocalTema.current.iconos.fondoCarpeta, maximo = 256)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(gestos ?: Modifier.combinedClickable(onClick = alTocar, onLongClick = alMantener))
            .padding(vertical = 10.dp, horizontal = 2.dp),
    ) {
        val lado = escritorio.tamanoIcono.dp
        Box {
            if (propio != null) {
                Image(propio, contentDescription = carpeta.nombre, modifier = Modifier.size(lado).clip(RoundedCornerShape(percent = tema.formas.carpeta)))
            } else {
                // Una cuadrícula fija de 2 x 2 que llena el cuadro (así entran las cuatro en cualquier tamaño).
                Column(
                    Modifier.size(lado).clip(RoundedCornerShape(percent = tema.formas.carpeta))
                        .background(carpeta.color?.let { Color(it) } ?: tema.colores.carpeta)
                        .then(fondoCarpeta?.let { Modifier.paint(BitmapPainter(it), contentScale = ContentScale.Crop) } ?: Modifier)
                        .padding(lado / 10),
                ) {
                    repeat(2) { fila ->
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            repeat(2) { col ->
                                Box(Modifier.weight(1f).fillMaxSize().padding(lado / 40), contentAlignment = Alignment.Center) {
                                    apps.getOrNull(fila * 2 + col)?.let { Image(it.icono, contentDescription = null, modifier = Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    }
                }
            }
            if (escritorio.puntos) {
                val total = carpeta.claves.filter { it !in escritorio.ocultas }
                    .sumOf { k -> lanzador.catalogo.buscar(k)?.let { Puntos.cuentas[it.paquete] } ?: 0 }
                Punto(total, escritorio, Modifier.align(Alignment.TopEnd))
            }
        }
        if (escritorio.conNombres) {
            Text(
                carpeta.nombre, color = colorTexto ?: colorTextoInicio(tema), fontSize = escritorio.tamanoLetra.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** El ícono propio de una carpeta, si tiene (se vuelve a leer cuando cambia alguno). */
@Composable
fun iconoDeCarpeta(lanzador: Lanzador, id: String): androidx.compose.ui.graphics.ImageBitmap? {
    val version = Personalizados.cambios
    return remember(id, version) {
        Personalizados(lanzador).leerIcono(Personalizados.deCarpeta(id), 192)?.asImageBitmap()
    }
}

@Composable
private fun Indicador(total: Int, actual: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
        repeat(total) { i ->
            Box(
                Modifier.padding(horizontal = 3.dp).size(if (i == actual) 8.dp else 6.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = if (i == actual) 0.95f else 0.45f)),
            )
        }
    }
}

@Composable
private fun Dock(lanzador: Lanzador, arrastre: Arrastre?, alMantener: (Objetivo) -> Unit, alAbrirCarpeta: (String) -> Unit) {
    val escritorio = lanzador.escritorio
    val hapticos = LocalHapticFeedback.current
    val imagenDock = rememberImagenDelTema(LocalTema.current, LocalTema.current.inicio.fondoDock, maximo = 1440)
    DisposableEffect(escritorio.dock.size) {
        onDispose { arrastre?.celdas?.keys?.removeAll { it is Lugar.Dock } }
    }
    val elementos = escritorio.dock.take(escritorio.tamanoDock).withIndex().filter { (_, e) ->
        when (e) {
            is Elemento.App -> e.clave !in escritorio.ocultas && lanzador.catalogo.buscar(e.clave) != null
            is Elemento.Carpeta -> e.claves.any { it !in escritorio.ocultas }
            is Elemento.Widget -> false
        }
    }
    if (elementos.isEmpty()) {
        // Vacío: un lugar donde soltar mientras se arrastra.
        Spacer(
            Modifier.fillMaxWidth().height(if (arrastre?.moviendo == true) escritorio.tamanoIcono.dp + 24.dp else 16.dp)
                .onGloballyPositioned { arrastre?.zonaDock = it.boundsInRoot() },
        )
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { arrastre?.zonaDock = it.boundsInRoot() }
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(LocalTema.current.formas.dock.dp))
            .background(if (escritorio.fondoDock) LocalTema.current.colores.dock else Color.Transparent)
            .then(if (escritorio.fondoDock) Modifier.bordeDeVidrio(RoundedCornerShape(LocalTema.current.formas.dock.dp), ParteVidrio.DOCK) else Modifier)
            .then(
                imagenDock?.takeIf { escritorio.fondoDock }
                    ?.let { Modifier.paint(BitmapPainter(it), contentScale = ContentScale.Crop) } ?: Modifier,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sinNombres = escritorio.copy(nombresInicio = false)
        elementos.forEach { (i, e) ->
            val lugar = Lugar.Dock(i)
            val arrastrado = arrastre?.moviendo == true && arrastre.origen == lugar
            Box(Modifier.weight(1f).alpha(if (arrastrado) 0.3f else 1f).onGloballyPositioned { arrastre?.celdas?.set(lugar, it.boundsInRoot()) }) {
                when (e) {
                    is Elemento.App -> lanzador.catalogo.buscar(e.clave)?.let { app ->
                        val alTocar = { lanzador.abrir(app) }
                        val alMantenerla = { alMantener(Objetivo.EnDock(i)) }
                        IconoApp(
                            app, sinNombres, alTocar = alTocar, alMantener = alMantenerla,
                            gestos = Modifier.gestosDeCelda(lugar to e, hapticos, alTocar, alMantenerla, arrastre, lugar, e),
                        )
                    }
                    is Elemento.Carpeta -> {
                        val alTocar = { alAbrirCarpeta(e.id) }
                        val alMantenerla = { alMantener(Objetivo.EnDock(i)) }
                        IconoCarpeta(
                            lanzador, e, sinNombres, alTocar = alTocar, alMantener = alMantenerla,
                            gestos = Modifier.gestosDeCelda(lugar to e, hapticos, alTocar, alMantenerla, arrastre, lugar, e),
                        )
                    }
                    is Elemento.Widget -> Unit
                }
            }
        }
    }
}
