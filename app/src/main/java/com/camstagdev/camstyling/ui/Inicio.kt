package com.camstagdev.camstyling.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.lanzador.Lanzador
import com.camstagdev.camstyling.lanzador.SistemaDeInicio
import com.camstagdev.camstyling.lanzador.rememberPedirSerInicio
import com.camstagdev.camstyling.sistema.Respaldo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Cada herramienta de la app. Una nueva se agrega aquí y en MainActivity.
 * En el inicio solo se ven el ícono y el título; la descripción va arriba de su pantalla.
 */
/** Cómo se agrupan los módulos en la pantalla principal. */
enum class Grupo(val titulo: String) {
    ESTILO("Inicio y estilo"),
    SONIDO("Sonido y vibración"),
    EXTRAS("Avisos y extras"),
    SISTEMA("Sistema"),
}

enum class Modulo(val titulo: String, val descripcion: String, val icono: ImageVector, val grupo: Grupo) {
    TEMAS(
        "Temas",
        "Colores, letras, imágenes, íconos, reloj, animaciones y fondos por hora del inicio y el panel. Elige, importa o personaliza uno pieza por pieza.",
        Icons.Outlined.Palette,
        Grupo.ESTILO,
    ),
    FONDOS(
        "Fondos",
        "Fondo de inicio y de bloqueo: una imagen, o que cambie solo con las fotos de una carpeta, con otra de noche.",
        Icons.Outlined.Wallpaper,
        Grupo.ESTILO,
    ),
    OCULTAS(
        "Apps ocultas",
        "Apps que no salen en el inicio, el cajón ni la búsqueda. Se ven, se abren y se ocultan aquí, con contraseña.",
        Icons.Outlined.VisibilityOff,
        Grupo.ESTILO,
    ),
    TONOS(
        "Tonos",
        "Tono de llamada, notificaciones y alarma; sonidos por app, por contacto y por persona.",
        Icons.Outlined.MusicNote,
        Grupo.SONIDO,
    ),
    VIBRACION(
        "Vibración",
        "Patrones de vibración para llamadas y para cada app: los de siempre, los tuyos o al ritmo de un sonido.",
        Icons.Outlined.Vibration,
        Grupo.SONIDO,
    ),
    LLAMADAS(
        "Llamadas",
        "Tono que empieza bajito y sube, y una voz que dice quién te llama (a todos, a algunos o solo en ciertos perfiles).",
        Icons.Outlined.Call,
        Grupo.SONIDO,
    ),
    PERFILES(
        "Perfiles",
        "Tonos, vibración y volumen por horario (trabajo, noche, fin de semana) y horas de silencio con excepciones.",
        Icons.Outlined.Schedule,
        Grupo.SONIDO,
    ),
    AVISOS(
        "Avisos",
        "Historial de notificaciones, recordatorio de lo que sigue sin abrir y linterna al llegar algo importante.",
        Icons.Outlined.NotificationsActive,
        Grupo.EXTRAS,
    ),
    ADICIONALES(
        "Adicionales",
        "Detalles extra que se prenden aparte: animación al cargar y límite de carga.",
        Icons.Outlined.AutoAwesome,
        Grupo.EXTRAS,
    ),
    PERMISOS(
        "Permisos",
        "Todos los permisos que Camstyling puede usar: qué partes de la app los necesitan, y darlos o quitarlos.",
        Icons.Outlined.Shield,
        Grupo.SISTEMA,
    ),
    ;

    /** Fondos se abre desde Temas (y desde el botón "Fondo" del inicio), no desde la lista. */
    val enLaLista: Boolean get() = this != FONDOS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaInicio(vecesAlFrente: Int, alAbrir: (Modulo) -> Unit, alGuia: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Camstyling") },
                actions = { TextButton(onClick = alGuia) { Text("Guía de inicio") } },
            )
        },
    ) { margen ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(margen),
        ) {
            item { TarjetaLanzador(vecesAlFrente) }
            Grupo.entries.forEach { grupo ->
                item(key = grupo.name) { Titulo(grupo.titulo) }
                items(Modulo.entries.filter { it.grupo == grupo && it.enLaLista }, key = { it.name }) { modulo -> TarjetaModulo(modulo, alAbrir) }
            }
            item { TarjetaRespaldo() }
        }
    }
}

/** Camstyling como pantalla de inicio. */
@Composable
private fun TarjetaLanzador(vecesAlFrente: Int) {
    val contexto = LocalContext.current
    val esInicio = remember(vecesAlFrente) { SistemaDeInicio.esInicio(contexto) }
    Tarjeta {
        Text("Pantalla de inicio", style = MaterialTheme.typography.titleMedium)
        Explicacion(
            if (esInicio) {
                "Camstyling es tu app de inicio. Mantén presionado un espacio vacío del inicio para sus ajustes y widgets."
            } else {
                "Camstyling también es una app de inicio: páginas, dock, cajón de apps con buscador, carpetas, " +
                    "widgets y un panel propio al deslizar hacia abajo. Puedes volver a la de antes cuando quieras."
            },
        )
        val pedirSerInicio = rememberPedirSerInicio()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!esInicio) {
                FilledTonalButton(onClick = pedirSerInicio) { Text("Usar como inicio") }
            }
            OutlinedButton(onClick = { contexto.startActivity(Intent(contexto, Lanzador::class.java)) }) { Text("Ver el inicio") }
        }
    }
}

/** Guardar todos los ajustes en un archivo y volver a ponerlos desde él. */
@Composable
private fun TarjetaRespaldo() {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    fun hacer(accion: () -> Unit, listo: String) {
        alcance.launch {
            val resultado = withContext(Dispatchers.IO) { runCatching(accion) }
            Toast.makeText(
                contexto,
                if (resultado.isSuccess) listo else resultado.exceptionOrNull()?.message ?: "No se pudo",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { destino: Uri? ->
        if (destino != null) hacer({ Respaldo.guardar(contexto, destino) }, "Respaldo guardado")
    }
    val restaurar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { origen: Uri? ->
        if (origen != null) hacer({ Respaldo.restaurar(contexto, origen) }, "Ajustes restaurados")
    }

    Tarjeta {
        Text("Respaldo", style = MaterialTheme.typography.titleMedium)
        Explicacion(
            "Guarda en un archivo todo: reglas, patrones, perfiles, fondos, avisos, adicionales, el inicio " +
                "(páginas, dock, carpetas, widgets y ajustes), los temas, el panel y los íconos y nombres propios. " +
                "Restaurar reemplaza lo de ahora. No guarda cuáles apps están ocultas ni su contraseña. Los tonos, " +
                "las carpetas elegidas y los widgets dependen de que existan en el teléfono.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { guardar.launch("camstyling-respaldo.zip") }) { Text("Guardar") }
            OutlinedButton(onClick = { restaurar.launch(arrayOf("application/zip", "application/json", "text/plain", "application/octet-stream")) }) {
                Text("Restaurar")
            }
        }
    }
}

@Composable
private fun TarjetaModulo(modulo: Modulo, alAbrir: (Modulo) -> Unit) {
    Card(
        onClick = { alAbrir(modulo) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(modulo.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Text(modulo.titulo, style = MaterialTheme.typography.titleMedium)
        }
    }
}
