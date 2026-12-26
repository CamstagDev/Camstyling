@file:OptIn(ExperimentalMaterial3Api::class)

package com.camstagdev.camstyling.sistema

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.camstagdev.camstyling.lanzador.SistemaDeInicio
import com.camstagdev.camstyling.lanzador.rememberPedirSerInicio
import com.camstagdev.camstyling.panel.ServicioPanel
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.Titulo

/** Cómo se da un permiso. */
private enum class Tipo {
    /** Android pregunta con un diálogo. */
    DIALOGO,

    /** Se prende en una pantalla de Ajustes que la app abre. */
    ESPECIAL,

    /** Camstyling como app de inicio (lo elige Android). */
    INICIO,

    /** Android lo da al instalar, sin preguntar. */
    AUTOMATICO,
}

/**
 * Un permiso de Camstyling: para qué sirve, qué partes de la app lo usan y
 * cómo se da o se quita.
 */
private class Permiso(
    val nombre: String,
    val explicacion: String,
    val usos: List<String>,
    val tipo: Tipo,
    /** Para los de diálogo: los permisos de Android que pide juntos. */
    val pedidos: Array<String> = emptyArray(),
    /** null = no aplica en esta versión de Android. */
    val concedido: (Context) -> Boolean?,
    /** Para los especiales: la pantalla de Ajustes donde se prende o se apaga. */
    val ajuste: ((Context) -> Intent)? = null,
)

private fun tiene(c: Context, vararg p: String) = p.all { ContextCompat.checkSelfPermission(c, it) == PackageManager.PERMISSION_GRANTED }

private fun ajustesDeLaApp(c: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))

private val PERMISOS: List<Permiso> = listOf(
    Permiso(
        "Acceso a notificaciones",
        "Ver lo que llega a la barra de notificaciones. Camstyling no lo manda a ningún lado: no tiene acceso a internet.",
        listOf(
            "Tonos: el sonido de cada app y de cada persona",
            "Avisos: historial, recordatorio de lo que no has abierto y linterna",
            "Inicio: los puntos de notificación de los íconos",
            "Panel: las notificaciones, la música y lo que está en curso",
            "Adicionales: animación al cargar y límite de carga",
        ),
        Tipo.ESPECIAL,
        concedido = { Permisos.puedeLeerNotificaciones(it) },
        ajuste = { c ->
            if (Build.VERSION.SDK_INT >= 30) {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    android.content.ComponentName(c, com.camstagdev.camstyling.avisos.EscuchaNotificaciones::class.java).flattenToString(),
                )
            } else {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            }
        },
    ),
    Permiso(
        "Accesibilidad (panel en todas las apps)",
        "Solo dibuja: una franja invisible arriba para bajar el panel y la capa de \"Atenuar más\". No lee lo que hay en la pantalla.",
        listOf(
            "Panel: bajarlo sobre cualquier app",
            "Panel: los botones Atenuar más, Captura y Bloquear",
        ),
        Tipo.ESPECIAL,
        concedido = { ServicioPanel.activo != null },
        ajuste = { Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
    ),
    Permiso(
        "Modificar ajustes del sistema",
        "Cambiar ajustes de sonido y de pantalla del teléfono.",
        listOf(
            "Tonos: poner el tono de llamada, de notificaciones y de alarma",
            "Panel: la barra de brillo y el botón de girar la pantalla",
        ),
        Tipo.ESPECIAL,
        concedido = { Settings.System.canWrite(it) },
        ajuste = { c -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${c.packageName}")) },
    ),
    Permiso(
        "Acceso a No molestar",
        "Poner el teléfono en silencio o en No molestar.",
        listOf(
            "Perfiles: el volumen de cada perfil y las horas de silencio",
            "Panel: el botón No molestar",
        ),
        Tipo.ESPECIAL,
        concedido = { it.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted },
        ajuste = { Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) },
    ),
    Permiso(
        "Pantalla completa",
        "Mostrar algo encima de todo, aunque el teléfono esté bloqueado.",
        listOf("Adicionales: la animación al conectar el cargador"),
        Tipo.ESPECIAL,
        concedido = { c -> if (Build.VERSION.SDK_INT >= 34) c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent() else null },
        ajuste = { c -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${c.packageName}")) },
    ),
    Permiso(
        "App de inicio",
        "Que Camstyling sea la pantalla que sale al tocar Inicio.",
        listOf("Inicio: el escritorio, el dock, el cajón, las carpetas y los gestos"),
        Tipo.INICIO,
        concedido = { SistemaDeInicio.esInicio(it) },
    ),
    Permiso(
        "Notificaciones",
        "Que Camstyling pueda mostrar sus propias notificaciones.",
        listOf(
            "Adicionales: el aviso del límite de carga y la animación al cargar",
            "Avisos: el recordatorio de lo que no has abierto",
        ),
        Tipo.DIALOGO,
        pedidos = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray(),
        concedido = { c -> if (Build.VERSION.SDK_INT >= 33) tiene(c, Manifest.permission.POST_NOTIFICATIONS) else null },
    ),
    Permiso(
        "Teléfono",
        "Saber cuándo está sonando una llamada.",
        listOf("Vibración: el patrón de las llamadas", "Llamadas: el tono que sube poco a poco"),
        Tipo.DIALOGO,
        pedidos = arrayOf(Manifest.permission.READ_PHONE_STATE),
        concedido = { tiene(it, Manifest.permission.READ_PHONE_STATE) },
    ),
    Permiso(
        "Registro de llamadas",
        "Android solo da el número de quien llama con este permiso.",
        listOf("Llamadas: decir en voz alta quién te llama"),
        Tipo.DIALOGO,
        pedidos = arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG),
        concedido = { tiene(it, Manifest.permission.READ_CALL_LOG) },
    ),
    Permiso(
        "Contactos",
        "Leer tus contactos y cambiarles el tono.",
        listOf("Tonos: un tono para cada contacto", "Inicio: buscar contactos desde la búsqueda", "Llamadas: el nombre de quien llama"),
        Tipo.DIALOGO,
        pedidos = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
        concedido = { tiene(it, Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS) },
    ),
    Permiso(
        "Calendario",
        "Leer el próximo evento de tu calendario.",
        listOf("Inicio: el próximo evento en \"De un vistazo\""),
        Tipo.DIALOGO,
        pedidos = arrayOf(Manifest.permission.READ_CALENDAR),
        concedido = { tiene(it, Manifest.permission.READ_CALENDAR) },
    ),
    Permiso(
        "Dispositivos cercanos (Bluetooth)",
        "Saber cuándo se conectan unos audífonos.",
        listOf("Perfiles: cambiar de perfil al conectar audífonos", "Panel: si el Bluetooth está prendido"),
        Tipo.DIALOGO,
        pedidos = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_CONNECT) else emptyArray(),
        concedido = { c -> if (Build.VERSION.SDK_INT >= 31) tiene(c, Manifest.permission.BLUETOOTH_CONNECT) else null },
    ),
    Permiso("Vibrar", "", listOf("Vibración, Avisos y Adicionales"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Fondo de pantalla", "", listOf("El fondo de los temas"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Ver las apps instaladas", "", listOf("Inicio, cajón, búsqueda, widgets y reglas por app"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Pedir desinstalar apps", "", listOf("Inicio: \"Desinstalar\" en el menú de una app (Android siempre pregunta)"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Bajar la barra de notificaciones", "", listOf("Inicio: el gesto hacia abajo y el botón del panel"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Ver el estado del Wi-Fi", "", listOf("Panel: si el Wi-Fi está prendido"), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Huella o bloqueo del teléfono", "", listOf("Apps ocultas: \"Olvidé la contraseña\""), Tipo.AUTOMATICO, concedido = { true }),
    Permiso("Arrancar al prender el teléfono", "", listOf("Perfiles y fondos del tema: volver a armar sus horarios"), Tipo.AUTOMATICO, concedido = { true }),
)

/**
 * Todos los permisos que Camstyling puede usar. Al tocar uno se ve qué partes
 * de la app lo necesitan, y se puede dar o quitar desde ahí.
 */
@Composable
fun PantallaPermisos(vecesAlFrente: Int, alVolver: () -> Unit) {
    val contexto = LocalContext.current
    var cambios by remember { mutableIntStateOf(0) }
    var abierto by remember { mutableStateOf<String?>(null) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { cambios++ }
    val serInicio = rememberPedirSerInicio()

    fun abrir(intento: Intent) {
        runCatching { contexto.startActivity(intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { contexto.startActivity(ajustesDeLaApp(contexto).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Permisos") },
                navigationIcon = { IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver") } },
            )
        },
    ) { margen ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(margen)) {
            item { Explicacion(Modulo.PERMISOS.descripcion) }
            val grupos = listOf(
                "Accesos especiales" to PERMISOS.filter { it.tipo == Tipo.ESPECIAL || it.tipo == Tipo.INICIO },
                "Permisos con diálogo" to PERMISOS.filter { it.tipo == Tipo.DIALOGO },
                "Los da Android solo" to PERMISOS.filter { it.tipo == Tipo.AUTOMATICO },
            )
            grupos.forEach { (titulo, lista) ->
                item { Titulo(titulo) }
                items(lista, key = { it.nombre }) { p ->
                    // vecesAlFrente: al volver de Ajustes se vuelve a mirar si se dio.
                    val estado = remember(vecesAlFrente, cambios) { runCatching { p.concedido(contexto) }.getOrNull() }
                    FilaPermiso(
                        p = p,
                        estado = estado,
                        abierto = abierto == p.nombre,
                        alTocar = { abierto = if (abierto == p.nombre) null else p.nombre },
                        alDar = {
                            when (p.tipo) {
                                Tipo.DIALOGO -> if (p.pedidos.isNotEmpty()) pedir.launch(p.pedidos)
                                Tipo.ESPECIAL -> p.ajuste?.let { abrir(it(contexto)) }
                                Tipo.INICIO -> serInicio()
                                Tipo.AUTOMATICO -> Unit
                            }
                        },
                        alQuitar = {
                            when (p.tipo) {
                                // Android no deja que una app se quite un permiso: se apaga en su pantalla de Ajustes.
                                Tipo.DIALOGO -> abrir(ajustesDeLaApp(contexto))
                                Tipo.ESPECIAL -> p.ajuste?.let { abrir(it(contexto)) }
                                Tipo.INICIO -> SistemaDeInicio.abrirAjustesDeInicio(contexto)
                                Tipo.AUTOMATICO -> Unit
                            }
                        },
                    )
                }
            }
            item {
                Explicacion(
                    "Android no deja que una app se quite un permiso sola: \"Quitar\" abre la pantalla de Ajustes donde se apaga. " +
                        "Si negaste un permiso dos veces, Android ya no vuelve a preguntar y \"Dar\" también te lleva ahí.",
                )
            }
        }
    }
}

@Composable
private fun FilaPermiso(p: Permiso, estado: Boolean?, abierto: Boolean, alTocar: () -> Unit, alDar: () -> Unit, alQuitar: () -> Unit) {
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable(onClick = alTocar)) {
            Icon(
                if (estado == true) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (estado == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        p.tipo == Tipo.AUTOMATICO -> "Siempre dado"
                        estado == null -> "No hace falta en tu versión de Android"
                        estado -> "Dado"
                        else -> "Sin dar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (abierto) {
            if (p.explicacion.isNotBlank()) Explicacion(p.explicacion)
            Text("Lo usan:", style = MaterialTheme.typography.bodyLarge)
            p.usos.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            if (p.tipo != Tipo.AUTOMATICO && estado != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (estado) OutlinedButton(onClick = alQuitar) { Text("Quitar") }
                    else FilledTonalButton(onClick = alDar) { Text("Dar") }
                }
            }
        }
    }
}
