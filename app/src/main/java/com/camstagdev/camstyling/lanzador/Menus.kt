package com.camstagdev.camstyling.lanzador

import android.content.pm.ShortcutInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Modulo

/** Una opción del menú de una app. */
private class Opcion(val texto: String, val accion: () -> Unit)

/** Lo que se puede hacer con una app según dónde está (página, dock, cajón o carpeta). */
@Composable
fun MenuDeApp(lanzador: Lanzador, objetivo: Objetivo, alCerrar: () -> Unit, alAbierto: () -> Unit) {
    val e = lanzador.escritorio
    val catalogo = lanzador.catalogo
    var eligiendoCarpeta by remember { mutableStateOf(false) }

    val elemento: Elemento? = when (objetivo) {
        is Objetivo.EnPagina -> e.paginas.getOrNull(objetivo.pagina)?.getOrNull(objetivo.indice)
        is Objetivo.EnDock -> e.dock.getOrNull(objetivo.indice)?.let { Elemento.App(it) }
        is Objetivo.EnCajon -> Elemento.App(objetivo.clave)
        is Objetivo.EnCarpeta -> Elemento.App(objetivo.clave)
    }
    if (elemento == null) {
        LaunchedEffect(Unit) { alCerrar() }
        return
    }
    val app = (elemento as? Elemento.App)?.let { catalogo.buscar(it.clave) }
    val atajos: List<ShortcutInfo> = remember(app?.clave) { app?.let { catalogo.atajos(it) }.orEmpty() }

    fun hecho(nuevo: Escritorio) {
        lanzador.cambiar(nuevo)
        alCerrar()
    }

    val opciones = buildList {
        atajos.forEach { a -> add(Opcion(a.shortLabel?.toString() ?: a.id) { catalogo.abrirAtajo(a); alAbierto(); alCerrar() }) }
        when (objetivo) {
            is Objetivo.EnPagina -> {
                val (p, i) = objetivo
                if (i > 0) add(Opcion("Mover antes") { hecho(e.mover(p, i, -1)) })
                if (i < e.paginas[p].lastIndex) add(Opcion("Mover después") { hecho(e.mover(p, i, +1)) })
                if (p > 0) add(Opcion("A la página anterior") { hecho(e.aPagina(p, i, p - 1)) })
                add(Opcion(if (p < e.paginas.lastIndex) "A la página siguiente" else "A una página nueva") { hecho(e.aPagina(p, i, p + 1)) })
                if (elemento is Elemento.App) {
                    add(Opcion("Meter en una carpeta") { eligiendoCarpeta = true })
                    if (elemento.clave !in e.dock && e.dock.size < Escritorio.MAXIMO_DOCK) {
                        add(Opcion("Al dock") { hecho(e.quitar(p, i).copy(dock = e.dock + elemento.clave)) })
                    }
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
                add(Opcion("Quitar del dock") { hecho(e.copy(dock = e.dock.filterIndexed { j, _ -> j != i })) })
            }
            is Objetivo.EnCajon -> {
                val clave = objetivo.clave
                add(Opcion("Agregar al inicio") { hecho(e.agregar(Elemento.App(clave))) })
                if (clave !in e.dock && e.dock.size < Escritorio.MAXIMO_DOCK) add(Opcion("Al dock") { hecho(e.copy(dock = e.dock + clave)) })
                if (clave in e.ocultas) add(Opcion("Mostrar en el cajón") { hecho(e.copy(ocultas = e.ocultas - clave)) })
                else add(Opcion("Esconder del cajón") { hecho(e.copy(ocultas = e.ocultas + clave)) })
            }
            is Objetivo.EnCarpeta -> {
                val (p, i, clave) = objetivo
                val c = e.paginas.getOrNull(p)?.getOrNull(i) as? Elemento.Carpeta
                if (c != null) {
                    add(Opcion("Sacar de la carpeta") {
                        val resto = c.claves - clave
                        val sin = if (resto.isEmpty()) e.quitar(p, i) else e.reemplazar(p, i, c.copy(claves = resto))
                        hecho(sin.agregar(Elemento.App(clave)))
                    })
                }
            }
        }
        if (app != null) {
            add(Opcion("Info de la app") { catalogo.abrirInfo(app); alCerrar() })
            if (app.paquete != lanzador.packageName) add(Opcion("Desinstalar") { catalogo.desinstalar(lanzador, app); alCerrar() })
        }
    }

    if (eligiendoCarpeta && objetivo is Objetivo.EnPagina && elemento is Elemento.App) {
        ElegirCarpeta(lanzador, objetivo, elemento.clave, alCerrar)
        return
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
                opciones.forEachIndexed { n, o ->
                    if (n == atajos.size && atajos.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp))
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

/** Meter una app de la página en una carpeta que ya existe en esa página, o en una nueva. */
@Composable
private fun ElegirCarpeta(lanzador: Lanzador, objetivo: Objetivo.EnPagina, clave: String, alCerrar: () -> Unit) {
    val e = lanzador.escritorio
    val (p, i) = objetivo
    var nombre by remember { mutableStateOf("Carpeta") }
    val existentes = e.paginas[p].withIndex().filter { it.value is Elemento.Carpeta }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Meter en una carpeta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                existentes.forEach { (j, c) ->
                    c as Elemento.Carpeta
                    OutlinedButton(onClick = {
                        // Primero agrandar la carpeta y después quitar la app (los índices no se corren antes de tiempo).
                        val conApp = e.reemplazar(p, j, c.copy(claves = c.claves + clave))
                        lanzador.cambiar(conApp.quitar(p, i))
                        alCerrar()
                    }) { Text(c.nombre) }
                }
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Carpeta nueva") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                lanzador.cambiar(e.reemplazar(p, i, Elemento.Carpeta(nombre.trim().ifEmpty { "Carpeta" }, listOf(clave))))
                alCerrar()
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

/** Una carpeta abierta: sus apps y su nombre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoCarpeta(lanzador: Lanzador, p: Int, i: Int, carpeta: Elemento.Carpeta, alCerrar: () -> Unit, alMantener: (Objetivo) -> Unit) {
    var nombre by remember(carpeta.nombre) { mutableStateOf(carpeta.nombre) }
    val e = lanzador.escritorio
    val apps = carpeta.claves.mapNotNull { lanzador.catalogo.buscar(it) }

    fun guardarNombre() {
        val limpio = nombre.trim().ifEmpty { "Carpeta" }
        if (limpio != carpeta.nombre) lanzador.cambiar(e.reemplazar(p, i, carpeta.copy(nombre = limpio)))
    }

    AlertDialog(
        onDismissRequest = { guardarNombre(); alCerrar() },
        title = { OutlinedTextField(nombre, { nombre = it }, singleLine = true, label = { Text("Nombre") }) },
        text = {
            FlowRow(maxItemsInEachRow = 4, modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                apps.forEach { app ->
                    Box(Modifier.fillMaxWidth(0.25f)) {
                        IconoApp(
                            app, e.copy(tamanoIcono = 48),
                            alTocar = { guardarNombre(); lanzador.catalogo.abrir(app); alCerrar() },
                            alMantener = { alMantener(Objetivo.EnCarpeta(p, i, app.clave)) },
                            colorTexto = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { guardarNombre(); alCerrar() }) { Text("Listo") } },
    )
}

/** Mantener presionado un espacio vacío: cómo se ve el inicio, widgets y los ajustes de Camstyling. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AjustesDelInicio(lanzador: Lanzador, alCerrar: () -> Unit, alAgregarWidget: () -> Unit) {
    val e = lanzador.escritorio
    val esInicio = remember(lanzador.vecesAlFrente) { SistemaDeInicio.esInicio(lanzador) }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Pantalla de inicio") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = alAgregarWidget) { Text("Widgets") }
                    FilledTonalButton(onClick = { alCerrar(); lanzador.abrirAjustes(Modulo.FONDOS) }) { Text("Fondo") }
                }
                OutlinedButton(onClick = { alCerrar(); lanzador.abrirAjustes() }) { Text("Ajustes de Camstyling") }
                if (!esInicio) {
                    Explicacion("Camstyling todavía no es tu app de inicio: el botón de inicio abre la de antes.")
                    OutlinedButton(onClick = { lanzador.startActivity(SistemaDeInicio.pedirSerInicio(lanzador)) }) { Text("Usar como inicio") }
                }

                Text("Columnas", style = MaterialTheme.typography.titleSmall)
                Fichas(listOf(4, 5, 6), e.columnas, { "$it" }) { lanzador.cambiar(e.copy(columnas = it)) }
                Text("Tamaño de los íconos", style = MaterialTheme.typography.titleSmall)
                Fichas(listOf(48, 56, 64), e.tamanoIcono, { mapOf(48 to "Chico", 56 to "Normal", 64 to "Grande")[it]!! }) {
                    lanzador.cambiar(e.copy(tamanoIcono = it))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nombres bajo los íconos", Modifier.weight(1f))
                    Switch(checked = e.conNombres, onCheckedChange = { lanzador.cambiar(e.copy(conNombres = it)) })
                }
                Text("Deslizar hacia abajo", style = MaterialTheme.typography.titleSmall)
                Fichas(GestoAbajo.entries, e.gestoAbajo, { it.texto }) { lanzador.cambiar(e.copy(gestoAbajo = it)) }
                Explicacion("Deslizar hacia arriba abre el cajón con todas las apps.")
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Listo") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Fichas(opciones: List<T>, elegida: T, texto: (T) -> String, alElegir: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { o -> FilterChip(selected = o == elegida, onClick = { alElegir(o) }, label = { Text(texto(o)) }) }
    }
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
