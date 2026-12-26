@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.camstagdev.camstyling.temas

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.fondos.Fondos
import com.camstagdev.camstyling.fondos.Pantalla
import com.camstagdev.camstyling.fondos.textoDeIntervalo
import com.camstagdev.camstyling.panel.AjustesDelPanel
import com.camstagdev.camstyling.panel.Interruptores
import com.camstagdev.camstyling.panel.LadoDelPanel
import com.camstagdev.camstyling.panel.ServicioPanel
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.TarjetaPermiso
import com.camstagdev.camstyling.ui.Titulo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Elegir, importar y borrar temas; el panel en todo el teléfono; el paquete de íconos. */
@Composable
fun PantallaTemas(vecesAlFrente: Int, alVolver: () -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val actual = Temas.actual ?: remember { Temas.cargar(contexto) }
    val lista = remember(Temas.cambios, actual.id) { Temas.todos(contexto) }
    val paquetes = remember(vecesAlFrente) { PaqueteDeIconos.instalados(contexto) }
    val ajustes = remember { AjustesDelPanel(contexto) }
    var cambios by remember { mutableIntStateOf(0) }
    val servicio = remember(vecesAlFrente) { ServicioPanel.activo != null }
    val enTodo = remember(cambios) { ajustes.enTodoElTelefono }
    val lado = remember(cambios) { ajustes.lado }
    val atenuacion = remember(cambios) { ajustes.atenuacion }
    val dosPasos = remember(cambios) { ajustes.dosPasos }
    val botonesMini = remember(cambios, actual.id) { ajustes.interruptoresMini ?: actual.panel.mini.interruptores }
    val botonesPropios = remember(cambios) { ajustes.interruptoresMini != null }

    fun avisar(texto: String) = Toast.makeText(contexto, texto, Toast.LENGTH_LONG).show()

    // Editando un tema: el editor ocupa la pantalla y "atrás" vuelve aquí.
    var editando by rememberSaveable { mutableStateOf<String?>(null) }
    editando?.let { id ->
        BackHandler { editando = null }
        EditorTema(id, alVolver = { editando = null })
        return
    }

    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Temas.importar(contexto, uri) } }
            r.onSuccess { avisar("Tema \"${it.nombre}\" importado") }.onFailure { avisar(it.message ?: "No se pudo importar") }
        }
    }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { contexto.contentResolver.openOutputStream(uri).use { Temas.exportar(contexto, actual, it ?: error("No se pudo escribir")) } }
            }
            avisar(if (r.isSuccess) "Tema \"${actual.nombre}\" exportado" else r.exceptionOrNull()?.message ?: "No se pudo exportar")
        }
    }
    val plantilla = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        alcance.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { contexto.contentResolver.openOutputStream(uri).use { Temas.guardarPlantilla(contexto, it ?: error("No se pudo escribir")) } }
            }
            avisar(if (r.isSuccess) "Plantilla guardada: descomprímela, edita tema.json y vuelve a comprimir" else r.exceptionOrNull()?.message ?: "No se pudo")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Temas") },
                navigationIcon = { IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver") } },
            )
        },
    ) { margen ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(margen)) {
            item { Explicacion(Modulo.TEMAS.descripcion) }

            item { Titulo("Panel") }
            item {
                TarjetaPermiso(
                    titulo = "Panel en todas las apps",
                    explicacion = "En el inicio el panel baja siempre. Para que baje sobre cualquier app, prende \"Camstyling\" en " +
                        "Accesibilidad: solo dibuja una franja invisible arriba de la pantalla, no lee lo que hay en ella.",
                    concedido = servicio,
                    alConceder = { contexto.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                )
            }
            item {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Deslizar desde arriba abre el panel", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(checked = enTodo, onCheckedChange = { ajustes.enTodoElTelefono = it; cambios++ })
                    }
                    Explicacion("La otra parte de arriba sigue bajando la barra del sistema.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LadoDelPanel.entries.forEach { l ->
                            FilterChip(selected = l == lado, onClick = { ajustes.lado = l; cambios++ }, label = { Text(l.texto) })
                        }
                    }
                    Text("\"Atenuar más\": $atenuacion %", style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        value = atenuacion.toFloat(), valueRange = 20f..80f, steps = 11,
                        onValueChange = { ajustes.atenuacion = it.toInt(); cambios++ },
                    )
                    if (servicio) OutlinedButton(onClick = { ServicioPanel.activo?.abrirPanel() }) { Text("Probar el panel") }
                }
            }

            item {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Panel mini primero", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(checked = dosPasos, onCheckedChange = { ajustes.dosPasos = it; cambios++ })
                    }
                    Explicacion(
                        "Como en Android: deslizar un poco deja el panel a media pantalla con unos pocos botones, el brillo y las " +
                            "últimas notificaciones. Sigue bajando (o desliza otra vez) para verlo completo." +
                            if (actual.panel.mini.activo) "" else " El tema elegido lo tiene apagado.",
                    )
                    if (dosPasos) {
                        Text("Botones del mini (hasta ${AjustesMini.MAXIMO}), en el orden en que los toques", style = MaterialTheme.typography.bodyLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Interruptores.todos.values.forEach { i ->
                                val elegido = i.id in botonesMini
                                FilterChip(
                                    selected = elegido,
                                    enabled = elegido || botonesMini.size < AjustesMini.MAXIMO,
                                    onClick = {
                                        ajustes.interruptoresMini = if (elegido) botonesMini - i.id else botonesMini + i.id
                                        cambios++
                                    },
                                    label = { Text(i.nombre(contexto)) },
                                )
                            }
                        }
                        if (botonesPropios) {
                            OutlinedButton(onClick = { ajustes.interruptoresMini = null; cambios++ }) { Text("Usar los del tema") }
                        }
                    }
                }
            }

            item { BotonesDelPanel(ajustes, actual.panel.interruptores, cambios) { cambios++ } }

            item { Titulo("Efectos") }
            item {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vidrio", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(checked = Temas.vidrio, onCheckedChange = { Temas.ponerVidrio(contexto, it) })
                    }
                    Explicacion(
                        "Sirve con cualquier tema: el panel, sus tarjetas, el cajón, el dock y las carpetas se vuelven vidrio " +
                            "esmerilado. Se quedan los colores base del tema y sus íconos; las imágenes de fondo de esos " +
                            "contenedores no se usan mientras esté prendido." +
                            if (Vidrio.puedeDesenfocar) " Lo de atrás del panel y del cajón se desenfoca solo mientras los ves."
                            else " En este teléfono (Android 11 o menos) queda translúcido, sin desenfoque.",
                    )
                    if (Temas.vidrio) AjustesDelVidrio()
                }
            }

            item { Titulo("Temas") }
            item {
                Explicacion(
                    "\"Personalizar\" hace una copia del tema que puedes cambiar pieza por pieza: cada imagen, color, forma y la " +
                        "letra. El tema original queda igual.",
                )
            }
            items(lista, key = { it.id }) { t ->
                TarjetaTema(
                    t, elegido = t.id == actual.id,
                    alUsar = { Temas.elegir(contexto, t.id) },
                    alBorrar = { Temas.borrar(contexto, t.id) },
                    alPersonalizar = {
                        alcance.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { Temas.personalizar(contexto, t) } }
                            r.onSuccess { id ->
                                if (t.id == actual.id) Temas.elegir(contexto, id)
                                editando = id
                            }.onFailure { avisar(it.message ?: "No se pudo copiar el tema") }
                        }
                    },
                    alEditar = { editando = t.id },
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { importar.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) }) {
                        Text("Importar (.zip)")
                    }
                    OutlinedButton(onClick = { exportar.launch("${actual.id}.zip") }) { Text("Exportar el actual (.zip)") }
                    OutlinedButton(onClick = { plantilla.launch("mi-tema.zip") }) { Text("Guardar plantilla") }
                }
            }
            item {
                Explicacion(
                    "Un tema es una carpeta comprimida con un tema.json (colores, formas, letra, qué lleva el panel y en qué " +
                        "orden) y, si quiere, imágenes y letras. La plantilla trae el tema de la app y la guía para hacer uno.",
                )
            }

            item { Titulo("Fondo de pantalla") }
            item {
                Tarjeta {
                    val carpetas = remember(CarpetasDeFondo.cambios) { CarpetasDeFondo(contexto) }
                    val porHora = remember(actual, CarpetasDeFondo.cambios) { FondosDelTema.porHora(contexto, actual) }
                    val fija = remember(actual, CarpetasDeFondo.cambios) { carpetas.carpeta(actual.id, CarpetasDeFondo.FIJO) }
                    if (porHora) {
                        val ahora = remember(vecesAlFrente) { FondosDelTema.parteActual(actual) }
                        val fh = actual.inicio.fondosPorHora
                        Text("Fondos por hora del tema", style = MaterialTheme.typography.titleMedium)
                        ParteDelDia.entries.forEach { p ->
                            val f = fh.franjas[p]
                            val deCarpeta = carpetas.carpeta(actual.id, p.clave) != null
                            Text(
                                "${p.nombre}: desde las ${FondosPorHora.textoDe(f?.desde ?: p.desdePorDefecto)}" +
                                    (if (deCarpeta) " (fotos de una carpeta)" else if (f?.imagen == null) " (sin imagen)" else "") +
                                    (if (p == ahora) " · ahora" else ""),
                            )
                        }
                    } else if (fija != null) {
                        Text("Fotos de una carpeta", style = MaterialTheme.typography.titleMedium)
                        Text("Cambian ${textoDeIntervalo(carpetas.horas).lowercase()}, ${carpetas.orden.texto.lowercase()}.")
                    }
                    Explicacion(
                        "Todo lo del fondo se cambia en Editar (con Personalizar si el tema no es tuyo): una imagen o una carpeta " +
                            "de fotos que van cambiando, para el fondo fijo o para la mañana, la tarde y la noche.",
                    )
                    if (porHora || fija != null) {
                        OutlinedButton(onClick = {
                            alcance.launch {
                                val r = withContext(Dispatchers.IO) { runCatching { FondosDelTema.aplicar(contexto, forzar = true) } }
                                avisar(if (r.getOrNull() != null) "Fondo puesto" else "No se pudo poner el fondo")
                            }
                        }) { Text("Poner el de ahora") }
                    }
                }
            }

            item { Titulo("Íconos") }
            item {
                Tarjeta {
                    Explicacion("Un paquete de íconos instalado (de los que sirven para Nova) en lugar de los de cada app.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = Temas.paqueteIconos == null, onClick = { Temas.elegirPaquete(contexto, null) }, label = { Text("Los del tema") })
                        FilterChip(selected = Temas.paqueteIconos == "", onClick = { Temas.elegirPaquete(contexto, "") }, label = { Text("Los de cada app") })
                        paquetes.forEach { (p, nombre) ->
                            FilterChip(selected = Temas.paqueteIconos == p, onClick = { Temas.elegirPaquete(contexto, p) }, label = { Text(nombre) })
                        }
                    }
                    if (paquetes.isEmpty()) Explicacion("No hay paquetes de íconos instalados.")
                }
            }

            item { Titulo("Estilo del sistema") }
            item {
                Tarjeta {
                    Explicacion(
                        "Los temas cambian Camstyling (inicio, cajón, panel y estas pantallas). La letra, la forma de los íconos y " +
                            "los colores del resto del teléfono los pone Android: salen del fondo (Material You, cambia con " +
                            "cada fondo nuevo) y Motorola deja elegirlos en \"Fondo de pantalla y estilo\". El tamaño de letra está en Pantalla.",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            runCatching {
                                contexto.startActivity(
                                    Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Fondo y estilo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }) { Text("Fondo y estilo") }
                        OutlinedButton(onClick = {
                            contexto.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("Pantalla") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaTema(t: Tema, elegido: Boolean, alUsar: () -> Unit, alBorrar: () -> Unit, alPersonalizar: () -> Unit, alEditar: () -> Unit) {
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.nombre, style = MaterialTheme.typography.titleMedium)
                if (t.autor.isNotBlank()) Explicacion("de ${t.autor}")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(t.colores.fondoPanel, t.colores.tarjeta, t.colores.apagado, t.colores.encendido, t.colores.acento).forEach { Muestra(it) }
            }
        }
        if (t.descripcion.isNotBlank()) Explicacion(t.descripcion)
        // La muestra va con la letra del tema, para ver que se aplica antes de usarlo.
        val letra = remember(t) { familia(t) }
        val nombreLetra = remember(t) { nombreDeLetra(t) }
        Text("Aa Bb 123 · Letra: $nombreLetra", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = letra))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (elegido) OutlinedButton(onClick = {}, enabled = false) { Text("En uso") }
            else FilledTonalButton(onClick = alUsar) { Text("Usar") }
            if (t.id != Temas.PREDETERMINADO) OutlinedButton(onClick = alBorrar) { Text("Borrar") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Los personalizados se editan directo; los demás se copian primero para no perder el original.
            if (t.id.contains("-custom")) OutlinedButton(onClick = alEditar) { Text("Editar") }
            OutlinedButton(onClick = alPersonalizar) { Text("Personalizar") }
        }
        // El fondo de pantalla del tema no se pone solo: cambiarlo es decisión de quien lo usa.
        // Si el tema tiene fondos por hora, se pone el de la parte del día de ahora: el color del texto
        // del inicio sigue a esa parte, y con el fondo fijo (claro) de noche la hora no se leía.
        val porHora = t.inicio.fondosPorHora
        val dePorHora = if (porHora.enUso) t.archivo(porHora.franjas[FondosDelTema.parteActual(t)]?.imagen) else null
        (dePorHora ?: t.archivo(t.inicio.fondoPantalla))?.let { archivo ->
            val contexto = LocalContext.current
            val alcance = rememberCoroutineScope()
            OutlinedButton(onClick = {
                alcance.launch {
                    val r = withContext(Dispatchers.IO) {
                        runCatching {
                            // El tema en uso lo pone por FondosDelTema, que anota cuál quedó y sigue cambiándolo
                            // (por hora o con las fotos de una carpeta).
                            if (elegido && FondosDelTema.controlaElFondo(contexto) && FondosDelTema.aplicar(contexto, forzar = true) != null) Unit
                            else Fondos.poner(contexto, Uri.fromFile(archivo), Pantalla.LAS_DOS)
                        }
                    }
                    Toast.makeText(contexto, if (r.isSuccess) "Fondo del tema puesto" else "No se pudo poner el fondo", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Poner su fondo de pantalla") }
        }
    }
}

@Composable
private fun Muestra(color: Color) {
    Box(Modifier.size(22.dp).clip(CircleShape).background(color).border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape))
}


/**
 * El orden de los botones del panel completo: subir, bajar o esconder cada
 * uno. Van por páginas de columnas x filas, como en el panel.
 */
@Composable
private fun BotonesDelPanel(ajustes: AjustesDelPanel, delTema: List<String>, cambios: Int, alCambiar: () -> Unit) {
    val contexto = LocalContext.current
    val tema = Temas.actual
    val porPagina = (tema?.panel?.columnas ?: 4) * (tema?.panel?.filas ?: 2)
    val orden = remember(cambios, delTema) { ((ajustes.ordenInterruptores ?: delTema) + Interruptores.todos.keys).distinct().filter { it in Interruptores.todos } }
    val ocultos = remember(cambios) { ajustes.interruptoresOcultos }
    val propios = remember(cambios) { ajustes.ordenInterruptores != null || ocultos.isNotEmpty() }

    fun mover(desde: Int, hasta: Int) {
        if (hasta !in orden.indices) return
        ajustes.ordenInterruptores = orden.toMutableList().apply { add(hasta, removeAt(desde)) }
        alCambiar()
    }

    Tarjeta {
        Text("Botones del panel", style = MaterialTheme.typography.titleMedium)
        Explicacion("Van de a $porPagina por página: los primeros salen apenas bajas el panel. Sube los que más usas y esconde los que no.")
        var visibles = 0
        orden.forEachIndexed { n, id ->
            val i = Interruptores.todos.getValue(id)
            val escondido = id in ocultos
            if (!escondido) {
                if (visibles % porPagina == 0) {
                    Text("Página ${visibles / porPagina + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                visibles++
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    i.icono(contexto), contentDescription = null,
                    tint = if (escondido) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    i.nombre(contexto), Modifier.weight(1f).padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (escondido) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = { mover(n, n - 1) }, enabled = n > 0) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Subir") }
                IconButton(onClick = { mover(n, n + 1) }, enabled = n < orden.lastIndex) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Bajar") }
                IconButton(onClick = {
                    ajustes.interruptoresOcultos = if (escondido) ocultos - id else ocultos + id
                    alCambiar()
                }) {
                    Icon(if (escondido) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = if (escondido) "Mostrar" else "Esconder")
                }
            }
        }
        if (propios) {
            OutlinedButton(onClick = { ajustes.ordenInterruptores = null; ajustes.interruptoresOcultos = emptySet(); alCambiar() }) {
                Text("Volver al orden del tema")
            }
        }
    }
}

/** Cuánto esmerilado y en qué partes; "Restablecer" vuelve al de siempre (todo, intensidad media). */
@Composable
private fun AjustesDelVidrio() {
    val contexto = LocalContext.current
    val a = Temas.ajustesVidrio
    // El deslizador se mueve suelto y se guarda al soltarlo (aplicarlo relee el tema).
    var intensidad by remember(a.intensidad) { mutableFloatStateOf(a.intensidad.toFloat()) }
    Text("Esmerilado: ${intensidad.toInt()} %", style = MaterialTheme.typography.bodyLarge)
    Slider(
        value = intensidad, valueRange = 0f..100f, steps = 19,
        onValueChange = { intensidad = it },
        onValueChangeFinished = { Temas.ponerAjustesVidrio(contexto, a.copy(intensidad = intensidad.toInt())) },
    )
    Explicacion("Menos: casi transparente y poco desenfoque. Más: lechoso y muy desenfocado.")
    Text("Dónde se usa", style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ParteVidrio.entries.forEach { p ->
            val elegida = p in a.partes
            FilterChip(
                selected = elegida,
                onClick = { Temas.ponerAjustesVidrio(contexto, a.copy(partes = if (elegida) a.partes - p else a.partes + p)) },
                label = { Text(p.nombre) },
                // Con un chulito y el color del acento, para que se note cuáles están prendidas.
                leadingIcon = if (elegida) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
    Explicacion(
        "Una parte sin vidrio se ve como la hace el tema: con su imagen o, si el tema no la trae, con su color. " +
            "\"Fondo de los íconos del tema\" solo se nota si el tema trae fondo para sus íconos.",
    )
    if (!a.esElDeSiempre) {
        OutlinedButton(onClick = { Temas.ponerAjustesVidrio(contexto, AjustesVidrio()) }) { Text("Restablecer el vidrio") }
    }
}
