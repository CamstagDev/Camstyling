@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.camstagdev.camstyling.temas

import android.net.Uri
import android.webkit.MimeTypeMap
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.panel.Interruptores
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.Titulo
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

/** Un color del tema que se puede cambiar: su clave en tema.json, su nombre y dónde leerlo. */
private class ColorEditable(val clave: String, val nombre: String, val de: (Colores) -> Color)

private val COLORES = listOf(
    ColorEditable("acento", "Acento (botones, enlaces)") { it.acento },
    ColorEditable("sobreAcento", "Texto sobre el acento") { it.sobreAcento },
    ColorEditable("fondo", "Fondo de las pantallas") { it.fondo },
    ColorEditable("texto", "Texto") { it.texto },
    ColorEditable("textoSuave", "Texto secundario") { it.textoSuave },
    ColorEditable("tarjeta", "Tarjetas") { it.tarjeta },
    ColorEditable("tarjetaAlta", "Filas dentro de tarjetas") { it.tarjetaAlta },
    ColorEditable("error", "Error") { it.error },
    ColorEditable("fondoPanel", "Fondo del panel") { it.fondoPanel },
    ColorEditable("encendido", "Botón prendido y barras llenas") { it.encendido },
    ColorEditable("sobreEncendido", "Ícono del botón prendido") { it.sobreEncendido },
    ColorEditable("apagado", "Botón apagado y barras vacías") { it.apagado },
    ColorEditable("sobreApagado", "Ícono del botón apagado") { it.sobreApagado },
    ColorEditable("textoInicio", "Hora y nombres del inicio") { it.textoInicio },
    ColorEditable("dock", "Fondo del dock") { it.dock },
    ColorEditable("cajon", "Fondo del cajón") { it.cajon },
    ColorEditable("punto", "Punto de notificación") { it.punto },
    ColorEditable("sobrePunto", "Número del punto") { it.sobrePunto },
    ColorEditable("carpeta", "Ícono de las carpetas") { it.carpeta },
    ColorEditable("carpetaAbierta", "Carpeta abierta") { it.carpetaAbierta },
)

/** Una imagen del tema: dónde va en tema.json ("inicio" > "calcomania") y qué es. */
private class ImagenEditable(val seccion: String, val clave: String, val nombre: String, val explicacion: String)

private val IMAGENES = listOf(
    ImagenEditable("inicio", "fondoPantalla", "Fondo de pantalla", "Vertical 9:16. Se pone con el botón de Temas."),
    ImagenEditable("inicio", "calcomania", "Calcomanía del reloj", "Cuadrada, con fondo transparente."),
    ImagenEditable("inicio", "fondoDock", "Fondo del dock", "Franja 4:1."),
    ImagenEditable("inicio", "fondoCajon", "Fondo del cajón", "Vertical 9:16, suave."),
    ImagenEditable("panel", "imagenFondo", "Fondo del panel", "Vertical 3:4, suave."),
    ImagenEditable("panel", "adorno", "Adorno del panel", "Franja 4:1, con fondo transparente."),
    ImagenEditable("iconos", "fondoCarpeta", "Fondo de las carpetas", "Cuadrada."),
)

/**
 * Edita un tema importado o personalizado, pieza por pieza: colores,
 * formas, letra, imágenes, el panel y el inicio. Cada cambio se guarda en
 * su tema.json al momento y, si es el tema en uso, se ve enseguida.
 */
@Composable
fun EditorTema(id: String, alVolver: () -> Unit) {
    val contexto = LocalContext.current
    val dir = remember(id) { Temas.carpetaDe(contexto, id) }
    if (dir == null) {
        alVolver()
        return
    }
    val json = remember(id) { JSONObject(File(dir, "tema.json").readText().removePrefix("\uFEFF")) }
    var version by remember { mutableIntStateOf(0) }
    val tema = remember(version) { Tema.deJson(json.toString(), dir) }
    var editandoColor by remember { mutableStateOf<ColorEditable?>(null) }
    var imagenPedida by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun guardar() {
        runCatching { Temas.guardar(contexto, id, json) }
            .onFailure { Toast.makeText(contexto, it.message ?: "No se pudo guardar", Toast.LENGTH_SHORT).show() }
        version++
    }

    fun seccion(nombre: String): JSONObject = json.optJSONObject(nombre) ?: JSONObject().also { json.put(nombre, it) }

    /** Copia un archivo elegido dentro del tema y devuelve su ruta ("imagenes/x-123.png"). */
    fun copiar(uri: Uri, carpeta: String, nombre: String, extensionPorDefecto: String): String? = runCatching {
        val tipo = contexto.contentResolver.getType(uri)
        val ext = tipo?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) } ?: extensionPorDefecto
        val ruta = "$carpeta/$nombre-${System.currentTimeMillis()}.$ext"
        val destino = File(dir, ruta).apply { parentFile?.mkdirs() }
        contexto.contentResolver.openInputStream(uri).use { entrada ->
            requireNotNull(entrada) { "No se pudo leer el archivo" }
            destino.outputStream().use { entrada.copyTo(it) }
        }
        ruta
    }.getOrNull()

    val elegirImagen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val (sec, clave) = imagenPedida ?: return@rememberLauncherForActivityResult
        imagenPedida = null
        if (uri == null) return@rememberLauncherForActivityResult
        val ruta = copiar(uri, "imagenes", clave.replace('.', '-'), "png") ?: return@rememberLauncherForActivityResult
        if (sec == "panel.iconosInterruptores") {
            val p = seccion("panel")
            (p.optJSONObject("iconosInterruptores") ?: JSONObject().also { p.put("iconosInterruptores", it) }).put(clave, ruta)
        } else {
            seccion(sec).put(clave, ruta)
        }
        guardar()
    }
    val elegirLetra = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ruta = copiar(uri, "letras", "letra", "ttf") ?: return@rememberLauncherForActivityResult
        seccion("letra").put("familia", ruta)
        guardar()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Editar: ${tema.nombre}") },
                navigationIcon = { IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver") } },
            )
        },
    ) { margen ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(margen)) {
            item {
                Explicacion(
                    "Cada cambio se guarda solo. Si este es el tema en uso, lo ves al volver al inicio o al bajar el panel.",
                )
            }

            item {
                Tarjeta {
                    var nombre by remember(id) { mutableStateOf(tema.nombre) }
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { json.put("nombre", nombre.ifBlank { id }); guardar() }) { Text("Guardar nombre") }
                }
            }

            item { Titulo("Imágenes") }
            items(IMAGENES.size) { i ->
                val im = IMAGENES[i]
                val ruta = json.optJSONObject(im.seccion)?.let { it.textoONulo(im.clave) }
                FilaImagen(
                    tema = tema, nombre = im.nombre, explicacion = im.explicacion, ruta = ruta, version = version,
                    alCambiar = { imagenPedida = im.seccion to im.clave; elegirImagen.launch(arrayOf("image/*")) },
                    alQuitar = { json.optJSONObject(im.seccion)?.put(im.clave, JSONObject.NULL); guardar() },
                )
            }
            item {
                Tarjeta {
                    Text("Íconos de los botones del panel", style = MaterialTheme.typography.titleMedium)
                    Explicacion("Una imagen propia para cada botón (cuadrada, con fondo transparente). Los que no tengan usan su ícono normal.")
                    val propios = json.optJSONObject("panel")?.optJSONObject("iconosInterruptores")
                    Interruptores.todos.values.forEach { b ->
                        val ruta = propios?.textoONulo(b.id)
                        FilaImagen(
                            tema = tema, nombre = b.nombre(contexto), explicacion = null, ruta = ruta, version = version,
                            alCambiar = { imagenPedida = "panel.iconosInterruptores" to b.id; elegirImagen.launch(arrayOf("image/*")) },
                            alQuitar = { propios?.remove(b.id); guardar() },
                        )
                    }
                }
            }

            item { Titulo("Colores") }
            item {
                Tarjeta {
                    Explicacion("Toca un color para cambiarlo.")
                    COLORES.forEach { c ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { editandoColor = c }.padding(vertical = 6.dp),
                        ) {
                            Muestra(c.de(tema.colores), 28)
                            Spacer(Modifier.width(12.dp))
                            Text(c.nombre, Modifier.weight(1f))
                            Text(hex(c.de(tema.colores)), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item { Titulo("Formas") }
            item {
                Tarjeta {
                    val f = tema.formas
                    listOf(
                        Triple("panel", "Esquinas del panel", f.panel), Triple("tarjeta", "Esquinas de las tarjetas", f.tarjeta),
                        Triple("interruptor", "Esquinas de los botones", f.interruptor), Triple("barra", "Esquinas de las barras", f.barra),
                        Triple("dock", "Esquinas del dock", f.dock),
                    ).forEach { (clave, nombre, valor) ->
                        Deslizador(nombre, valor, 0, 60, "dp") { seccion("formas").put(clave, it); guardar() }
                    }
                    Deslizador("Carpetas (50 = círculo)", f.carpeta, 0, 50, "%") { seccion("formas").put("carpeta", it); guardar() }
                    Text("Forma de los íconos de las apps", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(null to "Como vienen", "circulo" to "Círculo", "redondeado" to "Redondeado", "cuadrado" to "Cuadrado", "gota" to "Gota")
                            .forEach { (v, t) ->
                                FilterChip(selected = tema.iconos.forma == v, onClick = { seccion("iconos").put("forma", v ?: JSONObject.NULL); guardar() }, label = { Text(t) })
                            }
                    }
                }
            }

            item { Titulo("Letra") }
            item {
                Tarjeta {
                    Text("Letra: ${nombreDeLetra(tema)}", style = MaterialTheme.typography.bodyLarge.copy(fontFamily = familia(tema)))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono").forEach { (v, t) ->
                            FilterChip(selected = tema.letra.familia == v, onClick = { seccion("letra").put("familia", v); guardar() }, label = { Text(t) })
                        }
                        FilterChip(
                            selected = tema.letra.familia !in listOf("sans", "serif", "mono"),
                            onClick = { elegirLetra.launch(arrayOf("font/*", "application/x-font-ttf", "application/octet-stream")) },
                            label = { Text("Un archivo (.ttf/.otf)") },
                        )
                    }
                    Deslizador("Tamaño", (tema.letra.escala * 100).roundToInt(), 70, 150, "%") {
                        seccion("letra").put("escala", it / 100.0); guardar()
                    }
                }
            }

            item { Titulo("Inicio") }
            item {
                Tarjeta {
                    val ini = tema.inicio
                    Deslizador("Tamaño de la hora", ini.tamanoReloj, 24, 120, "") { seccion("inicio").put("tamanoReloj", it); guardar() }
                    Interruptor("Sombra bajo la hora y los nombres", ini.sombraTexto) { seccion("inicio").put("sombraTexto", it); guardar() }
                    Deslizador("Tamaño de la calcomanía", ini.tamanoCalcomania, 32, 240, "dp") { seccion("inicio").put("tamanoCalcomania", it); guardar() }
                    Text("Calcomanía", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(LadoCalcomania.ARRIBA to "Arriba", LadoCalcomania.ABAJO to "Abajo", LadoCalcomania.IZQUIERDA to "Izquierda", LadoCalcomania.DERECHA to "Derecha")
                            .forEach { (v, t) ->
                                FilterChip(selected = ini.ladoCalcomania == v, onClick = { seccion("inicio").put("ladoCalcomania", v.name.lowercase()); guardar() }, label = { Text(t) })
                            }
                    }
                }
            }

            item { Titulo("Panel") }
            item {
                Tarjeta {
                    val p = tema.panel
                    Deslizador("Botones por fila", p.columnas, 2, 6, "") { seccion("panel").put("columnas", it); guardar() }
                    Interruptor("Nombre bajo cada botón", p.nombresInterruptores) { seccion("panel").put("nombresInterruptores", it); guardar() }
                    Deslizador("Desenfoque detrás", p.desenfoque, 0, 80, "dp") { seccion("panel").put("desenfoque", it); guardar() }
                    Deslizador("Alto del adorno", p.altoAdorno, 24, 240, "dp") { seccion("panel").put("altoAdorno", it); guardar() }
                    Text("Brillo y volumen", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(EstiloBrillo.GRUESO to "Grueso", EstiloBrillo.BARRA to "Barra", EstiloBrillo.MINIMO to "Mínimo").forEach { (v, t) ->
                            FilterChip(selected = p.estiloBrillo == v, onClick = { seccion("panel").put("estiloBrillo", v.name.lowercase()); guardar() }, label = { Text(t) })
                        }
                    }
                    Text("Batería", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(EstiloBateria.BARRA to "Barra", EstiloBateria.ANILLO to "Anillo", EstiloBateria.TEXTO to "Texto").forEach { (v, t) ->
                            FilterChip(selected = p.estiloBateria == v, onClick = { seccion("panel").put("estiloBateria", v.name.lowercase()); guardar() }, label = { Text(t) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editandoColor?.let { c ->
        DialogoColor(
            nombre = c.nombre,
            inicial = c.de(tema.colores),
            alCancelar = { editandoColor = null },
            alAceptar = { color ->
                seccion("colores").put(c.clave, hex(color))
                editandoColor = null
                guardar()
            },
        )
    }
}

@Composable
private fun FilaImagen(tema: Tema, nombre: String, explicacion: String?, ruta: String?, version: Int, alCambiar: () -> Unit, alQuitar: () -> Unit) {
    val imagen = remember(ruta, version) { imagenDelTema(tema, ruta, maximo = 256) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Color.Gray.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            if (imagen != null) Image(imagen, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp))
            else Text("—")
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(nombre, style = MaterialTheme.typography.bodyLarge)
            if (explicacion != null) Text(explicacion, style = MaterialTheme.typography.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End) {
            FilledTonalButton(onClick = alCambiar) { Text(if (imagen == null) "Poner" else "Cambiar") }
            if (ruta != null) TextButton(onClick = alQuitar) { Text("Quitar") }
        }
    }
}

@Composable
private fun Deslizador(nombre: String, valor: Int, desde: Int, hasta: Int, unidad: String, alSoltar: (Int) -> Unit) {
    var v by remember(valor) { mutableFloatStateOf(valor.toFloat()) }
    Text("$nombre: ${v.roundToInt()}$unidad", style = MaterialTheme.typography.bodyLarge)
    Slider(
        value = v, valueRange = desde.toFloat()..hasta.toFloat(),
        onValueChange = { v = it }, onValueChangeFinished = { alSoltar(v.roundToInt()) },
    )
}

@Composable
private fun Interruptor(nombre: String, valor: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = valor, onCheckedChange = alCambiar)
    }
}

@Composable
private fun Muestra(color: Color, lado: Int) {
    Box(Modifier.size(lado.dp).clip(CircleShape).background(color).border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape))
}

/** Un selector de color: tono, saturación, brillo y transparencia, o el código "#AARRGGBB". */
@Composable
private fun DialogoColor(nombre: String, inicial: Color, alCancelar: () -> Unit, alAceptar: (Color) -> Unit) {
    val hsv = remember(inicial) { FloatArray(3).also { android.graphics.Color.colorToHSV(inicial.toArgb(), it) } }
    var tono by remember { mutableFloatStateOf(hsv[0]) }
    var saturacion by remember { mutableFloatStateOf(hsv[1]) }
    var brillo by remember { mutableFloatStateOf(hsv[2]) }
    var alfa by remember { mutableFloatStateOf(inicial.alpha) }
    val color = Color(android.graphics.Color.HSVToColor((alfa * 255).roundToInt(), floatArrayOf(tono, saturacion, brillo)))
    var codigo by remember { mutableStateOf(hex(inicial)) }

    fun desdeCodigo(t: String) {
        val limpio = t.removePrefix("#")
        val v = limpio.toLongOrNull(16) ?: return
        val argb = when (limpio.length) {
            6 -> (0xFF000000 or v).toInt()
            8 -> v.toInt()
            else -> return
        }
        val c = FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
        tono = c[0]; saturacion = c[1]; brillo = c[2]; alfa = ((argb ushr 24) and 0xFF) / 255f
    }

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(nombre) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).background(color).border(1.dp, Color.Gray, RoundedCornerShape(12.dp)))
                Text("Tono")
                Slider(value = tono, valueRange = 0f..360f, onValueChange = { tono = it; codigo = hex(colorDe(tono, saturacion, brillo, alfa)) })
                Text("Intensidad")
                Slider(value = saturacion, onValueChange = { saturacion = it; codigo = hex(colorDe(tono, saturacion, brillo, alfa)) })
                Text("Brillo")
                Slider(value = brillo, onValueChange = { brillo = it; codigo = hex(colorDe(tono, saturacion, brillo, alfa)) })
                Text("Opacidad")
                Slider(value = alfa, onValueChange = { alfa = it; codigo = hex(colorDe(tono, saturacion, brillo, alfa)) })
                OutlinedTextField(
                    value = codigo, onValueChange = { codigo = it; desdeCodigo(it.trim()) },
                    label = { Text("Código (#RRGGBB o #AARRGGBB)") }, singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { alAceptar(color) }) { Text("Listo") } },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } },
    )
}

private fun colorDe(tono: Float, saturacion: Float, brillo: Float, alfa: Float) =
    Color(android.graphics.Color.HSVToColor((alfa * 255).roundToInt(), floatArrayOf(tono, saturacion, brillo)))

/** "#RRGGBB" si es sólido, "#AARRGGBB" si tiene transparencia. */
private fun hex(c: Color): String {
    val argb = c.toArgb()
    return if ((argb ushr 24) == 0xFF) "#%06X".format(argb and 0xFFFFFF) else "#%08X".format(argb)
}
