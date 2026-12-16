package com.camstagdev.camstyling.temas

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.io.File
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

    /** El tema elegido. */
    var actual by mutableStateOf<Tema?>(null)
        private set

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
        val id = prefs(contexto).getString("elegido", PREDETERMINADO) ?: PREDETERMINADO
        val tema = leer(contexto, id) ?: predeterminado(contexto)
        actual = tema
        return tema
    }

    /** Vuelve a leer el tema elegido (por ejemplo, después de restaurar un respaldo). */
    fun recargar(contexto: Context) {
        actual = null
        cargar(contexto)
        cambios++
    }

    fun elegir(contexto: Context, id: String) {
        val tema = leer(contexto, id) ?: return
        prefs(contexto).edit { putString("elegido", id) }
        actual = tema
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
            var total = 0L
            contexto.contentResolver.openInputStream(zip).use { entrada ->
                ZipInputStream(entrada ?: error("No se pudo abrir el archivo")).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        val destino = File(temporal, e.name).canonicalFile
                        // Nada fuera de la carpeta del tema.
                        require(destino.path.startsWith(temporal.canonicalPath + File.separator)) { "El zip tiene rutas no válidas" }
                        if (e.isDirectory) {
                            destino.mkdirs()
                        } else {
                            destino.parentFile?.mkdirs()
                            destino.outputStream().use { salida ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val n = z.read(buffer)
                                    if (n < 0) break
                                    total += n
                                    require(total <= MAXIMO_ZIP) { "El tema pesa más de 20 MB" }
                                    salida.write(buffer, 0, n)
                                }
                            }
                        }
                    }
                }
            }
            // tema.json en la raíz o dentro de una única carpeta.
            val raiz = if (File(temporal, "tema.json").isFile) temporal
            else temporal.listFiles().orEmpty().singleOrNull { it.isDirectory && File(it, "tema.json").isFile }
                ?: error("No hay tema.json en el zip")
            val tema = Tema.deJson(File(raiz, "tema.json").readText(), raiz)
            require(tema.id != PREDETERMINADO) { "Ese id es del tema de la app: usa otro en tema.json" }
            val final = File(carpeta(contexto), tema.id)
            final.deleteRecursively()
            require(raiz.renameTo(final) || raiz.copyRecursively(final, overwrite = true)) { "No se pudo guardar el tema" }
            cambios++
            val leido = leer(contexto, tema.id) ?: error("El tema no se pudo leer")
            if (actual?.id == leido.id) actual = leido
            return leido
        } finally {
            temporal.deleteRecursively()
        }
    }

    fun borrar(contexto: Context, id: String) {
        if (id == PREDETERMINADO) return
        File(carpeta(contexto), id).deleteRecursively()
        if (actual?.id == id) elegir(contexto, PREDETERMINADO)
        cambios++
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
