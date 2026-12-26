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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.camstagdev.camstyling.fondos.Fondos
import com.camstagdev.camstyling.fondos.INTERVALOS
import com.camstagdev.camstyling.fondos.Orden
import com.camstagdev.camstyling.fondos.textoDeIntervalo
import com.camstagdev.camstyling.lanzador.Personalizados
import com.camstagdev.camstyling.panel.Interruptores
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.Titulo
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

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
    ColorEditable("fondoIcono", "Fondo de los íconos del tema (si no hay imagen)") { it.fondoIcono ?: Color.Transparent },
)

/** Una imagen del tema: dónde va en tema.json ("inicio" > "calcomania") y qué es. */
private class ImagenEditable(val seccion: String, val clave: String, val nombre: String, val explicacion: String)

private val IMAGENES = listOf(
    ImagenEditable("inicio", "calcomania", "Calcomanía del reloj", "Cuadrada, con fondo transparente."),
    ImagenEditable("inicio", "fondoDock", "Fondo del dock", "Franja 4:1."),
    ImagenEditable("inicio", "fondoCajon", "Fondo del cajón", "Vertical 9:16, suave."),
    ImagenEditable("panel", "imagenFondo", "Fondo del panel", "Vertical 3:4, suave."),
    ImagenEditable("panel", "adorno", "Adorno del panel", "Franja 4:1, con fondo transparente."),
    ImagenEditable("iconos", "fondoCarpeta", "Fondo de las carpetas", "Cuadrada."),
    ImagenEditable("iconos", "fondoIcono", "Fondo de los íconos del tema", "Cuadrada, con fondo transparente. Va detrás de los íconos de apps del tema (que entonces van sin fondo). Con el vidrio no se usa."),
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
    /** El color que se está eligiendo: dónde va en tema.json, su nombre y el de ahora. */
    var editandoColor by remember { mutableStateOf<Triple<List<String>, String, Color>?>(null) }
    /** Dónde va la imagen que se está eligiendo, como camino en tema.json (["panel", "adorno"]). */
    var imagenPedida by remember { mutableStateOf<List<String>?>(null) }
    /** Qué letra se está eligiendo de un archivo: "familia", "titulos" o "reloj". */
    var letraPedida by remember { mutableStateOf("familia") }
    /** La parte del día a la que se le está cambiando la hora. */
    var horaPedida by remember { mutableStateOf<ParteDelDia?>(null) }
    /** Qué grupos largos están abiertos. */
    var abiertos by remember { mutableStateOf(setOf<String>()) }
    fun alternar(grupo: String) { abiertos = if (grupo in abiertos) abiertos - grupo else abiertos + grupo }

    fun guardar() {
        runCatching { Temas.guardar(contexto, id, json) }
            .onFailure { Toast.makeText(contexto, it.message ?: "No se pudo guardar", Toast.LENGTH_SHORT).show() }
        version++
    }

    fun seccion(nombre: String): JSONObject = json.optJSONObject(nombre) ?: JSONObject().also { json.put(nombre, it) }

    /**
     * Pone [valor] en un camino de tema.json (["panel", "iconosInterruptores", "wifi", "encendido"]),
     * creando lo que falte. Un botón con una sola imagen pasa a tener las dos; una lista de niveles,
     * a un objeto {"0": ..., "4": ...}.
     */
    fun ponerEn(camino: List<String>, valor: Any) {
        var o = json
        camino.dropLast(1).forEach { k ->
            o = when (val v = o.opt(k)) {
                is JSONObject -> v
                is String -> JSONObject().put("encendido", v).put("apagado", v).also { o.put(k, it) }
                is JSONArray -> JSONObject().also { n -> (0 until v.length()).forEach { i -> if (!v.isNull(i)) n.put(i.toString(), v.get(i)) }; o.put(k, n) }
                else -> JSONObject().also { o.put(k, it) }
            }
        }
        o.put(camino.last(), valor)
    }

    /** Lo que hay en un camino de tema.json, como texto (o null). */
    fun leerDe(camino: List<String>): String? {
        var v: Any? = json
        camino.forEach { k ->
            v = when (val actual = v) {
                is JSONObject -> actual.opt(k)
                is JSONArray -> k.toIntOrNull()?.let { actual.opt(it) }
                // Un botón con una sola imagen: la misma prendido y apagado.
                is String -> if (k == "encendido" || k == "apagado") actual else null
                else -> null
            }
        }
        return (v as? String)?.takeIf { it.isNotBlank() }
    }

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
        val camino = imagenPedida ?: return@rememberLauncherForActivityResult
        imagenPedida = null
        if (uri == null) return@rememberLauncherForActivityResult
        val nombre = camino.drop(1).joinToString("-").filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        val ruta = copiar(uri, "imagenes", nombre, "png") ?: return@rememberLauncherForActivityResult
        ponerEn(camino, ruta)
        guardar()
    }
    val elegirLetra = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ruta = copiar(uri, "letras", "letra-$letraPedida", "ttf") ?: return@rememberLauncherForActivityResult
        seccion("letra").put(letraPedida, ruta)
        guardar()
    }

    /** Copia al tema los íconos propios de las apps (los de "Cambiar ícono y nombre"), para que viajen en el .zip. */
    fun copiarIconosPropios(): Int {
        val propios = Personalizados(contexto).iconosDeApps()
        if (propios.isEmpty()) return 0
        val iconos = seccion("iconos")
        val apps = iconos.optJSONObject("apps") ?: JSONObject().also { iconos.put("apps", it) }
        var n = 0
        propios.forEach { (paquete, archivo) ->
            val ruta = "iconos/$paquete.png"
            if (runCatching { archivo.copyTo(File(dir, ruta).apply { parentFile?.mkdirs() }, overwrite = true) }.isSuccess) {
                apps.put(paquete, ruta)
                n++
            }
        }
        guardar()
        return n
    }

    // Las carpetas de fotos de los fondos: son de este teléfono, se guardan aparte del tema.
    val carpetas = remember(CarpetasDeFondo.cambios) { CarpetasDeFondo(contexto) }
    /** La parte del fondo ("fijo", "manana"...) a la que se le está eligiendo carpeta. */
    var carpetaPedida by remember { mutableStateOf<String?>(null) }
    val elegirCarpeta = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        val parte = carpetaPedida ?: return@rememberLauncherForActivityResult
        carpetaPedida = null
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { carpetas.poner(id, parte, uri) }
            .onFailure { Toast.makeText(contexto, "No se pudo usar esa carpeta", Toast.LENGTH_SHORT).show() }
        // Si es el tema en uso, la primera foto se pone enseguida.
        if (Temas.cargar(contexto).id == id) FondosDelTema.programar(contexto, forzar = true)
    }

    /** En lugar de la imagen, una carpeta de fotos que van cambiando: su nombre, cuántas tiene y los botones. */
    @Composable
    fun CarpetaDe(parte: String) {
        val carpeta = carpetas.carpeta(id, parte)
        var detalle by remember(carpeta) { mutableStateOf<String?>(null) }
        LaunchedEffect(carpeta) {
            if (carpeta == null) return@LaunchedEffect
            detalle = withContext(Dispatchers.IO) {
                val nombre = Fondos.nombreDeCarpeta(contexto, carpeta) ?: "Carpeta"
                val cuantas = Fondos.imagenes(contexto, carpeta).size
                "$nombre · " + if (cuantas == 1) "1 foto" else "$cuantas fotos"
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (carpeta == null) "O fotos de una carpeta" else "Fotos de ${detalle ?: "…"} (en vez de la imagen)",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { carpetaPedida = parte; elegirCarpeta.launch(carpeta) }) {
                Text(if (carpeta == null) "Elegir carpeta" else "Cambiar")
            }
            if (carpeta != null) {
                TextButton(onClick = {
                    carpetas.poner(id, parte, null)
                    if (Temas.cargar(contexto).id == id) FondosDelTema.programar(contexto, forzar = true)
                }) { Text("Quitar") }
            }
        }
    }

    /** Una fila de imagen para un camino de tema.json. */
    @Composable
    fun Imagen(camino: List<String>, nombre: String, explicacion: String? = null) {
        FilaImagen(
            tema = tema, nombre = nombre, explicacion = explicacion, ruta = leerDe(camino), version = version,
            alCambiar = { imagenPedida = camino; elegirImagen.launch(arrayOf("image/*")) },
            alQuitar = { ponerEn(camino, JSONObject.NULL); guardar() },
        )
    }

    /** Un grupo que se abre y se cierra, para que las listas largas no tapen todo. */
    @Composable
    fun Grupo(clave: String, titulo: String, explicacion: String, contenido: @Composable () -> Unit) {
        Tarjeta {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { alternar(clave) },
            ) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(if (clave in abiertos) "Cerrar" else "Abrir", color = MaterialTheme.colorScheme.primary)
            }
            Explicacion(explicacion)
            if (clave in abiertos) contenido()
        }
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
                Imagen(listOf(im.seccion, im.clave), im.nombre, im.explicacion)
            }
            item {
                Grupo(
                    "botones", "Íconos de los botones del panel",
                    "Una imagen para cada botón prendido y otra apagado (cuadradas, con fondo transparente). Si pones solo una, " +
                        "sirve para los dos. Los que no tengan usan su ícono normal.",
                ) {
                    Interruptores.todos.values.forEach { b ->
                        val nombre = b.nombre(contexto)
                        Imagen(listOf("panel", "iconosInterruptores", b.id, "encendido"), "$nombre · prendido")
                        Imagen(listOf("panel", "iconosInterruptores", b.id, "apagado"), "$nombre · apagado")
                    }
                }
            }
            item {
                Grupo(
                    "estado", "Íconos de estado",
                    "La batería según cuánto le queda o si está cargando, y el Wi-Fi y los datos según la señal (en sus botones, " +
                        "cuando están prendidos). Si falta un nivel, se usa el más cercano.",
                ) {
                    listOf("baja" to "Batería baja (hasta 20 %)", "media" to "Batería media (hasta 60 %)", "alta" to "Batería alta", "cargando" to "Cargando")
                        .forEach { (k, t) -> Imagen(listOf("panel", "iconosEstado", "bateria", k), t) }
                    (0..4).forEach { n -> Imagen(listOf("panel", "iconosEstado", "wifi", n.toString()), "Wi-Fi, señal $n de 4") }
                    (0..4).forEach { n -> Imagen(listOf("panel", "iconosEstado", "datos", n.toString()), "Datos, señal $n de 4") }
                }
            }
            item {
                Grupo(
                    "apps", "Íconos de las apps",
                    "Los íconos propios de cada app van dentro del tema y del .zip al exportarlo. Cámbialos manteniendo presionada " +
                        "una app > \"Cambiar ícono y nombre\", y después cópialos aquí.",
                ) {
                    FilledTonalButton(onClick = {
                        val n = copiarIconosPropios()
                        Toast.makeText(contexto, if (n == 0) "No tienes íconos propios en las apps" else "$n íconos copiados al tema", Toast.LENGTH_SHORT).show()
                    }) { Text("Copiar mis íconos al tema") }
                    val apps = json.optJSONObject("iconos")?.optJSONObject("apps")
                    val paquetes = apps?.keys()?.asSequence()?.toList()?.sorted().orEmpty()
                    if (paquetes.isEmpty()) Explicacion("El tema todavía no trae íconos de apps.")
                    paquetes.forEach { paquete ->
                        val nombre = remember(paquete) {
                            runCatching { contexto.packageManager.getApplicationLabel(contexto.packageManager.getApplicationInfo(paquete, 0)).toString() }
                                .getOrDefault(paquete)
                        }
                        FilaImagen(
                            tema = tema, nombre = nombre, explicacion = null, ruta = apps?.textoONulo(paquete), version = version,
                            alCambiar = { imagenPedida = listOf("iconos", "apps", paquete); elegirImagen.launch(arrayOf("image/*")) },
                            alQuitar = { apps?.remove(paquete); guardar() },
                        )
                    }
                }
            }

            item { Titulo("Fondo de pantalla") }
            item {
                Tarjeta {
                    Imagen(listOf("inicio", "fondoPantalla"), "Fondo de pantalla", "Vertical 9:16. Se pone con el botón de Temas.")
                    CarpetaDe(CarpetasDeFondo.FIJO)
                    Explicacion(
                        "El fondo de siempre, si no usas los fondos por hora (abajo). Con una carpeta, sus fotos van " +
                            "cambiando solas; la imagen y las carpetas se ponen igual en la mañana, la tarde y la noche.",
                    )
                    if (carpetas.tieneAlguna(id)) {
                        Text("Fotos de las carpetas", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Orden.entries.forEach { o ->
                                FilterChip(selected = carpetas.orden == o, onClick = { carpetas.orden = o }, label = { Text(o.texto) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            INTERVALOS.forEach { h ->
                                FilterChip(
                                    selected = carpetas.horas == h,
                                    onClick = { carpetas.horas = h; if (Temas.cargar(contexto).id == id) FondosDelTema.programar(contexto, ahora = false) },
                                    label = { Text(textoDeIntervalo(h)) },
                                )
                            }
                        }
                        Explicacion(
                            "Las carpetas son de este teléfono: no van en el tema al exportarlo. Android cambia la foto más o menos " +
                                "a la hora (puede atrasarse un rato si el teléfono está quieto), sin nada prendido.",
                        )
                    }
                }
            }

            item { Titulo("Fondos por hora") }
            item {
                Tarjeta {
                    val fh = tema.inicio.fondosPorHora
                    Interruptor("Cambiar el fondo en la mañana, la tarde y la noche", fh.activo) {
                        ponerEn(listOf("inicio", "fondosPorHora", "activo"), it); guardar()
                    }
                    Explicacion(
                        "Cada parte empieza a la hora que elijas y dura hasta la siguiente. El cambio lo hace Android a esa hora, " +
                            "sin nada prendido. Cada parte puede tener su imagen o una carpeta de fotos.",
                    )
                    Text("Dónde se pone", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("las_dos" to "Inicio y bloqueo", "inicio" to "Solo inicio", "bloqueo" to "Solo bloqueo").forEach { (v, t) ->
                            FilterChip(selected = fh.pantalla == v, onClick = { ponerEn(listOf("inicio", "fondosPorHora", "pantalla"), v); guardar() }, label = { Text(t) })
                        }
                    }
                    ParteDelDia.entries.forEach { parte ->
                        val f = fh.franjas[parte]
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text(parte.nombre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { horaPedida = parte }) {
                                Text("Desde las ${FondosPorHora.textoDe(f?.desde ?: parte.desdePorDefecto)}")
                            }
                        }
                        Imagen(listOf("inicio", "fondosPorHora", parte.clave, "imagen"), "Fondo de la ${parte.nombre.lowercase()}", "Vertical 9:16.")
                        CarpetaDe(parte.clave)
                        val colorParte = f?.colorTexto
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                editandoColor = Triple(
                                    listOf("inicio", "fondosPorHora", parte.clave, "colorTexto"),
                                    "Hora y nombres en la ${parte.nombre.lowercase()}", colorParte ?: tema.colores.textoInicio,
                                )
                            }.padding(vertical = 6.dp),
                        ) {
                            Muestra(colorParte ?: tema.colores.textoInicio, 28)
                            Spacer(Modifier.width(12.dp))
                            Text(if (colorParte == null) "Hora y nombres: los de siempre" else "Hora y nombres: color propio", Modifier.weight(1f))
                            if (colorParte != null) {
                                TextButton(onClick = { ponerEn(listOf("inicio", "fondosPorHora", parte.clave, "colorTexto"), JSONObject.NULL); guardar() }) { Text("Quitar") }
                            }
                        }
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
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { editandoColor = Triple(listOf("colores", c.clave), c.nombre, c.de(tema.colores)) }.padding(vertical = 6.dp),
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
                            onClick = { letraPedida = "familia"; elegirLetra.launch(arrayOf("font/*", "application/x-font-ttf", "application/octet-stream")) },
                            label = { Text("Un archivo (.ttf/.otf)") },
                        )
                    }
                    Deslizador("Tamaño", (tema.letra.escala * 100).roundToInt(), 70, 150, "%") {
                        seccion("letra").put("escala", it / 100.0); guardar()
                    }
                    listOf("titulos" to "Títulos", "reloj" to "Hora").forEach { (clave, nombre) ->
                        val actual = if (clave == "titulos") tema.letra.titulos else tema.letra.reloj
                        Text(
                            "$nombre: " + (actual?.let { nombreDeLetra(tema, it) } ?: "la misma"),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = familiaDe(tema, actual ?: tema.letra.familia)),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = actual == null, onClick = { seccion("letra").put(clave, JSONObject.NULL); guardar() }, label = { Text("La misma") })
                            listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono").forEach { (v, t) ->
                                FilterChip(selected = actual == v, onClick = { seccion("letra").put(clave, v); guardar() }, label = { Text(t) })
                            }
                            FilterChip(
                                selected = actual != null && actual !in listOf("sans", "serif", "mono"),
                                onClick = { letraPedida = clave; elegirLetra.launch(arrayOf("font/*", "application/x-font-ttf", "application/octet-stream")) },
                                label = { Text("Un archivo") },
                            )
                        }
                    }
                    Interruptor("Grosor propio para la hora", tema.letra.pesoReloj != null) {
                        seccion("letra").put("pesoReloj", if (it) 300 else JSONObject.NULL); guardar()
                    }
                    tema.letra.pesoReloj?.let { peso ->
                        Deslizador("Grosor de la hora (100 fina, 900 negrita)", peso, 100, 900, "") {
                            seccion("letra").put("pesoReloj", (it + 50) / 100 * 100); guardar()
                        }
                    }
                }
            }

            item { Titulo("Reloj y fecha") }
            item {
                Tarjeta {
                    val r = tema.reloj
                    Text("Hora", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("h:mm", "H:mm", "9:41"), Triple("hh:mm", "HH:mm", "09:41"),
                            Triple("h:mm a", "H:mm", "9:41 a. m."), Triple("h.mm", "H.mm", "9.41"),
                        ).forEach { (f12, f24, t) ->
                            FilterChip(selected = r.formatoHora == f12, onClick = {
                                seccion("reloj").put("formatoHora", f12).put("formatoHora24", f24); guardar()
                            }, label = { Text(t) })
                        }
                    }
                    Text("Fecha", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "EEEE d 'de' MMMM" to "lunes 18 de diciembre", "EEE d MMM" to "lun 18 dic",
                            "d/MM/yyyy" to "18/12/2026", "EEEE" to "lunes", "d 'de' MMMM, yyyy" to "18 de diciembre, 2026",
                        ).forEach { (f, t) ->
                            FilterChip(selected = r.formatoFecha == f, onClick = { seccion("reloj").put("formatoFecha", f); guardar() }, label = { Text(t) })
                        }
                    }
                    var propio by remember(id, version) { mutableStateOf(r.formatoFecha) }
                    OutlinedTextField(
                        value = propio, onValueChange = { propio = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Fecha a tu manera (EEEE = día, d = número, MMMM = mes, yyyy = año)") },
                    )
                    TextButton(onClick = { seccion("reloj").put("formatoFecha", propio.ifBlank { "EEEE d 'de' MMMM" }); guardar() }) { Text("Usar este formato") }
                    Interruptor("Mostrar la fecha", r.mostrarFecha) { seccion("reloj").put("mostrarFecha", it); guardar() }
                    Interruptor("Todo en mayúsculas", r.mayusculas) { seccion("reloj").put("mayusculas", it); guardar() }
                    Deslizador("Tamaño de la fecha (inicio)", r.tamanoFecha, 10, 40, "") { seccion("reloj").put("tamanoFecha", it); guardar() }
                    Deslizador("Tamaño de la hora en el panel", r.tamanoPanel, 16, 72, "") { seccion("reloj").put("tamanoPanel", it); guardar() }
                    listOf(
                        Triple("color", "Color de la hora", r.color ?: tema.colores.textoInicio),
                        Triple("colorFecha", "Color de la fecha", r.colorFecha ?: r.color ?: tema.colores.textoInicio),
                    ).forEach { (clave, nombre, color) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .clickable { editandoColor = Triple(listOf("reloj", clave), nombre, color) }.padding(vertical = 6.dp),
                        ) {
                            Muestra(color, 28)
                            Spacer(Modifier.width(12.dp))
                            Text(nombre, Modifier.weight(1f))
                            if (seccion("reloj").textoONulo(clave) != null) {
                                TextButton(onClick = { seccion("reloj").put(clave, JSONObject.NULL); guardar() }) { Text("El de siempre") }
                            }
                        }
                    }
                    Interruptor("Esos colores también en el panel", r.coloresEnPanel) { seccion("reloj").put("coloresEnPanel", it); guardar() }
                }
            }

            item { Titulo("Animaciones") }
            item {
                Tarjeta {
                    val p = tema.panel
                    Text("Cómo entra el panel", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AnimacionPanel.DESLIZAR to "Deslizar", AnimacionPanel.REBOTE to "Deslizar con rebote",
                            AnimacionPanel.DESVANECER to "Aparecer", AnimacionPanel.ESCALA to "Crecer",
                        ).forEach { (v, t) ->
                            FilterChip(selected = p.animacion == v, onClick = { seccion("panel").put("animacion", v.name.lowercase()); guardar() }, label = { Text(t) })
                        }
                    }
                    Text("Al tocar un botón del panel", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AnimacionBotones.NINGUNA to "Nada", AnimacionBotones.ENCOGER to "Se hunde",
                            AnimacionBotones.REBOTE to "Rebota", AnimacionBotones.BRILLO to "Destella",
                        ).forEach { (v, t) ->
                            FilterChip(selected = p.animacionBotones == v, onClick = { seccion("panel").put("animacionBotones", v.name.lowercase()); guardar() }, label = { Text(t) })
                        }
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
                    Deslizador("Alto de los botones", p.altoBotones, 32, 72, "dp") { seccion("panel").put("altoBotones", it); guardar() }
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

    editandoColor?.let { (camino, nombre, inicial) ->
        DialogoColor(
            nombre = nombre,
            inicial = inicial,
            alCancelar = { editandoColor = null },
            alAceptar = { color ->
                ponerEn(camino, hex(color))
                editandoColor = null
                guardar()
            },
        )
    }

    horaPedida?.let { parte ->
        val desde = tema.inicio.fondosPorHora.franjas[parte]?.desde ?: parte.desdePorDefecto
        val estado = rememberTimePickerState(initialHour = desde / 60, initialMinute = desde % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { horaPedida = null },
            title = { Text("${parte.nombre}: desde qué hora") },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    ponerEn(listOf("inicio", "fondosPorHora", parte.clave, "desde"), FondosPorHora.textoDe(estado.hour * 60 + estado.minute))
                    horaPedida = null
                    guardar()
                }) { Text("Listo") }
            },
            dismissButton = { TextButton(onClick = { horaPedida = null }) { Text("Cancelar") } },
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
