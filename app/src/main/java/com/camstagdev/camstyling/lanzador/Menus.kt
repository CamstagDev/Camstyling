package com.camstagdev.camstyling.lanzador

import android.content.pm.ShortcutInfo
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.LocalTema
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Una opción del menú de una app. */
private class Opcion(val texto: String, val accion: () -> Unit)

/** Dónde se mete una app en una carpeta: las del inicio o las del cajón. */
private enum class Zona { INICIO, CAJON }

/** Lo que se puede hacer con una app o una carpeta según dónde está (página, dock, cajón o carpeta). */
@Composable
fun MenuDeApp(lanzador: Lanzador, objetivo: Objetivo, alCerrar: () -> Unit, alAbierto: () -> Unit) {
    val e = lanzador.escritorio
    val catalogo = lanzador.catalogo
    var eligiendoCarpeta by remember { mutableStateOf<Zona?>(null) }
    // La app que se está editando: se guarda aparte porque al redibujarla desaparece un momento del catálogo.
    var editando by remember { mutableStateOf<AppDeInicio?>(null) }
    var editandoCarpeta by remember { mutableStateOf<String?>(null) }
    var agregandoA by remember { mutableStateOf<String?>(null) }

    val elemento: Elemento? = when (objetivo) {
        is Objetivo.EnPagina -> e.paginas.getOrNull(objetivo.pagina)?.getOrNull(objetivo.indice)
        is Objetivo.EnDock -> e.dock.getOrNull(objetivo.indice)
        is Objetivo.EnCajon -> Elemento.App(objetivo.clave)
        is Objetivo.EnCarpeta -> Elemento.App(objetivo.clave)
        is Objetivo.CarpetaDelCajon -> e.carpeta(objetivo.carpeta)
    }
    if (elemento == null) {
        LaunchedEffect(Unit) { alCerrar() }
        return
    }
    val app = (elemento as? Elemento.App)?.let { catalogo.buscar(it.clave) }
    val atajos: List<ShortcutInfo> = remember(app?.clave) { app?.let { catalogo.atajos(it) }.orEmpty() }
    val dockLleno = e.dock.size >= e.tamanoDock

    fun hecho(nuevo: Escritorio) {
        lanzador.cambiar(nuevo)
        alCerrar()
    }

    val opciones = buildList {
        if (elemento is Elemento.Carpeta) {
            add(Opcion("Agregar apps") { agregandoA = elemento.id })
            add(Opcion("Nombre, color e ícono") { editandoCarpeta = elemento.id })
        }
        // Con el inicio bloqueado solo se abren atajos e info: nada se mueve.
        if (!e.bloqueado) when (objetivo) {
            is Objetivo.EnPagina -> {
                val (p, i) = objetivo
                if (i > 0) add(Opcion("Mover antes") { hecho(e.mover(p, i, -1)) })
                if (i < e.paginas[p].lastIndex) add(Opcion("Mover después") { hecho(e.mover(p, i, +1)) })
                if (p > 0) add(Opcion("A la página anterior") { hecho(e.aPagina(p, i, p - 1)) })
                add(Opcion(if (p < e.paginas.lastIndex) "A la página siguiente" else "A una página nueva") { hecho(e.aPagina(p, i, p + 1)) })
                if (elemento is Elemento.App) add(Opcion("Meter en una carpeta") { eligiendoCarpeta = Zona.INICIO })
                if ((elemento is Elemento.App && elemento.clave !in e.appsDelDock || elemento is Elemento.Carpeta) && !dockLleno) {
                    add(Opcion("Al dock") { hecho(e.quitar(p, i).copy(dock = e.dock + elemento)) })
                }
                if (elemento is Elemento.Carpeta) {
                    add(Opcion("Deshacer la carpeta") {
                        hecho(e.quitar(p, i).let { sin -> elemento.claves.fold(sin) { acc, k -> acc.agregar(Elemento.App(k)) } })
                    })
                }
                add(Opcion("Quitar del inicio") { hecho(e.quitar(p, i)) })
            }
            is Objetivo.EnDock -> {
                val i = objetivo.indice
                fun mover(paso: Int) = e.dock.toMutableList().apply { add((i + paso).coerceIn(0, lastIndex), removeAt(i)) }
                if (i > 0) add(Opcion("Mover a la izquierda") { hecho(e.copy(dock = mover(-1))) })
                if (i < e.dock.lastIndex) add(Opcion("Mover a la derecha") { hecho(e.copy(dock = mover(+1))) })
                if (elemento is Elemento.App) add(Opcion("Meter en una carpeta") { eligiendoCarpeta = Zona.INICIO })
                add(Opcion("A la página") { hecho(e.copy(dock = e.dock.filterIndexed { j, _ -> j != i }).agregar(elemento)) })
                if (elemento is Elemento.Carpeta) {
                    add(Opcion("Deshacer la carpeta") {
                        val sin = e.copy(dock = e.dock.filterIndexed { j, _ -> j != i })
                        hecho(elemento.claves.fold(sin) { acc, k -> acc.agregar(Elemento.App(k)) })
                    })
                }
                add(Opcion("Quitar del dock") { hecho(e.copy(dock = e.dock.filterIndexed { j, _ -> j != i })) })
            }
            is Objetivo.EnCajon -> {
                val clave = objetivo.clave
                add(Opcion("Agregar al inicio") { hecho(e.agregar(Elemento.App(clave))) })
                if (clave !in e.appsDelDock && !dockLleno) add(Opcion("Al dock") { hecho(e.copy(dock = e.dock + Elemento.App(clave))) })
                add(Opcion("Meter en una carpeta del cajón") { eligiendoCarpeta = Zona.CAJON })
                // Se oculta al momento; la contraseña es solo para verlas y volver a mostrarlas (en Camstyling).
                add(Opcion("Ocultar") { hecho(e.copy(ocultas = e.ocultas + clave)) })
            }
            is Objetivo.EnCarpeta -> {
                val (id, clave) = objetivo
                val c = e.carpeta(id)
                if (c != null) {
                    val j = c.claves.indexOf(clave)
                    fun mover(paso: Int) = c.claves.toMutableList().apply { add((j + paso).coerceIn(0, lastIndex), removeAt(j)) }
                    if (j > 0) add(Opcion("Mover antes") { hecho(e.conCarpeta(id) { it.copy(claves = mover(-1)) }) })
                    if (j in 0 until c.claves.lastIndex) add(Opcion("Mover después") { hecho(e.conCarpeta(id) { it.copy(claves = mover(+1)) }) })
                    add(Opcion("Sacar de la carpeta") {
                        val sin = e.conCarpeta(id) { it.copy(claves = it.claves - clave) }
                        // Del cajón vuelve a la lista; del inicio, a una página.
                        hecho(if (e.esDelCajon(id)) sin else sin.agregar(Elemento.App(clave)))
                    })
                    if (e.esDelCajon(id)) add(Opcion("Agregar al inicio") { hecho(e.agregar(Elemento.App(clave))) })
                }
            }
            is Objetivo.CarpetaDelCajon -> {
                val c = elemento as Elemento.Carpeta
                add(Opcion("Deshacer la carpeta") { hecho(e.copy(carpetasCajon = e.carpetasCajon.filterNot { it.id == c.id })) })
            }
        }
        if (app != null) {
            add(Opcion("Cambiar ícono y nombre") { editando = app })
            add(Opcion("Info de la app") { catalogo.abrirInfo(app); alCerrar() })
            if (app.paquete != lanzador.packageName && !e.bloqueado) add(Opcion("Desinstalar") { catalogo.desinstalar(lanzador, app); alCerrar() })
        }
    }

    editando?.let { editada ->
        DialogoEditarApp(lanzador, editada, alCerrar)
        return
    }
    editandoCarpeta?.let { id ->
        DialogoEditarCarpeta(lanzador, id, alCerrar)
        return
    }
    agregandoA?.let { id ->
        DialogoAgregarApps(lanzador, id, alCerrar)
        return
    }
    eligiendoCarpeta?.let { zona ->
        val clave = (elemento as? Elemento.App)?.clave
        if (clave != null) {
            ElegirCarpeta(lanzador, objetivo, clave, zona, alCerrar)
            return
        }
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = {
            Text(
                when (elemento) {
                    is Elemento.App -> app?.etiqueta ?: "App"
                    is Elemento.Carpeta -> elemento.nombre
                    is Elemento.Widget -> "Widget"
                },
            )
        },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                // Las acciones rápidas de la app (las de Android), con su ícono, arriba de todo.
                if (atajos.isNotEmpty()) {
                    val dpi = lanzador.resources.displayMetrics.densityDpi
                    atajos.forEach { a ->
                        val icono = remember(a.id) { catalogo.iconoDeAtajo(a, dpi) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { catalogo.abrirAtajo(a); alAbierto(); alCerrar() }
                                .padding(vertical = 8.dp),
                        ) {
                            if (icono != null) Image(icono, contentDescription = null, modifier = Modifier.size(28.dp))
                            else Spacer(Modifier.size(28.dp))
                            Text(
                                (a.longLabel?.takeIf { it.length <= 30 } ?: a.shortLabel)?.toString() ?: a.id,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                } else if (app != null && !SistemaDeInicio.esInicio(lanzador)) {
                    Text(
                        "Las acciones rápidas de la app salen aquí cuando Camstyling es tu app de inicio.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                opciones.forEach { o ->
                    Text(
                        o.texto,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clickable { o.accion() }.padding(vertical = 12.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } },
    )
}

/**
 * Meter una app en una carpeta. Del inicio: cualquier carpeta de cualquier
 * página o del dock, o una nueva donde está la app. Del cajón: una de sus
 * carpetas o una nueva.
 */
@Composable
private fun ElegirCarpeta(lanzador: Lanzador, objetivo: Objetivo, clave: String, zona: Zona, alCerrar: () -> Unit) {
    val e = lanzador.escritorio
    var nombre by remember { mutableStateOf("Carpeta") }
    val existentes: List<Pair<Elemento.Carpeta, String?>> =
        if (zona == Zona.CAJON) e.carpetasCajon.map { it to null } else e.carpetasDelInicio()

    /** Quita la app de donde está (página o dock) antes de meterla en otra parte. */
    fun sinOrigen(base: Escritorio): Escritorio = when (objetivo) {
        is Objetivo.EnPagina -> base.quitar(objetivo.pagina, objetivo.indice)
        is Objetivo.EnDock -> base.copy(dock = base.dock.filterIndexed { j, _ -> j != objetivo.indice })
        else -> base
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(if (zona == Zona.CAJON) "Carpeta del cajón" else "Meter en una carpeta") },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                existentes.forEach { (c, donde) ->
                    OutlinedButton(onClick = {
                        val nuevo = if (zona == Zona.CAJON) e.aCarpetaDelCajon(c.id, listOf(clave))
                        else sinOrigen(e.conCarpeta(c.id) { it.copy(claves = (it.claves + clave).distinct()) })
                        lanzador.cambiar(nuevo)
                        alCerrar()
                    }) { Text(if (donde != null) "${c.nombre} ($donde)" else c.nombre) }
                }
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Carpeta nueva") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val nueva = Elemento.Carpeta(nombre.trim().ifEmpty { "Carpeta" }, listOf(clave))
                val nuevo = when {
                    zona == Zona.CAJON -> e.copy(carpetasCajon = e.carpetasCajon + nueva).aCarpetaDelCajon(nueva.id, listOf(clave))
                    // La carpeta nueva queda donde estaba la app.
                    objetivo is Objetivo.EnPagina -> e.reemplazar(objetivo.pagina, objetivo.indice, nueva)
                    objetivo is Objetivo.EnDock -> e.copy(dock = e.dock.mapIndexed { j, x -> if (j == objetivo.indice) nueva else x })
                    else -> e.agregar(nueva)
                }
                lanzador.cambiar(nuevo)
                alCerrar()
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

/** Una carpeta abierta: su nombre, sus apps y "Agregar apps". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoCarpeta(lanzador: Lanzador, carpeta: Elemento.Carpeta, alCerrar: () -> Unit, alMantener: (Objetivo) -> Unit) {
    var nombre by remember(carpeta.nombre) { mutableStateOf(carpeta.nombre) }
    var agregando by remember { mutableStateOf(false) }
    val e = lanzador.escritorio
    val apps = carpeta.claves.filter { it !in e.ocultas }.mapNotNull { lanzador.catalogo.buscar(it) }

    fun guardarNombre() {
        val limpio = nombre.trim().ifEmpty { "Carpeta" }
        if (limpio != carpeta.nombre) lanzador.cambiar(lanzador.escritorio.conCarpeta(carpeta.id) { it.copy(nombre = limpio) })
    }

    if (agregando) {
        DialogoAgregarApps(lanzador, carpeta.id, alCerrar = { agregando = false })
        return
    }

    val hapticos = LocalHapticFeedback.current
    val arrastre = remember(apps.map { it.clave }) { ArrastreEnCarpeta(apps.map { it.clave }) }
    // Con el inicio bloqueado no se mueve nada (salvo en las carpetas del cajón); mantener sigue abriendo el menú.
    val puedeArrastrar = !e.bloqueado || e.esDelCajon(carpeta.id)
    var zonaNombre by remember { mutableStateOf(Rect.Zero) }
    var zonaApps by remember { mutableStateOf(Rect.Zero) }
    val margen = with(LocalDensity.current) { 24.dp.toPx() }
    arrastre.zona = if (zonaApps == Rect.Zero) Rect.Zero else Rect(
        minOf(zonaNombre.left, zonaApps.left) - margen,
        minOf(zonaNombre.top.takeIf { zonaNombre != Rect.Zero } ?: zonaApps.top, zonaApps.top) - margen,
        maxOf(zonaNombre.right, zonaApps.right) + margen,
        zonaApps.bottom + margen,
    )

    val alTocar by rememberUpdatedState { clave: String ->
        apps.firstOrNull { it.clave == clave }?.let { guardarNombre(); lanzador.abrir(it); alCerrar() }
        Unit
    }
    val alMantenerApp by rememberUpdatedState { clave: String -> guardarNombre(); alMantener(Objetivo.EnCarpeta(carpeta.id, clave)) }
    val alSoltar by rememberUpdatedState { clave: String, fuera: Boolean ->
        val actual = lanzador.escritorio
        val c = actual.carpeta(carpeta.id)
        if (c != null) {
            // Las que no se ven (ocultas o desinstaladas) quedan al final, como estaban.
            val nuevas = arrastre.orden + c.claves.filter { it !in arrastre.orden }
            if (fuera) {
                guardarNombre()
                val sin = lanzador.escritorio.conCarpeta(carpeta.id) { it.copy(claves = nuevas - clave) }
                // Del cajón vuelve a la lista; del inicio, a la página que se ve.
                lanzador.cambiar(if (actual.esDelCajon(carpeta.id)) sin else sin.agregar(Elemento.App(clave)))
                alCerrar()
            } else if (nuevas != c.claves) {
                lanzador.cambiar(actual.conCarpeta(carpeta.id) { it.copy(claves = nuevas) })
            }
        }
    }

    AlertDialog(
        onDismissRequest = { guardarNombre(); alCerrar() },
        containerColor = LocalTema.current.colores.carpetaAbierta,
        title = {
            OutlinedTextField(
                nombre, { nombre = it }, singleLine = true, label = { Text("Nombre") },
                modifier = Modifier.onGloballyPositioned { zonaNombre = it.boundsInRoot() },
            )
        },
        text = {
            Column(
                Modifier.heightIn(max = 480.dp).onGloballyPositioned { zonaApps = it.boundsInRoot() }
                    .verticalScroll(rememberScrollState(), enabled = arrastre.tomada == null),
            ) {
                if (arrastre.fuera) {
                    Text(
                        "Suéltala para sacarla de la carpeta",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                val porClave = apps.associateBy { it.clave }
                val ordenadas = arrastre.orden.mapNotNull { porClave[it] }
                // Filas de 4 celdas iguales: cada ícono queda centrado en la suya.
                // Los gestos van en la cuadrícula entera (ver gestosDeCarpeta).
                Column(
                    Modifier
                        .onGloballyPositioned { arrastre.origenCuadricula = it.positionInRoot() }
                        .gestosDeCarpeta(
                            arrastre, hapticos, puedeArrastrar,
                            alTocar = { alTocar(it) },
                            alMantener = { alMantenerApp(it) },
                            alSoltar = { clave, fuera -> alSoltar(clave, fuera) },
                        ),
                ) {
                    ordenadas.chunked(4).forEach { fila ->
                        val conLaTomada = fila.any { it.clave == arrastre.tomada }
                        Row(Modifier.fillMaxWidth().zIndex(if (conLaTomada) 1f else 0f)) {
                            fila.forEach { app ->
                                val tomada = app.clave == arrastre.tomada && arrastre.moviendo
                                var celda by remember(app.clave) { mutableStateOf(Rect.Zero) }
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { celda = it.boundsInRoot(); arrastre.celdas[app.clave] = celda }
                                        .zIndex(if (tomada) 1f else 0f)
                                        .graphicsLayer {
                                            if (tomada) {
                                                // Sigue al dedo, un poco más grande; fuera de la carpeta, medio transparente.
                                                translationX = arrastre.dedo.x - celda.center.x
                                                translationY = arrastre.dedo.y - celda.center.y
                                                scaleX = 1.15f; scaleY = 1.15f
                                                alpha = if (arrastre.fuera) 0.6f else 1f
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IconoApp(
                                        app, e.copy(tamanoIcono = 48, nombresInicio = true),
                                        alTocar = { alTocar(app.clave) },
                                        alMantener = { alMantenerApp(app.clave) },
                                        colorTexto = MaterialTheme.colorScheme.onSurface,
                                        // Los toques los maneja la cuadrícula; esto deja abrir y el menú con TalkBack.
                                        gestos = Modifier.semantics {
                                            onClick { alTocar(app.clave); true }
                                            onLongClick { alMantenerApp(app.clave); true }
                                        },
                                    )
                                }
                            }
                            repeat(4 - fila.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                // Si se borró una app de la carpeta, que no quede su lugar viejo.
                arrastre.celdas.keys.retainAll(ordenadas.map { it.clave }.toSet())
                if (!e.bloqueado || e.esDelCajon(carpeta.id)) {
                    if (puedeArrastrar && apps.size > 1) {
                        Text(
                            "Mantén una app y arrástrala para moverla, o sácala de la carpeta.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    TextButton(onClick = { guardarNombre(); agregando = true }) { Text("Agregar o quitar apps") }
                }
            }
        },
        confirmButton = { TextButton(onClick = { guardarNombre(); alCerrar() }) { Text("Listo") } },
    )
}

/**
 * Elegir varias apps a la vez para una carpeta, con casillas y buscador.
 * Las que ya están salen marcadas; desmarcarlas las saca.
 */
@Composable
fun DialogoAgregarApps(lanzador: Lanzador, id: String, alCerrar: () -> Unit) {
    val e = lanzador.escritorio
    val carpeta = e.carpeta(id)
    if (carpeta == null) {
        LaunchedEffect(Unit) { alCerrar() }
        return
    }
    var elegidas by remember { mutableStateOf(carpeta.claves.toSet()) }
    var busqueda by remember { mutableStateOf("") }
    val texto = Busqueda.sinAcentos(busqueda.trim())
    // Las de la carpeta primero.
    val apps = lanzador.catalogo.apps.filter {
        it.clave !in e.ocultas && (texto.isEmpty() || Busqueda.sinAcentos(it.etiqueta).contains(texto, ignoreCase = true))
    }.sortedByDescending { it.clave in carpeta.claves }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(carpeta.nombre) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(busqueda, { busqueda = it }, placeholder = { Text("Buscar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.height(380.dp)) {
                    items(apps, key = { it.clave }) { app ->
                        val marcada = app.clave in elegidas
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { elegidas = if (marcada) elegidas - app.clave else elegidas + app.clave },
                        ) {
                            Checkbox(checked = marcada, onCheckedChange = { elegidas = if (it) elegidas + app.clave else elegidas - app.clave })
                            Image(app.icono, contentDescription = null, modifier = Modifier.size(32.dp))
                            Text(app.etiqueta, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // Se respeta el orden de las que ya estaban; las nuevas van al final.
                val nuevas = carpeta.claves.filter { it in elegidas } + elegidas.filter { it !in carpeta.claves }.sortedBy { k ->
                    lanzador.catalogo.buscar(k)?.etiqueta?.lowercase() ?: k
                }
                // Sin ninguna, la carpeta se quita. Las del cajón: una app va en una sola carpeta.
                val cambiado = lanzador.escritorio.conCarpeta(id) { it.copy(claves = nuevas) }
                lanzador.cambiar(if (cambiado.esDelCajon(id)) cambiado.aCarpetaDelCajon(id, nuevas) else cambiado)
                alCerrar()
            }) { Text("Listo") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

/** Los colores para elegir el fondo de una carpeta (null = el del tema). */
private val COLORES_DE_CARPETA: List<Long?> = listOf(
    null, 0x66FFFFFFL, 0xCC2EC4A6L, 0xCC4A90E2L, 0xCC9B59B6L, 0xCCE84393L, 0xCCFF6B6BL, 0xCCF39C12L, 0xCCF1C40FL, 0xCC2C3E50L, 0xCC000000L,
)

/** Nombre, color e ícono de una carpeta. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoEditarCarpeta(lanzador: Lanzador, id: String, alCerrar: () -> Unit) {
    val carpeta = lanzador.escritorio.carpeta(id)
    if (carpeta == null) {
        LaunchedEffect(Unit) { alCerrar() }
        return
    }
    val propios = remember { Personalizados(lanzador) }
    val alcance = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(carpeta.nombre) }
    var eligiendoPaquete by remember { mutableStateOf(false) }
    val clave = Personalizados.deCarpeta(id)

    val imagen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) alcance.launch {
            val r = withContext(Dispatchers.IO) { runCatching { propios.ponerIcono(clave, uri) } }
            if (r.isFailure) Toast.makeText(lanzador, "No se pudo usar esa imagen", Toast.LENGTH_SHORT).show()
        }
    }

    if (eligiendoPaquete) {
        ElegirDePaquete(
            alElegir = { paquete, dibujo ->
                eligiendoPaquete = false
                alcance.launch { withContext(Dispatchers.IO) { runCatching { propios.ponerIcono(clave, requireNotNull(paquete.dibujo(dibujo))) } } }
            },
            alCerrar = { eligiendoPaquete = false },
        )
        return
    }

    fun cambiar(f: (Elemento.Carpeta) -> Elemento.Carpeta) = lanzador.cambiar(lanzador.escritorio.conCarpeta(id, f))

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Carpeta") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.weight(1f))
                    TextButton(onClick = { cambiar { it.copy(nombre = nombre.trim().ifEmpty { "Carpeta" }) } }) { Text("Guardar") }
                }
                Text("Color", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val delTema = LocalTema.current.colores.carpeta
                    COLORES_DE_CARPETA.forEach { c ->
                        val elegido = carpeta.color == c
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(c?.let { Color(it) } ?: delTema)
                                .border(if (elegido) 3.dp else 1.dp, if (elegido) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                                .clickable { cambiar { it.copy(color = c) } },
                            contentAlignment = Alignment.Center,
                        ) { if (c == null) Text("T", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text("Ícono", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { imagen.launch(arrayOf("image/*")) }) { Text("Una imagen") }
                    FilledTonalButton(onClick = { eligiendoPaquete = true }) { Text("De un paquete") }
                    OutlinedButton(onClick = { propios.quitarIcono(clave) }) { Text("Sus apps") }
                }
                Text(
                    "\"T\" es el color del tema. \"Sus apps\" muestra los íconos de adentro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { cambiar { it.copy(nombre = nombre.trim().ifEmpty { "Carpeta" }) }; alCerrar() }) { Text("Listo") } },
    )
}

@Composable
fun DialogoQuitarWidget(lanzador: Lanzador, id: Int, alCerrar: () -> Unit) {
    val e = lanzador.escritorio
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Widget") },
        text = { Text("¿Quitarlo del inicio?") },
        confirmButton = {
            TextButton(onClick = {
                lanzador.widgets.borrar(id)
                lanzador.cambiar(e.conPaginas(e.paginas.map { p -> p.filterNot { it is Elemento.Widget && it.id == id } }))
                alCerrar()
            }) { Text("Quitar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
