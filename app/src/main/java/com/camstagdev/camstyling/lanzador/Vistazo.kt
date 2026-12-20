package com.camstagdev.camstyling.lanzador

import android.Manifest
import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.colorTextoInicio
import com.camstagdev.camstyling.temas.familia
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "De un vistazo": la fecha, la próxima alarma y el próximo evento del
 * calendario, bajo la hora del inicio. Se lee cada vez que el inicio vuelve
 * a verse; no hay nada corriendo en segundo plano.
 */
object Vistazo {

    class Linea(val texto: String, val icono: ImageVector, val abrir: (Context) -> Unit)

    fun puedeLeerCalendario(contexto: Context): Boolean =
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** "7:00 · mañana" para la próxima alarma, o null si no hay. */
    fun alarma(contexto: Context): Linea? {
        val proxima = contexto.getSystemService(AlarmManager::class.java)?.nextAlarmClock ?: return null
        val texto = "${hora(contexto, proxima.triggerTime)}${cuando(proxima.triggerTime)}"
        return Linea(texto, Icons.Outlined.Alarm) { c ->
            runCatching { c.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    /** El próximo evento de hoy o mañana (el que está pasando ahora también cuenta). Fuera del hilo principal. */
    fun evento(contexto: Context): Linea? {
        if (!puedeLeerCalendario(contexto)) return null
        val ahora = System.currentTimeMillis()
        val hasta = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 2); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        val columnas = arrayOf(
            CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY,
        )
        return runCatching {
            CalendarContract.Instances.query(contexto.contentResolver, columnas, ahora, hasta)?.use { c ->
                var mejor: Linea? = null
                var mejorInicio = Long.MAX_VALUE
                while (c.moveToNext()) {
                    val fin = c.getLong(3)
                    val inicio = c.getLong(2)
                    val todoElDia = c.getInt(4) == 1
                    if (fin <= ahora || todoElDia || inicio >= mejorInicio) continue
                    val id = c.getLong(0)
                    val titulo = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Sin título)"
                    val momento = if (inicio <= ahora) "ahora" else "${hora(contexto, inicio)}${cuando(inicio)}"
                    mejorInicio = inicio
                    mejor = Linea("$titulo · $momento", Icons.Outlined.Event) { ctx ->
                        runCatching {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                }
                mejor
            }
        }.getOrNull()
    }

    private fun hora(contexto: Context, ms: Long): String = DateFormat.getTimeFormat(contexto).format(Date(ms))

    private fun cuando(ms: Long): String = when {
        DateUtils.isToday(ms) -> ""
        DateUtils.isToday(ms - DateUtils.DAY_IN_MILLIS) -> " · mañana"
        else -> " · " + java.text.SimpleDateFormat("EEE d", java.util.Locale.getDefault()).format(Date(ms))
    }
}

/** Las líneas de "De un vistazo", con la letra y los colores del tema. [conFecha] si la hora está escondida. */
@Composable
fun DeUnVistazo(lanzador: Lanzador, conFecha: Boolean) {
    val e = lanzador.escritorio
    val tema = LocalTema.current
    val lineas by produceState(emptyList<Vistazo.Linea>(), lanzador.vecesAlFrente, e.vistazoCalendario) {
        value = withContext(Dispatchers.IO) {
            listOfNotNull(Vistazo.alarma(lanzador), if (e.vistazoCalendario) Vistazo.evento(lanzador) else null)
        }
    }
    val letra = remember(tema) { familia(tema) }
    val estilo = TextStyle(
        color = colorTextoInicio(tema),
        fontFamily = letra,
        fontSize = 15.sp,
        shadow = if (tema.inicio.sombraTexto) Shadow(androidx.compose.ui.graphics.Color(0x66000000), blurRadius = 6f) else null,
    )
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (conFecha) {
            val hoy = remember(lanzador.vecesAlFrente) {
                java.text.SimpleDateFormat("EEEE d 'de' MMMM", java.util.Locale.getDefault()).format(Date())
            }
            Text(hoy.replaceFirstChar { it.uppercase() }, style = estilo.copy(fontSize = 18.sp))
        }
        lineas.forEach { l ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { l.abrir(lanzador) }.padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Icon(l.icono, contentDescription = null, tint = tema.colores.acento, modifier = Modifier.size(16.dp))
                Text(l.texto, style = estilo, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
