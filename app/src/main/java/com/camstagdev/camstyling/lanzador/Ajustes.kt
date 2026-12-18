@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.camstagdev.camstyling.lanzador

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.sistema.Permisos
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.Titulo
import kotlin.math.roundToInt

/**
 * Los ajustes del inicio, a pantalla completa (mantener presionado un
 * espacio vacío): cuadrícula, íconos, diseño, gestos, cajón y páginas.
 * Cada cambio se ve al momento detrás.
 */
@Composable
fun AjustesDelInicio(lanzador: Lanzador, paginaActual: Int, alCerrar: () -> Unit, alAgregarWidget: () -> Unit) {
    val e = lanzador.escritorio
    val esInicio = remember(lanzador.vecesAlFrente) { SistemaDeInicio.esInicio(lanzador) }
    fun cambiar(nuevo: Escritorio) = lanzador.cambiar(nuevo)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pantalla de inicio") },
                navigationIcon = { IconButton(onClick = alCerrar) { Icon(Icons.Outlined.Close, contentDescription = "Cerrar") } },
            )
        },
    ) { margen ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(margen),
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!e.bloqueado) FilledTonalButton(onClick = alAgregarWidget) { Text("Widgets") }
                    FilledTonalButton(onClick = { alCerrar(); lanzador.abrirAjustes(Modulo.FONDOS) }) { Text("Fondo") }
                    FilledTonalButton(onClick = { alCerrar(); lanzador.abrirAjustes(Modulo.TEMAS) }) { Text("Temas") }
                    OutlinedButton(onClick = { alCerrar(); lanzador.abrirAjustes() }) { Text("Ajustes de Camstyling") }
                }
            }
            if (!esInicio) {
                item {
                    val pedirSerInicio = rememberPedirSerInicio()
                    Tarjeta {
                        Explicacion("Camstyling todavía no es tu app de inicio: el botón de inicio abre la de antes.")
                        FilledTonalButton(onClick = pedirSerInicio) { Text("Usar como inicio") }
                    }
                }
            }

            item { Titulo("Cuadrícula") }
            item {
                Tarjeta {
                    VistaPrevia(e)
                    Paso("Columnas", e.columnas, 3..8) { cambiar(e.copy(columnas = it)) }
                    Paso("Filas", e.filas, 3..9) { cambiar(e.copy(filas = it)) }
                    Paso("Columnas del cajón", e.columnasCajon, 3..8) { cambiar(e.copy(columnasCajon = it)) }
                    Paso("Apps en el dock", e.tamanoDock, 3..Escritorio.MAXIMO_DOCK) { cambiar(e.copy(tamanoDock = it)) }
                    Explicacion("Si achicas la cuadrícula, lo que no entra en una página queda abajo, recortado: muévelo con su menú.")
                }
            }

            item { Titulo("Íconos y nombres") }
            item {
                Tarjeta {
                    Deslizador("Tamaño de los íconos", e.tamanoIcono, 36..80, "dp") { cambiar(e.copy(tamanoIcono = it)) }
                    Deslizador("Tamaño de los nombres", e.tamanoLetra, 9..16, "sp") { cambiar(e.copy(tamanoLetra = it)) }
                    Interruptor("Nombres en el inicio", e.nombresInicio) { cambiar(e.copy(nombresInicio = it)) }
                    Interruptor("Nombres en el cajón", e.nombresCajon) { cambiar(e.copy(nombresCajon = it)) }
                    Explicacion("La forma de los íconos y los paquetes de íconos están en Temas. Para cambiar el ícono o el nombre de una sola app, mantenla presionada.")
                }
            }

            item { Titulo("Puntos de notificación") }
            item {
                val leeAvisos = remember(lanzador.vecesAlFrente) { Permisos.puedeLeerNotificaciones(lanzador) }
                Tarjeta {
                    Interruptor("Puntos en los íconos", e.puntos) { cambiar(e.copy(puntos = it)) }
                    if (e.puntos) Interruptor("Con el número", e.numeroEnPunto) { cambiar(e.copy(numeroEnPunto = it)) }
                    Explicacion("Un punto en el ícono de cada app con notificaciones sin ver. Los colores salen del tema.")
                    if (e.puntos && !leeAvisos) {
                        Explicacion("Falta el acceso a notificaciones para contarlas.")
                        FilledTonalButton(onClick = { Permisos.abrirLeerNotificaciones(lanzador) }) { Text("Dar acceso") }
                    }
                }
            }

            item { Titulo("Diseño") }
            item {
                Tarjeta {
                    Deslizador("Margen a los costados", e.margen, 0..32, "dp") { cambiar(e.copy(margen = it)) }
                    Interruptor("Hora y fecha arriba", e.mostrarReloj) { cambiar(e.copy(mostrarReloj = it)) }
                    Interruptor("Puntos de las páginas", e.mostrarIndicador) { cambiar(e.copy(mostrarIndicador = it)) }
                    Interruptor("Fondo del dock", e.fondoDock) { cambiar(e.copy(fondoDock = it)) }
                    Interruptor("Esconder la barra de estado", e.ocultarBarraEstado) { cambiar(e.copy(ocultarBarraEstado = it)) }
                    Interruptor("Bloquear el inicio", e.bloqueado) { cambiar(e.copy(bloqueado = it)) }
                    Explicacion("Bloqueado, nada se puede mover, quitar ni agregar por accidente; las apps se abren igual.")
                }
            }

            item { Titulo("Gestos") }
            item {
                Tarjeta {
                    Gesto(lanzador, "Deslizar hacia arriba", "gestoArriba", e.gestoArriba) { cambiar(e.copy(gestoArriba = it)) }
                    Gesto(lanzador, "Deslizar hacia abajo", "gestoAbajo", e.gestoAbajo) { cambiar(e.copy(gestoAbajo = it)) }
                    Gesto(lanzador, "Doble toque", "dobleToque", e.dobleToque) { cambiar(e.copy(dobleToque = it)) }
                    Gesto(lanzador, "Dos dedos hacia abajo", "dosDedosAbajo", e.dosDedosAbajo) { cambiar(e.copy(dosDedosAbajo = it)) }
                    Gesto(lanzador, "Dos dedos hacia arriba", "dosDedosArriba", e.dosDedosArriba) { cambiar(e.copy(dosDedosArriba = it)) }
                    Explicacion(
                        "\"Bloquear la pantalla\" necesita Camstyling prendido en Ajustes > Accesibilidad. Mantener presionado " +
                            "un espacio vacío siempre abre estos ajustes.",
                    )
                }
            }

            item { Titulo("Cajón de apps") }
            item {
                Tarjeta {
                    Eleccion("Orden", OrdenCajon.entries, e.ordenCajon, { it.texto }) { cambiar(e.copy(ordenCajon = it)) }
                    Interruptor("Abrir el teclado al abrir el cajón", e.tecladoCajon) { cambiar(e.copy(tecladoCajon = it)) }
                    OutlinedButton(onClick = { alCerrar(); lanzador.abrirAjustes(Modulo.OCULTAS) }) { Text("Apps ocultas") }
                    Explicacion("Las apps ocultas no salen en el inicio, el cajón ni la búsqueda. Se ven y se cambian en Camstyling, con contraseña.")
                }
            }

            item { Titulo("Búsqueda") }
            item {
                val pedirContactos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { dado ->
                    if (dado) cambiar(lanzador.escritorio.copy(buscarContactos = true))
                }
                Tarjeta {
                    Interruptor("Cuentas y conversiones", e.calculadora) { cambiar(e.copy(calculadora = it)) }
                    Interruptor("Ajustes del teléfono", e.buscarAjustes) { cambiar(e.copy(buscarAjustes = it)) }
                    Interruptor("Contactos", e.buscarContactos && Busqueda.puedeLeerContactos(lanzador)) { prender ->
                        if (!prender) cambiar(e.copy(buscarContactos = false))
                        else if (Busqueda.puedeLeerContactos(lanzador)) cambiar(e.copy(buscarContactos = true))
                        else pedirContactos.launch(Manifest.permission.READ_CONTACTS)
                    }
                    Explicacion("El buscador del cajón también calcula (\"12*3\", \"15% de 80\"), convierte (\"10 km a mi\", \"30 c a f\"), abre ajustes y busca contactos. Todo en el teléfono, sin internet.")
                }
            }

            item { Titulo("De un vistazo") }
            item {
                val pedirCalendario = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { dado ->
                    if (dado) cambiar(lanzador.escritorio.copy(vistazoCalendario = true))
                }
                Tarjeta {
                    Interruptor("Mostrar arriba del inicio", e.vistazo) { cambiar(e.copy(vistazo = it)) }
                    if (e.vistazo) {
                        Interruptor("Próximo evento del calendario", e.vistazoCalendario && Vistazo.puedeLeerCalendario(lanzador)) { prender ->
                            if (!prender) cambiar(e.copy(vistazoCalendario = false))
                            else if (Vistazo.puedeLeerCalendario(lanzador)) cambiar(e.copy(vistazoCalendario = true))
                            else pedirCalendario.launch(Manifest.permission.READ_CALENDAR)
                        }
                    }
                    Explicacion("Bajo la hora: la fecha, la próxima alarma y, si quieres, el próximo evento del calendario (de hoy o mañana). Se lee al volver al inicio, sin trabajo en segundo plano.")
                }
            }

            if (!e.bloqueado) {
                item { Titulo("Páginas") }
                item {
                    Tarjeta {
                        Text("${e.paginas.size} ${if (e.paginas.size == 1) "página" else "páginas"}", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { cambiar(e.nuevaPagina()) }) { Text("Agregar una") }
                            if (e.paginas.size > 1) {
                                OutlinedButton(onClick = {
                                    val p = paginaActual.coerceIn(0, e.paginas.lastIndex)
                                    e.paginas[p].filterIsInstance<Elemento.Widget>().forEach { lanzador.widgets.borrar(it.id) }
                                    cambiar(e.sinPagina(p))
                                }) { Text("Quitar la de ahora (${paginaActual + 1})") }
                            }
                        }
                        Explicacion("Al quitar una página, sus apps siguen en el cajón; sus widgets se quitan.")
                    }
                }
            }
        }
    }
}

/** Un dibujo chico de la cuadrícula, para ver columnas y filas antes de salir. */
@Composable
private fun VistaPrevia(e: Escritorio) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth(0.4f).aspectRatio(0.5f).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHigh).padding(8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            repeat(e.filas) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    repeat(e.columnas) {
                        Box(Modifier.weight(1f).padding(2.dp).aspectRatio(1f).clip(RoundedCornerShape(30)).background(c.primary.copy(alpha = 0.6f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Paso(titulo: String, valor: Int, rango: IntRange, alCambiar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = { alCambiar(valor - 1) }, enabled = valor > rango.first) { Text("−") }
        Text("$valor", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { alCambiar(valor + 1) }, enabled = valor < rango.last) { Text("+") }
    }
}

@Composable
private fun Deslizador(titulo: String, valor: Int, rango: IntRange, unidad: String, alCambiar: (Int) -> Unit) {
    Text("$titulo: $valor $unidad", style = MaterialTheme.typography.bodyLarge)
    Slider(
        value = valor.toFloat(),
        valueRange = rango.first.toFloat()..rango.last.toFloat(),
        onValueChange = { alCambiar(it.roundToInt()) },
    )
}

@Composable
private fun Interruptor(titulo: String, prendido: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = prendido, onCheckedChange = alCambiar)
    }
}

/** Un gesto: qué hace y, si es "Abrir una app", cuál. */
@Composable
private fun Gesto(lanzador: Lanzador, titulo: String, clave: String, accion: Accion, alElegir: (Accion) -> Unit) {
    var eligiendo by remember { mutableStateOf(false) }
    Eleccion(titulo, Accion.entries, accion, { it.texto }) {
        alElegir(it)
        if (it == Accion.APP && lanzador.escritorio.appsDeGestos[clave] == null) eligiendo = true
    }
    if (accion == Accion.APP) {
        val app = lanzador.escritorio.appsDeGestos[clave]?.let { lanzador.catalogo.buscar(it) }
        OutlinedButton(onClick = { eligiendo = true }) { Text(app?.let { "App: ${it.etiqueta}" } ?: "Elegir la app") }
    }
    if (eligiendo) {
        AlertDialog(
            onDismissRequest = { eligiendo = false },
            title = { Text(titulo) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(lanzador.catalogo.apps, key = { it.clave }) { a ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                val e = lanzador.escritorio
                                lanzador.cambiar(e.copy(appsDeGestos = e.appsDeGestos + (clave to a.clave)))
                                eligiendo = false
                            }.padding(vertical = 8.dp),
                        ) {
                            Image(a.icono, contentDescription = null, modifier = Modifier.size(32.dp))
                            Text(a.etiqueta, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { eligiendo = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun <T> Eleccion(titulo: String, opciones: List<T>, elegida: T, texto: (T) -> String, alElegir: (T) -> Unit) {
    Text(titulo, style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { o -> FilterChip(selected = o == elegida, onClick = { alElegir(o) }, label = { Text(texto(o)) }) }
    }
}
