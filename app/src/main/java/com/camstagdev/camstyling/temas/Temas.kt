package com.camstagdev.camstyling.temas

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.io.File
import org.json.JSONObject
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Los temas: el que viene con la app (assets/temas/camstyling) y los que
 * se importan de un .zip (quedan en files/temas/<id>/). El elegido se lee
 * una vez y todas las pantallas (inicio, panel, ajustes) lo ven cambiar al
 * momento.
 */
object Temas {

    const val PREDETERMINADO = "camstyling"
    private const val MAXIMO_ZIP = 20L * 1024 * 1024

    /** El tema elegido, ya con los efectos que estén prendidos (ver [Vidrio]). */
    var actual by mutableStateOf<Tema?>(null)
        private set

    /** El efecto vidrio, prendido para cualquier tema que se elija. */
    var vidrio by mutableStateOf(false)
        private set

    /** Cuánto esmerilado y en qué partes (por defecto, todas). */
    var ajustesVidrio by mutableStateOf(AjustesVidrio())
        private set

    /** Pone [tema] como el elegido, con los efectos encima. */
    private fun poner(tema: Tema?) {
        actual = tema?.let { if (vidrio) Vidrio.aplicar(it, ajustesVidrio) else it }
    }

    private fun reponer(contexto: Context) {
        val id = prefs(contexto).getString("elegido", PREDETERMINADO) ?: PREDETERMINADO
        poner(leer(contexto, id) ?: predeterminado(contexto))
    }

    fun ponerVidrio(contexto: Context, prendido: Boolean) {
        prefs(contexto).edit { putBoolean("vidrio", prendido) }
        vidrio = prendido
        reponer(contexto)
    }

    /** Cambia cuánto esmerilado y en qué partes; [AjustesVidrio] () vuelve al de siempre. */
    fun ponerAjustesVidrio(contexto: Context, ajustes: AjustesVidrio) {
        prefs(contexto).edit {
            putInt("vidrioIntensidad", ajustes.intensidad)
            putStringSet("vidrioPartes", ajustes.partes.map { it.name }.toSet())
        }
        ajustesVidrio = ajustes
        reponer(contexto)
    }

    private fun leerAjustesVidrio(contexto: Context): AjustesVidrio {
        val p = prefs(contexto)
        val partes = p.getStringSet("vidrioPartes", null)?.mapNotNull { n -> ParteVidrio.entries.firstOrNull { it.name == n } }?.toSet()
        return AjustesVidrio(
            intensidad = p.getInt("vidrioIntensidad", AjustesVidrio.POR_DEFECTO).coerceIn(0, 100),
            partes = partes ?: ParteVidrio.entries.toSet(),
        )
    }

    /** Sube cada vez que cambia la lista (importar o borrar). */
    var cambios by mutableIntStateOf(0)
        private set

    /** El paquete de íconos elegido aparte: null = el del tema, "" = ninguno, otro = ese paquete. */
    var paqueteIconos by mutableStateOf<String?>(null)
        private set

    /** El paquete de íconos que se usa ahora. */
    val paqueteEnUso: String?
        get() = when (val p = paqueteIconos) {
            null -> actual?.iconos?.paquete
            "" -> null
            else -> p
        }

    fun elegirPaquete(contexto: Context, paquete: String?) {
        prefs(contexto).edit { if (paquete == null) remove("paqueteIconos") else putString("paqueteIconos", paquete) }
        paqueteIconos = paquete
    }

    fun cargar(contexto: Context): Tema {
        actual?.let { return it }
        paqueteIconos = prefs(contexto).getString("paqueteIconos", null)
        vidrio = prefs(contexto).getBoolean("vidrio", false)
        ajustesVidrio = leerAjustesVidrio(contexto)
        val id = prefs(contexto).getString("elegido", PREDETERMINADO) ?: PREDETERMINADO
        poner(leer(contexto, id) ?: predeterminado(contexto))
        // Al estrenar los fondos dentro del tema: lo del antiguo menú Fondos pasa al tema en uso y sigue andando.
        if (CarpetasDeFondo(contexto).porTraer()) runCatching { FondosDelTema.programar(contexto) }
        return actual!!
    }

    /** Vuelve a leer el tema elegido (por ejemplo, después de restaurar un respaldo). */
    fun recargar(contexto: Context) {
        actual = null
        cargar(contexto)
        cambios++
        FondosDelTema.programar(contexto)
    }

    fun elegir(contexto: Context, id: String) {
        val tema = leer(contexto, id) ?: return
        prefs(contexto).edit { putString("elegido", id) }
        poner(tema)
        FondosDelTema.programar(contexto)
    }

    /** Todos los temas: primero el de la app, después los importados por nombre. */
    fun todos(contexto: Context): List<Tema> {
        val importados = carpeta(contexto).listFiles().orEmpty().filter { it.isDirectory }
            .mapNotNull { leer(contexto, it.name) }
            .sortedBy { it.nombre.lowercase() }
        return listOf(predeterminado(contexto)) + importados.filter { it.id != PREDETERMINADO }
    }

    fun predeterminado(contexto: Context): Tema =
        Tema.deJson(contexto.assets.open("temas/$PREDETERMINADO/tema.json").bufferedReader().use { it.readText() }, null)

    private fun leer(contexto: Context, id: String): Tema? {
        if (id == PREDETERMINADO) return predeterminado(contexto)
        val dir = File(carpeta(contexto), id)
        val json = File(dir, "tema.json").takeIf { it.isFile } ?: return null
        return runCatching { Tema.deJson(json.readText(), dir) }.getOrNull()
    }

    /**
     * Importa un tema desde un .zip con tema.json en la raíz (o en una sola
     * carpeta). Si ya había uno con el mismo id, lo reemplaza. Devuelve el tema.
     */
    fun importar(contexto: Context, zip: Uri): Tema {
        val temporal = File(contexto.cacheDir, "tema-importando").apply { deleteRecursively(); mkdirs() }
        try {
            // Los zip del Explorador de Windows guardan los nombres con tildes en otro código (CP437), no en UTF-8.
            try {
                extraer(contexto, zip, temporal, Charsets.UTF_8)
            } catch (_: IllegalArgumentException) {
                temporal.deleteRecursively(); temporal.mkdirs()
                extraer(contexto, zip, temporal, runCatching { charset("IBM437") }.getOrDefault(Charsets.ISO_8859_1))
            }
            // tema.json en la raíz o dentro de una carpeta (aunque haya otros archivos sueltos, como desktop.ini).
            val raiz = if (File(temporal, "tema.json").isFile) temporal
            else temporal.listFiles().orEmpty().filter { it.isDirectory && File(it, "tema.json").isFile }.singleOrNull()
                ?: temporal.walkTopDown().maxDepth(3).firstOrNull { it.isFile && it.name == "tema.json" }?.parentFile
                ?: error("No hay tema.json en el zip")
            val tema = Tema.deJson(File(raiz, "tema.json").readText(), raiz)
            require(tema.id != PREDETERMINADO) { "Ese id es del tema de la app: usa otro en tema.json" }
            val final = File(carpeta(contexto), tema.id)
            final.deleteRecursively()
            require(raiz.renameTo(final) || raiz.copyRecursively(final, overwrite = true)) { "No se pudo guardar el tema" }
            cambios++
            val leido = leer(contexto, tema.id) ?: error("El tema no se pudo leer")
            if (actual?.id == leido.id) {
                poner(leido)
                FondosDelTema.programar(contexto)
            }
            return leido
        } finally {
            temporal.deleteRecursively()
        }
    }

    /** Saca los archivos del zip a [temporal], sin dejar que nada quede fuera de esa carpeta. */
    private fun extraer(contexto: Context, zip: Uri, temporal: File, nombres: java.nio.charset.Charset) {
        var total = 0L
        contexto.contentResolver.openInputStream(zip).use { entrada ->
            ZipInputStream(entrada ?: error("No se pudo abrir el archivo"), nombres).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    // Algunos compresores de Windows separan las carpetas con "\\".
                    val nombre = e.name.replace('\\', '/')
                    // Lo que agrega macOS no es parte del tema.
                    if (nombre.startsWith("__MACOSX/") || nombre.substringAfterLast('/').startsWith("._")) continue
                    val destino = File(temporal, nombre).canonicalFile
                    // Nada fuera de la carpeta del tema. (El "MALFORMED" de nombres raros es IllegalArgumentException, no esto.)
                    if (!destino.path.startsWith(temporal.canonicalPath + File.separator)) throw SecurityException("El zip tiene rutas no válidas")
                    if (e.isDirectory || nombre.endsWith("/")) {
                        destino.mkdirs()
                    } else {
                        destino.parentFile?.mkdirs()
                        destino.outputStream().use { salida ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val n = z.read(buffer)
                                if (n < 0) break
                                total += n
                                if (total > MAXIMO_ZIP) throw IllegalStateException("El tema pesa más de 20 MB")
                                salida.write(buffer, 0, n)
                            }
                        }
                    }
                }
            }
        }
    }

    fun borrar(contexto: Context, id: String) {
        if (id == PREDETERMINADO) return
        File(carpeta(contexto), id).deleteRecursively()
        if (actual?.id == id) elegir(contexto, PREDETERMINADO)
        cambios++
    }

    /**
     * Hace una copia editable de [tema] ("Nombre (custom)") con sus imágenes
     * y letras, y devuelve el id de la copia. El tema original no cambia.
     */
    fun personalizar(contexto: Context, tema: Tema): String {
        val base = tema.id.removeSuffix("-custom").take(40)
        var id = "$base-custom"
        var n = 2
        while (File(carpeta(contexto), id).exists()) id = "$base-custom${n++}"
        val destino = File(carpeta(contexto), id)
        val origen = tema.carpeta
        if (origen != null) {
            require(origen.copyRecursively(destino, overwrite = true)) { "No se pudo copiar el tema" }
        } else {
            destino.mkdirs()
            contexto.assets.open("temas/$PREDETERMINADO/tema.json").use { entrada ->
                File(destino, "tema.json").outputStream().use { entrada.copyTo(it) }
            }
        }
        val json = JSONObject(File(destino, "tema.json").readText().removePrefix("\uFEFF"))
        json.put("id", id)
        json.put("nombre", tema.nombre.removeSuffix(" (custom)") + " (custom)")
        File(destino, "tema.json").writeText(json.toString(2))
        // Las carpetas de fotos del original (son del teléfono, no del tema) siguen en la copia.
        CarpetasDeFondo(contexto).copiar(tema.id, id)
        cambios++
        return id
    }

    /** La carpeta de un tema importado o personalizado (null para el de la app). */
    fun carpetaDe(contexto: Context, id: String): File? =
        if (id == PREDETERMINADO) null else File(carpeta(contexto), id).takeIf { it.isDirectory }

    /** Guarda el tema.json editado y, si es el elegido, lo aplica al momento. */
    fun guardar(contexto: Context, id: String, json: JSONObject) {
        val dir = carpetaDe(contexto, id) ?: error("Ese tema no se puede editar")
        json.put("id", id)
        File(dir, "tema.json").writeText(json.toString(2))
        cambios++
        if (actual?.id == id) {
            poner(leer(contexto, id))
            FondosDelTema.programar(contexto)
        }
    }

    /**
     * Guarda [tema] como .zip, con sus imágenes y letras, listo para
     * importarlo en otro teléfono o compartirlo.
     */
    fun exportar(contexto: Context, tema: Tema, salida: OutputStream) {
        ZipOutputStream(salida).use { z ->
            val raiz = tema.id
            val dir = tema.carpeta
            if (dir == null) {
                z.putNextEntry(ZipEntry("$raiz/tema.json"))
                contexto.assets.open("temas/$PREDETERMINADO/tema.json").use { it.copyTo(z) }
                z.closeEntry()
                return
            }
            // Todo lo que nombra tema.json (imágenes, letras, íconos de apps, fondos por hora) y lo que no sea
            // una imagen o letra suelta (una guía, un LEEME). Las imágenes que el editor reemplazó no viajan.
            val usadas = runCatching { rutasDe(JSONObject(File(dir, "tema.json").readText().removePrefix("\uFEFF"))) }.getOrDefault(emptySet())
            val carpetasDeArchivos = setOf("imagenes", "letras", "iconos")
            dir.walkTopDown().filter { it.isFile }.forEach { f ->
                val ruta = f.relativeTo(dir).invariantSeparatorsPath
                if (ruta.substringBefore('/') in carpetasDeArchivos && ruta.contains('/') && ruta !in usadas) return@forEach
                z.putNextEntry(ZipEntry("$raiz/$ruta"))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
    }

    /** Todos los textos de un tema.json, normalizados como rutas ("imagenes/x.png"). */
    private fun rutasDe(valor: Any?): Set<String> = when (valor) {
        is JSONObject -> valor.keys().asSequence().flatMap { rutasDe(valor.opt(it)) }.toSet()
        is org.json.JSONArray -> (0 until valor.length()).flatMap { rutasDe(valor.opt(it)) }.toSet()
        is String -> setOf(valor.trim().removePrefix("./").replace('\\', '/'))
        else -> emptySet()
    }

    /** Guarda un .zip con el tema de la app y la guía, para empezar uno nuevo a mano. */
    fun guardarPlantilla(contexto: Context, salida: OutputStream) {
        ZipOutputStream(salida).use { z ->
            fun poner(nombre: String, datos: ByteArray) {
                z.putNextEntry(ZipEntry(nombre))
                z.write(datos)
                z.closeEntry()
            }
            val json = contexto.assets.open("temas/$PREDETERMINADO/tema.json").use { it.readBytes() }
            poner("mi-tema/tema.json", String(json).replace("\"id\": \"$PREDETERMINADO\"", "\"id\": \"mi-tema\"")
                .replace("\"nombre\": \"Camstyling\"", "\"nombre\": \"Mi tema\"").toByteArray())
            runCatching { contexto.assets.open("temas/LEEME.md").use { poner("mi-tema/LEEME.md", it.readBytes()) } }
            z.putNextEntry(ZipEntry("mi-tema/imagenes/"))
            z.closeEntry()
            z.putNextEntry(ZipEntry("mi-tema/letras/"))
            z.closeEntry()
        }
    }

    private fun carpeta(contexto: Context) = File(contexto.filesDir, "temas").apply { mkdirs() }

    private fun prefs(contexto: Context) = contexto.applicationContext.getSharedPreferences("temas", Context.MODE_PRIVATE)
}
