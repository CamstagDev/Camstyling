package com.camstagdev.camstyling.temas

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.camstagdev.camstyling.fondos.AjustesFondos
import com.camstagdev.camstyling.fondos.Fondos
import com.camstagdev.camstyling.fondos.Imagen
import com.camstagdev.camstyling.fondos.INTERVALOS
import com.camstagdev.camstyling.fondos.Orden

/**
 * Las carpetas de fotos que se eligieron para los fondos de un tema, en
 * lugar de su imagen: una para el fondo fijo y una por cada parte del día.
 * Son carpetas de este teléfono, así que se guardan aquí y no en el tema
 * (no viajan en el .zip). El orden y cada cuánto cambian valen para todas.
 */
class CarpetasDeFondo(contexto: Context) {

    private val app = contexto.applicationContext
    private val prefs = app.getSharedPreferences("fondos-carpetas", Context.MODE_PRIVATE)

    fun carpeta(temaId: String, parte: String): Uri? = prefs.getString(clave(temaId, parte), null)?.let(Uri::parse)

    /** Si el tema tiene carpeta en alguna de sus partes. */
    fun tieneAlguna(temaId: String): Boolean = PARTES.any { carpeta(temaId, it) != null }

    /** Guarda la carpeta (o la quita con null) y se queda con el permiso para leerla también tras reiniciar. */
    fun poner(temaId: String, parte: String, nueva: Uri?) {
        val anterior = carpeta(temaId, parte)
        val resolver = app.contentResolver
        if (nueva != null) resolver.takePersistableUriPermission(nueva, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        prefs.edit {
            if (nueva == null) remove(clave(temaId, parte)) else putString(clave(temaId, parte), nueva.toString())
            remove(ULTIMA + clave(temaId, parte))
        }
        if (anterior != null && anterior != nueva && !enUso(anterior)) {
            runCatching { resolver.releasePersistableUriPermission(anterior, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        cambios++
    }

    /** Al personalizar un tema: la copia usa las mismas carpetas que el original. */
    fun copiar(desde: String, hacia: String) {
        PARTES.forEach { parte -> carpeta(desde, parte)?.let { prefs.edit { putString(clave(hacia, parte), it.toString()) } } }
        cambios++
    }

    /** Si otra parte (de este u otro tema) todavía usa la carpeta: entonces su permiso no se suelta. */
    private fun enUso(carpeta: Uri): Boolean =
        prefs.all.any { (k, v) -> !k.startsWith(ULTIMA) && k.contains('|') && v == carpeta.toString() } ||
            AjustesFondos(app).let { it.carpeta == carpeta || it.carpetaNoche == carpeta }

    var orden: Orden
        get() = Orden.entries.firstOrNull { it.name == prefs.getString(ORDEN, null) } ?: Orden.AL_AZAR
        set(valor) { prefs.edit { putString(ORDEN, valor.name) }; cambios++ }

    /** Cada cuántas horas cambia la foto dentro de la misma parte. */
    var horas: Int
        get() = prefs.getInt(HORAS, 24).takeIf { it in INTERVALOS } ?: 24
        set(valor) { prefs.edit { putInt(HORAS, valor) }; cambios++ }

    var ultimoCambio: Long
        get() = prefs.getLong(ULTIMO_CAMBIO, 0)
        set(valor) = prefs.edit { putLong(ULTIMO_CAMBIO, valor) }

    fun ultimaImagen(temaId: String, parte: String): String? = prefs.getString(ULTIMA + clave(temaId, parte), null)

    fun ponerUltimaImagen(temaId: String, parte: String, nombre: String) = prefs.edit { putString(ULTIMA + clave(temaId, parte), nombre) }

    /** La foto que sigue de la carpeta, según el orden (sin repetir la última si hay más). */
    fun siguiente(temaId: String, parte: String): Imagen? {
        val carpeta = carpeta(temaId, parte) ?: return null
        val imagenes = Fondos.imagenes(app, carpeta)
        if (imagenes.isEmpty()) return null
        val ultima = ultimaImagen(temaId, parte)
        return when (orden) {
            Orden.AL_AZAR -> imagenes.filter { it.nombre != ultima }.ifEmpty { imagenes }.random()
            Orden.EN_ORDEN -> imagenes[(imagenes.indexOfFirst { it.nombre == ultima } + 1) % imagenes.size]
        }
    }

    /** Si todavía falta pasar al tema lo del antiguo menú Fondos. */
    fun porTraer(): Boolean = !prefs.getBoolean(MIGRADO, false)

    /**
     * Una sola vez: lo que estaba en el antiguo menú Fondos (fotos de una
     * carpeta, con otra de noche) pasa al tema en uso, para no perderlo.
     */
    fun traerLoDeAntes(tema: Tema) {
        if (prefs.getBoolean(MIGRADO, false)) return
        val viejo = AjustesFondos(app)
        val dia = viejo.carpeta
        if (viejo.activo && dia != null && !tieneAlguna(tema.id)) {
            val noche = viejo.carpetaNoche?.takeIf { viejo.noche }
            if (tema.inicio.fondosPorHora.activo) {
                poner(tema.id, ParteDelDia.MANANA.clave, dia)
                poner(tema.id, ParteDelDia.TARDE.clave, dia)
                poner(tema.id, ParteDelDia.NOCHE.clave, noche ?: dia)
            } else {
                poner(tema.id, FIJO, dia)
            }
            prefs.edit { putString(ORDEN, viejo.orden.name); putInt(HORAS, viejo.horas) }
        }
        prefs.edit { putBoolean(MIGRADO, true) }
    }

    companion object {
        /** La parte del fondo fijo (el tema sin fondos por hora). */
        const val FIJO = "fijo"
        val PARTES = listOf(FIJO) + ParteDelDia.entries.map { it.clave }

        private const val ORDEN = "orden"
        private const val HORAS = "horas"
        private const val ULTIMO_CAMBIO = "ultimo_cambio"
        private const val ULTIMA = "ultima:"
        private const val MIGRADO = "migrado"

        private fun clave(temaId: String, parte: String) = "$temaId|$parte"

        /** Sube con cada cambio, para que las pantallas vuelvan a leer. */
        var cambios by mutableIntStateOf(0)
            private set
    }
}
