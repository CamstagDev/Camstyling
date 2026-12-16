package com.camstagdev.camstyling.lanzador

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.camstagdev.camstyling.temas.LocalTema
import java.text.Normalizer

/** Algo que el buscador del cajón encontró, además de las apps. */
class Resultado(val titulo: String, val detalle: String?, val icono: ImageVector, val accion: (Context) -> Unit)

/**
 * El buscador del cajón, todo sin internet: cuentas y conversiones, ajustes
 * del teléfono y contactos (si se dio el permiso y está prendido).
 */
object Busqueda {

    private class Ajuste(val nombre: String, val claves: String, val accion: String)

    private val AJUSTES = listOf(
        Ajuste("Wi-Fi", "wifi wi-fi internet red inalambrica", Settings.ACTION_WIFI_SETTINGS),
        Ajuste("Bluetooth", "bluetooth audifonos auriculares", Settings.ACTION_BLUETOOTH_SETTINGS),
        Ajuste("Datos móviles", "datos moviles red sim operador", Settings.ACTION_DATA_ROAMING_SETTINGS),
        Ajuste("Modo avión", "avion vuelo", Settings.ACTION_AIRPLANE_MODE_SETTINGS),
        Ajuste("Pantalla", "pantalla brillo tamano letra modo oscuro", Settings.ACTION_DISPLAY_SETTINGS),
        Ajuste("Sonido", "sonido volumen tono vibracion", Settings.ACTION_SOUND_SETTINGS),
        Ajuste("Batería", "bateria ahorro energia carga", Intent.ACTION_POWER_USAGE_SUMMARY),
        Ajuste("Apps", "apps aplicaciones", Settings.ACTION_APPLICATION_SETTINGS),
        Ajuste("Notificaciones", "notificaciones avisos", "android.settings.NOTIFICATION_SETTINGS"),
        Ajuste("Almacenamiento", "almacenamiento memoria espacio", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
        Ajuste("Ubicación", "ubicacion gps localizacion", Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        Ajuste("Seguridad", "seguridad bloqueo pin huella contrasena", Settings.ACTION_SECURITY_SETTINGS),
        Ajuste("Privacidad", "privacidad permisos", Settings.ACTION_PRIVACY_SETTINGS),
        Ajuste("Accesibilidad", "accesibilidad", Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Ajuste("Fecha y hora", "fecha hora zona horaria", Settings.ACTION_DATE_SETTINGS),
        Ajuste("Idioma y teclado", "idioma teclado lenguaje", Settings.ACTION_LOCALE_SETTINGS),
        Ajuste("NFC", "nfc pagos", Settings.ACTION_NFC_SETTINGS),
        Ajuste("No molestar", "no molestar silencio", Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS),
        Ajuste("Compartir internet", "zona wifi hotspot compartir conexion anclaje", Settings.ACTION_WIRELESS_SETTINGS),
        Ajuste("Opciones de desarrollador", "desarrollador programador depuracion usb", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        Ajuste("Acerca del teléfono", "acerca telefono informacion version android", Settings.ACTION_DEVICE_INFO_SETTINGS),
        Ajuste("Ajustes", "ajustes configuracion", Settings.ACTION_SETTINGS),
    )

    fun sinAcentos(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    fun calculo(texto: String): Resultado? = Calculadora.resolver(texto)?.let { r ->
        Resultado(r, "Toca para copiar", Icons.Outlined.Calculate) { c ->
            val valor = r.substringAfterLast("= ").substringBefore(" ")
            c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Resultado", valor))
            Toast.makeText(c, "Copiado: $valor", Toast.LENGTH_SHORT).show()
        }
    }

    fun ajustes(texto: String): List<Resultado> {
        val t = sinAcentos(texto.trim()).lowercase()
        if (t.length < 2) return emptyList()
        return AJUSTES.filter { sinAcentos(it.nombre).lowercase().contains(t) || it.claves.split(' ').any { c -> c.startsWith(t) } }
            .take(4)
            .map { a ->
                Resultado(a.nombre, "Ajustes del teléfono", Icons.Outlined.Settings) { c ->
                    val abierto = runCatching { c.startActivity(Intent(a.accion).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
                    if (!abierto) runCatching { c.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
    }

    fun puedeLeerContactos(contexto: Context): Boolean =
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** Hasta 5 contactos que coinciden. Llamarlo fuera del hilo principal. */
    fun contactos(contexto: Context, texto: String): List<Resultado> {
        val t = texto.trim()
        if (t.length < 2 || !puedeLeerContactos(contexto)) return emptyList()
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(t))
        val columnas = arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
        return runCatching {
            contexto.contentResolver.query(uri, columnas, null, null, ContactsContract.Contacts.SORT_KEY_PRIMARY)?.use { c ->
                buildList {
                    while (c.moveToNext() && size < 5) {
                        val id = c.getLong(0)
                        val clave = c.getString(1)
                        val nombre = c.getString(2) ?: continue
                        val ver = ContactsContract.Contacts.getLookupUri(id, clave)
                        add(Resultado(nombre, "Contacto", Icons.Outlined.Person) { ctx ->
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, ver).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        })
                    }
                }
            }
        }.getOrNull().orEmpty()
    }
}

/** Una fila de resultado en el cajón, con los colores del tema. */
@Composable
fun FilaResultado(r: Resultado, alTocar: () -> Unit) {
    val tema = LocalTema.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = alTocar).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(r.icono, contentDescription = null, tint = tema.colores.acento, modifier = Modifier.size(24.dp))
        Column(Modifier.padding(start = 16.dp)) {
            Text(r.titulo, color = tema.colores.textoInicio, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            r.detalle?.let { Text(it, color = tema.colores.textoInicio.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
