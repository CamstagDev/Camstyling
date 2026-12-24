package com.camstagdev.camstyling.lanzador

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.ParteVidrio
import com.camstagdev.camstyling.temas.Vidrio
import com.camstagdev.camstyling.temas.rememberImagenDelTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Todas las apps por nombre, con buscador. Se abre deslizando hacia arriba. */
@Composable
fun Cajon(lanzador: Lanzador, conTeclado: Boolean, alCerrar: () -> Unit, alMantener: (Objetivo) -> Unit, alAbrirCarpeta: (String) -> Unit) {
    val escritorio = lanzador.escritorio
    val catalogo = lanzador.catalogo
    var busqueda by remember { mutableStateOf("") }
    val umbral = with(LocalDensity.current) { 80.dp.toPx() }

    val foco = remember { FocusRequester() }
    LaunchedEffect(conTeclado) { if (conTeclado) runCatching { foco.requestFocus() } }

    val texto = sinAcentos(busqueda.trim())
    // Lo que no son apps: cuentas y conversiones, ajustes y contactos (los contactos, sin trabar el teclado).
    val contexto = LocalContext.current
    val contactos by produceState(emptyList<Resultado>(), busqueda, escritorio.buscarContactos) {
        value = emptyList()
        if (!escritorio.buscarContactos || busqueda.isBlank()) return@produceState
        delay(250)
        value = withContext(Dispatchers.IO) { Busqueda.contactos(contexto, busqueda) }
    }
    val otros = if (busqueda.isBlank()) emptyList() else buildList {
        if (escritorio.calculadora) Busqueda.calculo(busqueda)?.let { add(it) }
        addAll(contactos)
        if (escritorio.buscarAjustes) addAll(Busqueda.ajustes(busqueda))
    }
    val usos = lanzador.usos
    // Sin buscar, las apps de las carpetas del cajón van dentro de su carpeta; buscando, salen todas.
    val enCarpetas = if (texto.isEmpty()) escritorio.carpetasCajon.flatMap { it.claves }.toSet() else emptySet()
    val carpetas = escritorio.carpetasCajon
        .filter { c -> c.claves.any { it !in escritorio.ocultas } && (texto.isEmpty() || sinAcentos(c.nombre).contains(texto, ignoreCase = true)) }
        .sortedBy { it.nombre.lowercase() }
    val visibles = catalogo.apps.filter { app ->
        app.clave !in escritorio.ocultas && app.clave !in enCarpetas &&
            (texto.isEmpty() || sinAcentos(app.etiqueta).contains(texto, ignoreCase = true))
    }.let { lista ->
        if (escritorio.ordenCajon == OrdenCajon.USO) lista.sortedByDescending { usos[it.clave] ?: 0 } else lista
    }
    val comoSeVe = escritorio.copy(nombresInicio = escritorio.nombresCajon)

    fun abrir(app: AppDeInicio) {
        lanzador.abrir(app)
        alCerrar()
    }

    val tema = LocalTema.current
    // El cajón tiene su propio fondo (color "cajon"): los nombres usan siempre "textoInicio", no el color
    // de la parte del día, que es para el fondo de pantalla (claro de noche no se leería sobre un cajón claro).
    val textoCajon = tema.colores.textoInicio
    val imagen = rememberImagenDelTema(tema, tema.inicio.fondoCajon)
    // Con el vidrio, el cajón pone debajo el fondo de pantalla del tema desenfocado (Android 12 o más: desenfoque de
    // verdad; antes, leído chiquito y estirado). Si el tema no trae fondo, queda su color casi opaco
    // (sin dejar ver el inicio por debajo).
    val enVidrio = Vidrio.en(ParteVidrio.CAJON)
    val fondoVidrio = if (enVidrio) Vidrio.fondoDePantallaDe(tema) else null
    val imagenVidrio = rememberImagenDelTema(tema, fondoVidrio, maximo = Vidrio.ladoDelFondo())
    Box(Modifier.fillMaxSize()) {
        if (imagenVidrio != null) {
            Image(
                imagenVidrio, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().then(if (Vidrio.puedeDesenfocar) Modifier.blur(Vidrio.desenfoque().dp * 1.5f) else Modifier),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .background(if (enVidrio && imagenVidrio == null) tema.colores.cajon.copy(alpha = 0.96f) else tema.colores.cajon)
                .then(imagen?.let { Modifier.paint(BitmapPainter(it), contentScale = ContentScale.Crop) } ?: Modifier)
                .margenesDeInicio(),
        ) {
            // La manija: deslizarla hacia abajo cierra el cajón.
            Box(
                Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit) {
                    var recorrido = 0f
                    detectVerticalDragGestures(
                        onDragStart = { recorrido = 0f },
                        onVerticalDrag = { _, paso -> recorrido += paso },
                        onDragEnd = { if (recorrido > umbral) alCerrar() },
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
            }
            OutlinedTextField(
                busqueda, { busqueda = it },
                placeholder = { Text(if (escritorio.buscarContactos) "Buscar apps, contactos, ajustes o calcular" else "Buscar apps, ajustes o calcular") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    val app = visibles.firstOrNull()
                    if (app != null) abrir(app) else otros.firstOrNull()?.let { it.accion(lanzador); alCerrar() }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.6f), unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).focusRequester(foco),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(escritorio.columnasCajon),
                modifier = Modifier.weight(1f).padding(top = 8.dp),
            ) {
                // Una cuenta va primero; contactos y ajustes, después de las apps.
                val calculo = otros.firstOrNull()?.takeIf { it.icono == Icons.Outlined.Calculate }
                if (calculo != null) {
                    item(key = "calculo", span = { GridItemSpan(maxLineSpan) }) { FilaResultado(calculo) { calculo.accion(lanzador) } }
                }
                items(carpetas, key = { "carpeta-" + it.id }) { c ->
                    IconoCarpeta(
                        lanzador, c, comoSeVe, colorTexto = textoCajon,
                        alTocar = { alAbrirCarpeta(c.id) },
                        alMantener = { alMantener(Objetivo.CarpetaDelCajon(c.id)) },
                    )
                }
                items(visibles, key = { it.clave }) { app ->
                    IconoApp(app, comoSeVe, colorTexto = textoCajon, alTocar = { abrir(app) }, alMantener = { alMantener(Objetivo.EnCajon(app.clave)) })
                }
                otros.filter { it !== calculo }.forEachIndexed { i, r ->
                    item(key = "otro$i", span = { GridItemSpan(maxLineSpan) }) { FilaResultado(r) { r.accion(lanzador); alCerrar() } }
                }
            }
        }
    }
}

/** "Cámara" encuentra "Camara": se comparan sin tildes. */
private fun sinAcentos(texto: String): String = Busqueda.sinAcentos(texto)
