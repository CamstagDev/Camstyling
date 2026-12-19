package com.camstagdev.camstyling.lanzador

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import java.io.File

/**
 * El ícono y el nombre propios de una sola app (mantenerla presionada >
 * "Cambiar ícono y nombre"). El nombre va en SharedPreferences "iconos";
 * el ícono, como PNG en files/iconos/. Los dos van al respaldo.
 */
class Personalizados(contexto: Context) {

    private val app = contexto.applicationContext
    private val prefs = app.getSharedPreferences("iconos", Context.MODE_PRIVATE)
    private val carpeta = File(app.filesDir, "iconos")

    fun nombre(clave: String): String? = prefs.getString("nombre:$clave", null)?.takeIf { it.isNotBlank() }

    fun ponerNombre(clave: String, nombre: String?) = prefs.edit {
        if (nombre.isNullOrBlank()) remove("nombre:$clave") else putString("nombre:$clave", nombre.trim())
    }

    /** El archivo del ícono propio, o null si usa el de siempre. */
    fun icono(clave: String): File? = prefs.getString("icono:$clave", null)
        ?.let { File(carpeta, it) }?.takeIf { it.isFile }

    fun leerIcono(clave: String, lado: Int): Bitmap? = icono(clave)?.let { f ->
        runCatching { BitmapFactory.decodeFile(f.path)?.let { if (it.width != lado) it.scale(lado, lado) else it } }.getOrNull()
    }

    /** Pone como ícono un dibujo (de un paquete de íconos). */
    fun ponerIcono(clave: String, dibujo: Drawable) = guardar(clave, dibujo.toBitmap(LADO, LADO))

    /** Pone como ícono una imagen elegida, recortada al centro en cuadrado. */
    fun ponerIcono(clave: String, imagen: Uri) {
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(imagen).use { BitmapFactory.decodeStream(it, null, opciones) }
        var muestra = 1
        while (minOf(opciones.outWidth, opciones.outHeight) / (muestra * 2) >= LADO) muestra *= 2
        val original = app.contentResolver.openInputStream(imagen).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = muestra })
        } ?: error("No se pudo leer la imagen")
        val lado = minOf(original.width, original.height)
        val cuadrado = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
        guardar(clave, cuadrado.scale(LADO, LADO))
    }

    fun quitarIcono(clave: String) {
        icono(clave)?.delete()
        prefs.edit { remove("icono:$clave") }
        cambios++
    }

    /**
     * Los íconos propios de las apps (no los de las carpetas), por paquete:
     * para guardarlos en un tema.
     */
    fun iconosDeApps(): Map<String, File> = prefs.all.keys.asSequence()
        .filter { it.startsWith("icono:") && !it.startsWith("icono:carpeta:") }
        .mapNotNull { k ->
            val clave = k.removePrefix("icono:")
            val paquete = clave.substringBefore('/').substringBefore('#').takeIf { it.isNotBlank() } ?: return@mapNotNull null
            icono(clave)?.let { paquete to it }
        }.toMap()

    private fun guardar(clave: String, imagen: Bitmap) {
        carpeta.mkdirs()
        icono(clave)?.delete()
        // Un nombre nuevo cada vez, para que nada se quede con el dibujo viejo.
        val nombre = "${Integer.toHexString(clave.hashCode())}-${System.currentTimeMillis()}.png"
        File(carpeta, nombre).outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs.edit { putString("icono:$clave", nombre) }
        cambios++
    }

    companion object {
        const val LADO = 192

        /** Sube cada vez que cambia un ícono propio, para volver a dibujarlo. */
        var cambios by mutableIntStateOf(0)
            private set

        /** La clave del ícono propio de una carpeta. */
        fun deCarpeta(id: String) = "carpeta:$id"
    }
}
