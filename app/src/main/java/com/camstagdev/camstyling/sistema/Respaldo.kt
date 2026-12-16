package com.camstagdev.camstyling.sistema

import android.appwidget.AppWidgetManager
import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import com.camstagdev.camstyling.fondos.Rotacion
import com.camstagdev.camstyling.lanzador.AlmacenEscritorio
import com.camstagdev.camstyling.lanzador.Elemento
import com.camstagdev.camstyling.perfiles.Perfiles
import com.camstagdev.camstyling.temas.Temas
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Guarda todos los ajustes de Camstyling en un archivo .zip y los vuelve a
 * poner desde él: reglas, patrones, perfiles, fondos, avisos, adicionales,
 * el inicio (páginas, dock, carpetas, widgets, cuadrícula, gestos), el tema
 * elegido, los temas importados, el panel y los íconos y nombres propios
 * de cada app. El archivo lo elige el usuario: no sale del teléfono salvo
 * que él lo mueva.
 *
 * No van: la contraseña de las apps ocultas ni cuáles están ocultas (el
 * archivo no debe decir qué se esconde), ni cuántas veces se abrió cada app.
 * También se pueden restaurar los respaldos .json de antes.
 */
object Respaldo {

    /** Los archivos de ajustes que van al respaldo. */
    private val ARCHIVOS = listOf("vibracion", "sonidos", "fondos", "perfiles", "avisos", "adicionales", "llamadas", "disparadores", "lanzador", "temas", "panel", "iconos")

    /** Carpetas de files/ que van enteras: los temas importados y los íconos propios. */
    private val CARPETAS = listOf("temas", "iconos")

    private const val AJUSTES = "ajustes.json"
    private const val PREFIJO = "archivos/"
    private const val MAXIMO = 300L * 1024 * 1024

    fun guardar(contexto: Context, destino: Uri) {
        val archivos = JSONObject()
        ARCHIVOS.forEach { nombre ->
            val valores = JSONObject()
            contexto.getSharedPreferences(nombre, Context.MODE_PRIVATE).all.forEach { (clave, valor) ->
                val tipo = when (valor) {
                    is String -> "texto"
                    is Boolean -> "si_no"
                    is Int -> "entero"
                    is Long -> "largo"
                    is Float -> "decimal"
                    is Set<*> -> "conjunto"
                    else -> return@forEach
                }
                val guardado = when {
                    valor is Set<*> -> JSONArray(valor.toList())
                    nombre == "lanzador" && clave == "escritorio" -> sinOcultas(valor as String)
                    else -> valor
                }
                valores.put(clave, JSONObject().put("tipo", tipo).put("valor", guardado))
            }
            archivos.put(nombre, valores)
        }
        val json = JSONObject().put("app", "Camstyling").put("version", 2).put("ajustes", archivos)
        contexto.contentResolver.openOutputStream(destino, "wt").use { salida ->
            ZipOutputStream(requireNotNull(salida) { "No se pudo escribir el archivo" }).use { z ->
                z.putNextEntry(ZipEntry(AJUSTES))
                z.write(json.toString(2).toByteArray())
                z.closeEntry()
                CARPETAS.forEach { carpeta ->
                    val base = File(contexto.filesDir, carpeta)
                    base.walkTopDown().filter { it.isFile }.forEach { f ->
                        z.putNextEntry(ZipEntry(PREFIJO + carpeta + "/" + f.relativeTo(base).invariantSeparatorsPath))
                        f.inputStream().use { it.copyTo(z) }
                        z.closeEntry()
                    }
                }
            }
        }
    }

    /** El escritorio sin la lista de apps ocultas. */
    private fun sinOcultas(escritorio: String): String =
        runCatching { JSONObject(escritorio).put("ocultas", JSONArray()).toString() }.getOrDefault(escritorio)

    /** Reemplaza los ajustes por los del archivo y vuelve a armar lo programado. */
    fun restaurar(contexto: Context, origen: Uri) {
        val temporal = File(contexto.cacheDir, "respaldo-restaurando").apply { deleteRecursively(); mkdirs() }
        try {
            var json: JSONObject? = null
            var esZip = false
            contexto.contentResolver.openInputStream(origen).use { entrada ->
                val b = BufferedInputStream(requireNotNull(entrada) { "No se pudo leer el archivo" })
                b.mark(4)
                esZip = b.read() == 'P'.code && b.read() == 'K'.code
                b.reset()
                if (!esZip) {
                    json = JSONObject(b.readBytes().toString(Charsets.UTF_8))
                    return@use
                }
                ZipInputStream(b).use { z ->
                    var total = 0L
                    while (true) {
                        val e = z.nextEntry ?: break
                        if (e.isDirectory) continue
                        if (e.name == AJUSTES) {
                            json = JSONObject(z.readBytes().toString(Charsets.UTF_8))
                            continue
                        }
                        if (!e.name.startsWith(PREFIJO)) continue
                        val destino = File(temporal, e.name.removePrefix(PREFIJO)).canonicalFile
                        // Nada fuera de las carpetas conocidas.
                        if (CARPETAS.none { destino.path.startsWith(File(temporal, it).canonicalPath + File.separator) }) continue
                        destino.parentFile?.mkdirs()
                        destino.outputStream().use { salida ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val n = z.read(buffer)
                                if (n < 0) break
                                total += n
                                require(total <= MAXIMO) { "El respaldo es demasiado grande" }
                                salida.write(buffer, 0, n)
                            }
                        }
                    }
                }
            }
            val datos = requireNotNull(json) { "No es un respaldo de Camstyling" }
            require(datos.optString("app") == "Camstyling") { "No es un respaldo de Camstyling" }

            // Lo de este teléfono que no viaja en el respaldo.
            val almacen = AlmacenEscritorio(contexto)
            val ocultas = almacen.leer().ocultas

            val archivos = datos.getJSONObject("ajustes")
            ARCHIVOS.filter { archivos.has(it) }.forEach { nombre ->
                val valores = archivos.getJSONObject(nombre)
                contexto.getSharedPreferences(nombre, Context.MODE_PRIVATE).edit(commit = true) {
                    clear()
                    valores.keys().forEach { clave ->
                        val dato = valores.getJSONObject(clave)
                        when (dato.getString("tipo")) {
                            "texto" -> putString(clave, dato.getString("valor"))
                            "si_no" -> putBoolean(clave, dato.getBoolean("valor"))
                            "entero" -> putInt(clave, dato.getInt("valor"))
                            "largo" -> putLong(clave, dato.getLong("valor"))
                            "decimal" -> putFloat(clave, dato.getDouble("valor").toFloat())
                            "conjunto" -> {
                                val lista = dato.getJSONArray("valor")
                                putStringSet(clave, (0 until lista.length()).map { lista.getString(it) }.toSet())
                            }
                        }
                    }
                }
            }

            // Los temas importados y los íconos propios: se reemplazan por los del respaldo.
            if (esZip) {
                CARPETAS.forEach { carpeta ->
                    val nueva = File(temporal, carpeta)
                    val final = File(contexto.filesDir, carpeta)
                    final.deleteRecursively()
                    if (nueva.isDirectory) require(nueva.renameTo(final) || nueva.copyRecursively(final, overwrite = true)) { "No se pudo copiar $carpeta" }
                }
            }

            // Los widgets: en otro teléfono (o si se quitaron) sus números ya no sirven; se sacan.
            val gestor = AppWidgetManager.getInstance(contexto)
            val e = almacen.leer()
            almacen.guardar(
                e.conPaginas(e.paginas.map { p -> p.filter { it !is Elemento.Widget || gestor.getAppWidgetInfo(it.id) != null } })
                    .copy(ocultas = ocultas),
            )
        } finally {
            temporal.deleteRecursively()
        }
        Temas.recargar(contexto)
        Perfiles(contexto).aplicar(forzar = true)
        Rotacion.programar(contexto)
    }
}
