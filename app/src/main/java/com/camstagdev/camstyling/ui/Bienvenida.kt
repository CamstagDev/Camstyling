@file:OptIn(ExperimentalMaterial3Api::class)

package com.camstagdev.camstyling.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.camstagdev.camstyling.lanzador.SistemaDeInicio
import com.camstagdev.camstyling.lanzador.rememberPedirSerInicio
import com.camstagdev.camstyling.panel.ServicioPanel
import com.camstagdev.camstyling.sistema.Permisos

/**
 * La primera vez: una bienvenida que pide las cosas en orden, una por
 * pantalla, y cada una se puede saltar. Se vuelve a abrir desde Camstyling
 * ("Guía de inicio").
 */
object Bienvenida {
    private fun prefs(contexto: Context) = contexto.applicationContext.getSharedPreferences("bienvenida", Context.MODE_PRIVATE)
    fun vista(contexto: Context): Boolean = prefs(contexto).getBoolean("vista", false)
    fun marcarVista(contexto: Context) = prefs(contexto).edit { putBoolean("vista", true) }
}

/** Un paso: qué es, para qué sirve, si ya está y cómo darlo. */
private class Paso(
    val titulo: String,
    val explicacion: String,
    val listo: (Context) -> Boolean,
    val boton: String,
    /** Abre Ajustes; los permisos con diálogo usan [permiso]. */
    val abrir: ((Context) -> Unit)? = null,
    val permiso: String? = null,
    /** El paso de "usar como inicio" (necesita su propio pedido con resultado). */
    val esInicio: Boolean = false,
)

private val PASOS: List<Paso> = buildList {
    add(Paso(
        "Usar Camstyling como inicio",
        "Páginas, dock, cajón con buscador, carpetas, widgets y el panel propio. Puedes volver al inicio de antes cuando quieras.",
        { SistemaDeInicio.esInicio(it) }, "Usar como inicio",
        esInicio = true,
    ))
    add(Paso(
        "Acceso a notificaciones",
        "Para los puntos de los íconos, los tonos por regla, el historial y los recordatorios. Solo lee lo que llega; nada sale del teléfono (no tiene internet).",
        { Permisos.puedeLeerNotificaciones(it) }, "Dar acceso",
        abrir = { Permisos.abrirLeerNotificaciones(it) },
    ))
    if (Build.VERSION.SDK_INT >= 33) {
        add(Paso(
            "Notificaciones de Camstyling",
            "Para la animación al cargar y los recordatorios. Camstyling casi no manda notificaciones.",
            { NotificationManagerCompat.from(it).areNotificationsEnabled() }, "Permitir",
            permiso = Manifest.permission.POST_NOTIFICATIONS,
        ))
    }
    add(Paso(
        "Panel en todas las apps",
        "El panel propio baja desde arriba también sobre otras apps, y el doble toque puede bloquear la pantalla. Se prende \"Camstyling\" en Accesibilidad; solo dibuja una franja invisible arriba, no lee la pantalla.",
        { ServicioPanel.activo != null }, "Abrir Accesibilidad",
        abrir = { it.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
    ))
    add(Paso(
        "No molestar",
        "Para que los perfiles pongan silencio y las horas de silencio dejen pasar solo lo que elijas.",
        { Permisos.puedeCambiarNoMolestar(it) }, "Dar acceso",
        abrir = { Permisos.abrirNoMolestar(it) },
    ))
    add(Paso(
        "Cambiar tonos del sistema",
        "Para poner tus tonos de llamada, notificación y alarma.",
        { Permisos.puedeCambiarTonos(it) }, "Dar acceso",
        abrir = { Permisos.abrirCambiarTonos(it) },
    ))
    add(Paso(
        "Contactos",
        "Para el tono de cada contacto y para buscar contactos desde el cajón.",
        { ContextCompat.checkSelfPermission(it, Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED },
        "Permitir",
        permiso = Manifest.permission.READ_CONTACTS,
    ))
}

@Composable
fun PantallaBienvenida(vecesAlFrente: Int, alTerminar: () -> Unit) {
    val contexto = LocalContext.current
    var numero by rememberSaveable { mutableIntStateOf(-1) }
    var pedidos by remember { mutableIntStateOf(0) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { pedidos++ }
    val pedirSerInicio = rememberPedirSerInicio()

    fun terminar() {
        Bienvenida.marcarVista(contexto)
        alTerminar()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bienvenida") },
                actions = { if (numero < PASOS.size) TextButton(onClick = ::terminar) { Text("Saltar todo") } },
            )
        },
    ) { margen ->
        Column(
            Modifier.fillMaxSize().padding(margen).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                numero < 0 -> {
                    Text("Hola", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Camstyling es tu pantalla de inicio y mucho más: temas, panel propio, tonos, vibración, perfiles y avisos. " +
                            "Te pido unas cosas, de a una, para que todo funcione. Cada una se puede saltar y dar después.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    FilledTonalButton(onClick = { numero = 0 }) { Text("Empezar") }
                }
                numero >= PASOS.size -> {
                    Text("Listo", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Lo que saltaste se puede dar después en cada módulo. Esta guía se vuelve a abrir desde Camstyling > Guía de inicio.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    FilledTonalButton(onClick = ::terminar) { Text("Ir a Camstyling") }
                }
                else -> {
                    val paso = PASOS[numero]
                    // Se vuelve a mirar al volver de Ajustes o del diálogo.
                    val listo = remember(numero, vecesAlFrente, pedidos) { paso.listo(contexto) }
                    LinearProgressIndicator(progress = { (numero + 1f) / PASOS.size }, modifier = Modifier.fillMaxWidth())
                    Text("Paso ${numero + 1} de ${PASOS.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(paso.titulo, style = MaterialTheme.typography.headlineSmall)
                    Text(paso.explicacion, style = MaterialTheme.typography.bodyLarge)
                    if (listo) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Ya está", style = MaterialTheme.typography.titleMedium)
                        }
                        FilledTonalButton(onClick = { numero++ }) { Text("Siguiente") }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = {
                                if (paso.esInicio) pedirSerInicio()
                                paso.permiso?.let { pedir.launch(it) }
                                paso.abrir?.let { a -> runCatching { a(contexto) } }
                            }) { Text(paso.boton) }
                            OutlinedButton(onClick = { numero++ }) { Text("Saltar") }
                        }
                    }
                    if (numero > 0) TextButton(onClick = { numero-- }) { Text("Atrás") }
                }
            }
        }
    }
}
