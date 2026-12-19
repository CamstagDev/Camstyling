@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.camstagdev.camstyling.panel

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.camstagdev.camstyling.MainActivity
import com.camstagdev.camstyling.adicionales.AjustesAdicionales
import com.camstagdev.camstyling.avisos.EscuchaNotificaciones
import com.camstagdev.camstyling.perfiles.Perfiles
import com.camstagdev.camstyling.temas.AjustesMini
import com.camstagdev.camstyling.temas.EstiloBateria
import com.camstagdev.camstyling.temas.Tema
import com.camstagdev.camstyling.temas.rememberImagenDelTema
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.nombreDeApp
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/** Lo que recibe cada pieza del panel. */
class ContextoPieza(
    val tema: Tema,
    /** Sube después de cada acción: las piezas releen su estado. */
    val version: Int,
    val refrescar: () -> Unit,
    val cerrar: () -> Unit,
    /** true si el panel está sobre otra app (servicio de accesibilidad); false si está en el inicio. */
    val enSistema: Boolean,
    /** Pasa del mini al panel completo (por ejemplo, para escribir una respuesta con espacio). */
    val abrirCompleto: () -> Unit = {},
)

/**
 * Las piezas que un tema puede poner en el panel, por id, en el orden que
 * diga "piezas" en su tema.json. Para agregar una nueva: sumarla aquí y en
 * docs/temas.md.
 */
object Piezas {
    val todas: Map<String, @Composable (ContextoPieza) -> Unit> = mapOf(
        "adorno" to @Composable { c: ContextoPieza -> Adorno(c) },
        "encabezado" to @Composable { c: ContextoPieza -> Encabezado(c) },
        "brillo" to @Composable { c: ContextoPieza -> Brillo(c) },
        "interruptores" to @Composable { c: ContextoPieza -> Cuadricula(c) },
        "multimedia" to @Composable { c: ContextoPieza -> Multimedia(c) },
        "encurso" to @Composable { c: ContextoPieza -> EnCurso(c) },
        "bateria" to @Composable { c: ContextoPieza -> Bateria(c) },
        "perfiles" to @Composable { c: ContextoPieza -> PerfilesRapidos(c) },
        "volumen" to @Composable { c: ContextoPieza -> Volumen(c) },
        "notificaciones" to @Composable { c: ContextoPieza -> Notificaciones(c) },
    )
}

/** Abre algo desde el panel (que puede estar sobre otra app) y lo cierra. */
internal fun abrirDesdePanel(contexto: Context, intento: Intent, c: ContextoPieza) {
    runCatching { contexto.startActivity(intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    c.cerrar()
}

@Composable
private fun Tarjeta(c: ContextoPieza, contenido: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(c.tema.formas.tarjeta.dp)).background(c.tema.colores.tarjeta).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { contenido() }
}

// ---------- adorno ----------

/** La imagen de adorno del tema (panel.adorno), de todo el ancho. */
@Composable
private fun Adorno(c: ContextoPieza) {
    val panel = c.tema.panel
    val imagen = rememberImagenDelTema(c.tema, panel.adorno, maximo = 1440) ?: return
    Image(
        imagen, contentDescription = null, contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxWidth().height(panel.altoAdorno.dp),
    )
}

// ---------- encabezado ----------

@Composable
private fun Encabezado(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            ahora = System.currentTimeMillis()
            delay(60_000 - ahora % 60_000)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(DateFormat.getTimeFormat(contexto).format(ahora), color = col.texto, fontSize = 36.sp, fontWeight = FontWeight.Light)
            Text(DateFormat.format("EEEE d 'de' MMMM", ahora).toString(), color = col.textoSuave)
        }
        IconButton(onClick = { abrirDesdePanel(contexto, Intent(contexto, MainActivity::class.java), c) }) {
            Icon(Icons.Outlined.Tune, contentDescription = "Camstyling", tint = col.texto)
        }
        IconButton(onClick = { abrirDesdePanel(contexto, Intent(Settings.ACTION_SETTINGS), c) }) {
            Icon(Icons.Outlined.Settings, contentDescription = "Ajustes", tint = col.texto)
        }
    }
}

// ---------- brillo ----------

@Composable
private fun Brillo(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val resolver = contexto.contentResolver
    val puede = remember(c.version) { Settings.System.canWrite(contexto) }
    var valor by remember(c.version) {
        mutableStateOf(sqrt(Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f))
    }
    var automatico by remember(c.version) {
        mutableStateOf(
            Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
        )
    }
    if (!puede) {
        Tarjeta(c) {
            Text("Para cambiar el brillo desde aquí hace falta \"Modificar ajustes del sistema\".", color = col.textoSuave)
            TextButton(onClick = {
                abrirDesdePanel(contexto, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${contexto.packageName}")), c)
            }) { Text("Dar permiso", color = col.acento) }
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            // La escala es al cuadrado, como el deslizador del sistema: más control en lo oscuro.
            BarraDeValor(c.tema, c.tema.panel.estiloBrillo, Icons.Outlined.BrightnessMedium, valor) { v ->
                valor = v
                runCatching { Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, (v * v * 255).toInt().coerceIn(1, 255)) }
            }
        }
        IconButton(onClick = {
            automatico = !automatico
            runCatching {
                Settings.System.putInt(
                    resolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    if (automatico) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
            }
        }) {
            Icon(Icons.Outlined.BrightnessAuto, contentDescription = "Brillo automático", tint = if (automatico) col.acento else col.textoSuave)
        }
    }
}

// ---------- interruptores ----------

@Composable
private fun Cuadricula(c: ContextoPieza) {
    val contexto = LocalContext.current
    val panel = c.tema.panel
    val col = c.tema.colores
    val botones = remember(c.tema.id, c.version) { Interruptores.delPanel(contexto, panel.interruptores) }
    val porPagina = panel.columnas * panel.filas
    val paginas = botones.chunked(porPagina)
    val estado = rememberPagerState(pageCount = { paginas.size })
    EscucharLinterna(c)
    // Como en Android: páginas de columnas x filas; deslizar a los lados para ver las demás.
    HorizontalPager(estado, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, beyondViewportPageCount = 1) { n ->
        Column(Modifier.fillMaxWidth()) {
            paginas[n].chunked(panel.columnas).forEach { fila ->
                Row(Modifier.fillMaxWidth()) {
                    fila.forEach { i ->
                        BotonInterruptor(i, c, alto = 56, conNombre = panel.nombresInterruptores, modifier = Modifier.weight(1f).padding(4.dp))
                    }
                    repeat(panel.columnas - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        if (paginas.size > 1) {
            repeat(paginas.size) { n ->
                Box(
                    Modifier.padding(horizontal = 3.dp).size(if (n == estado.currentPage) 8.dp else 6.dp).clip(CircleShape)
                        .background(if (n == estado.currentPage) col.acento else col.textoSuave.copy(alpha = 0.5f)),
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            IconButton(onClick = {
                abrirDesdePanel(contexto, Intent(contexto, MainActivity::class.java).putExtra(MainActivity.EXTRA_MODULO, Modulo.TEMAS.name), c)
            }) { Icon(Icons.Outlined.Edit, contentDescription = "Ordenar botones", tint = col.textoSuave) }
        }
    }
}

/** La linterna solo se sabe escuchando: mientras el panel está abierto. */
@Composable
private fun EscucharLinterna(c: ContextoPieza) {
    val contexto = LocalContext.current
    DisposableEffect(Unit) {
        val camaras = contexto.getSystemService(CameraManager::class.java)
        val escucha = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(id: String, prendida: Boolean) {
                Interruptores.linternaPrendida = prendida
                c.refrescar()
            }
        }
        runCatching { camaras.registerTorchCallback(escucha, null) }
        onDispose { runCatching { camaras.unregisterTorchCallback(escucha) } }
    }
}

@Composable
private fun BotonInterruptor(i: Interruptor, c: ContextoPieza, alto: Int, conNombre: Boolean, modifier: Modifier) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val prendido = remember(c.version) { runCatching { i.estado(contexto) }.getOrNull() }
    val nombre = remember(c.version) { i.nombre(contexto) }
    val icono = remember(c.version) { i.icono(contexto) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(alto.dp)
                .clip(RoundedCornerShape(c.tema.formas.interruptor.dp))
                .background(if (prendido == true) col.encendido else col.apagado)
                .combinedClickable(
                    onClick = { if (runCatching { i.tocar(contexto) }.getOrDefault(false)) c.cerrar() else c.refrescar() },
                    onLongClick = { i.ajuste?.let { abrirDesdePanel(contexto, Intent(it), c) } },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val propia = rememberImagenDelTema(c.tema, c.tema.panel.iconosInterruptores[i.id], maximo = 256)
            if (propia != null) {
                // Las imágenes de los temas traen detalles (un lazo, una carita): más grandes que un ícono normal para que se vean.
                Image(propia, contentDescription = nombre, contentScale = ContentScale.Fit, modifier = Modifier.size((alto * 0.8f).dp))
            } else {
                Icon(icono, contentDescription = nombre, tint = if (prendido == true) col.sobreEncendido else col.sobreApagado)
            }
        }
        if (conNombre) {
            Text(nombre, color = col.texto, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ---------- panel mini ----------

/**
 * Lo que se ve con el panel a media pantalla: una fila con los botones más
 * usados, la barra de brillo y las últimas notificaciones, según el tema
 * (panel.mini) y lo que la persona eligió en Temas.
 */
@Composable
internal fun ContenidoMini(c: ContextoPieza, interruptores: List<String>) {
    val mini = c.tema.panel.mini
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val botones = interruptores.mapNotNull { Interruptores.todos[it] }.take(AjustesMini.MAXIMO)
        if (botones.isNotEmpty()) {
            EscucharLinterna(c)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                botones.forEach { i -> BotonInterruptor(i, c, alto = 48, conNombre = false, modifier = Modifier.weight(1f)) }
            }
        }
        if (mini.brillo) Brillo(c)
        if (mini.enCurso) {
            Multimedia(c)
            EnCurso(c)
        }
        if (mini.notificaciones > 0) AvisosMini(c, mini.notificaciones)
    }
}

@Composable
private fun AvisosMini(c: ContextoPieza, cuantas: Int) {
    val escucha = EscuchaNotificaciones.activa ?: return
    val avisos = remember(c.version, EscuchaNotificaciones.cambios) { escucha.enLaBarra().sortedByDescending { it.postTime } }
    if (avisos.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        avisos.take(cuantas).forEach { a ->
            key(a.key) { FilaDeAviso(a, c, enMini = true, alDescartar = { runCatching { escucha.cancelNotification(a.key) }; c.refrescar() }) }
        }
        if (avisos.size > cuantas) {
            Text("y ${avisos.size - cuantas} más: baja el panel para verlas", color = c.tema.colores.textoSuave, fontSize = 12.sp)
        }
    }
}

// ---------- multimedia ----------

/** La música o el video que está sonando (cualquier app), con sus botones. Necesita el acceso a notificaciones. */
@Composable
private fun Multimedia(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    var control by remember { mutableStateOf<MediaController?>(null) }
    var vuelta by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val sesiones = contexto.getSystemService(MediaSessionManager::class.java)
        val escucha = ComponentName(contexto, EscuchaNotificaciones::class.java)
        val alCambiar = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) { vuelta++ }
            override fun onMetadataChanged(metadata: MediaMetadata?) { vuelta++ }
        }
        val elegir = { lista: List<MediaController>? ->
            control?.unregisterCallback(alCambiar)
            control = lista.orEmpty().firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: lista.orEmpty().firstOrNull()
            control?.registerCallback(alCambiar)
            vuelta++
        }
        val alCambiarSesiones = MediaSessionManager.OnActiveSessionsChangedListener { elegir(it) }
        runCatching {
            elegir(sesiones.getActiveSessions(escucha))
            sesiones.addOnActiveSessionsChangedListener(alCambiarSesiones, escucha)
        }
        onDispose {
            runCatching { sesiones.removeOnActiveSessionsChangedListener(alCambiarSesiones) }
            control?.unregisterCallback(alCambiar)
        }
    }

    val ctrl = control ?: return
    // Leer "vuelta" hace que la tarjeta se redibuje con cada cambio de la canción.
    if (vuelta < 0) return
    val datos = ctrl.metadata
    val titulo = datos?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: nombreDeApp(contexto, ctrl.packageName)
    val artista = datos?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: datos?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
    val portada: Bitmap? = datos?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: datos?.getBitmap(MediaMetadata.METADATA_KEY_ART)
    val sonando = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING

    Tarjeta(c) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(col.apagado), contentAlignment = Alignment.Center) {
                if (portada != null) Image(portada.asImageBitmap(), contentDescription = null, modifier = Modifier.size(52.dp))
                else Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = col.sobreApagado)
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 12.dp).combinedClickable(onClick = {
                    ctrl.sessionActivity?.let { mandar(contexto, it); c.cerrar() }
                }),
            ) {
                Text(titulo, color = col.texto, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                if (artista != null) Text(artista, color = col.textoSuave, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { ctrl.transportControls.skipToPrevious() }) { Icon(Icons.Outlined.SkipPrevious, "Anterior", tint = col.texto) }
            IconButton(onClick = { if (sonando) ctrl.transportControls.pause() else ctrl.transportControls.play() }) {
                Icon(if (sonando) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (sonando) "Pausa" else "Seguir", tint = col.acento)
            }
            IconButton(onClick = { ctrl.transportControls.skipToNext() }) { Icon(Icons.Outlined.SkipNext, "Siguiente", tint = col.texto) }
        }
    }
}

/** Manda un PendingIntent de otra app (abrir una notificación o un reproductor) desde el panel. */
internal fun mandar(contexto: Context, intento: PendingIntent) {
    val opciones = if (Build.VERSION.SDK_INT >= 34) {
        @Suppress("DEPRECATION")
        ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle()
    } else {
        null
    }
    runCatching { intento.send(contexto, 0, null, null, null, null, opciones) }
}

// ---------- en curso ----------

/**
 * Lo que está pasando en otras apps (un viaje de Uber, la navegación, una
 * descarga...): una fila por cada una con su progreso si lo tiene. Se
 * actualiza sola; tocar una abre su app. Sin nada en curso no ocupa lugar.
 */
@Composable
private fun EnCurso(c: ContextoPieza) {
    val escucha = EscuchaNotificaciones.activa ?: return
    val actividades = remember(c.version, EscuchaNotificaciones.cambios) { escucha.enCurso() }
    if (actividades.isEmpty()) return
    Tarjeta(c) {
        actividades.take(4).forEach { a -> FilaEnCurso(a, c) }
    }
}

@Composable
private fun FilaEnCurso(a: StatusBarNotification, c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val extras = a.notification.extras
    val app = remember(a.packageName) { nombreDeApp(contexto, a.packageName) }
    val icono = remember(a.packageName) {
        runCatching { contexto.packageManager.getApplicationIcon(a.packageName).toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    val titulo = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
    val texto = (extras.getCharSequence(android.app.Notification.EXTRA_TEXT) ?: extras.getCharSequence(android.app.Notification.EXTRA_SUB_TEXT))
        ?.toString().orEmpty()
    val maximo = extras.getInt(android.app.Notification.EXTRA_PROGRESS_MAX, 0)
    val progreso = extras.getInt(android.app.Notification.EXTRA_PROGRESS, 0)
    val indeterminado = extras.getBoolean(android.app.Notification.EXTRA_PROGRESS_INDETERMINATE, false)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = { a.notification.contentIntent?.let { mandar(contexto, it) }; c.cerrar() })
            .padding(vertical = 4.dp),
    ) {
        if (icono != null) Image(icono, contentDescription = null, modifier = Modifier.size(36.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(app, color = col.acento, fontSize = 12.sp, maxLines = 1)
            Text(titulo.ifBlank { "En curso" }, color = col.texto, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            if (texto.isNotBlank()) Text(texto, color = col.textoSuave, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
            val barra = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(RoundedCornerShape(c.tema.formas.barra.dp))
            when {
                indeterminado -> LinearProgressIndicator(color = col.encendido, trackColor = col.apagado, modifier = barra)
                maximo > 0 -> LinearProgressIndicator(
                    progress = { (progreso.toFloat() / maximo).coerceIn(0f, 1f) },
                    color = col.encendido, trackColor = col.apagado, strokeCap = StrokeCap.Round, modifier = barra,
                )
            }
        }
    }
}

// ---------- batería ----------

private class EstadoBateria(val nivel: Int, val cargando: Boolean, val enchufe: Int, val temperatura: Float)

@Composable
private fun Bateria(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    var estado by remember { mutableStateOf<EstadoBateria?>(null) }

    // Solo mientras el panel está abierto: Android avisa cada cambio de la batería.
    DisposableEffect(Unit) {
        val receptor = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, i: Intent) {
                val nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val s = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
                estado = EstadoBateria(
                    nivel,
                    s == BatteryManager.BATTERY_STATUS_CHARGING || s == BatteryManager.BATTERY_STATUS_FULL,
                    i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0),
                    i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                )
            }
        }
        runCatching { ContextCompat.registerReceiver(contexto, receptor, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED) }
        onDispose { runCatching { contexto.unregisterReceiver(receptor) } }
    }
    val e = estado ?: return
    val gestor = contexto.getSystemService(BatteryManager::class.java)
    val faltan = remember(e.nivel, e.cargando) { if (e.cargando) gestor.computeChargeTimeRemaining() else -1L }
    val adicionales = remember { AjustesAdicionales(contexto) }
    val detalle = buildList {
        if (e.cargando) {
            add(
                when (e.enchufe) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "Cargando con cargador"
                    BatteryManager.BATTERY_PLUGGED_USB -> "Cargando por USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Cargando sin cable"
                    else -> "Cargando"
                },
            )
            if (faltan > 0) add("lleno en ${textoDuracion(faltan)}")
            if (adicionales.limite) add("aviso al ${adicionales.porcentajeLimite} %")
        } else {
            add("Sin cargar")
        }
        add("${"%.1f".format(e.temperatura)} °C")
    }.joinToString(" · ")

    Tarjeta(c) {
        when (c.tema.panel.estiloBateria) {
            EstiloBateria.ANILLO -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { e.nivel / 100f }, color = col.encendido, trackColor = col.apagado,
                        strokeWidth = 6.dp, strokeCap = StrokeCap.Round, modifier = Modifier.size(64.dp),
                    )
                    Text("${e.nivel}", color = col.texto, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Text(detalle, color = col.textoSuave)
            }
            EstiloBateria.BARRA -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (e.cargando) Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = col.acento)
                    Text(" ${e.nivel} %", color = col.texto, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }
                LinearProgressIndicator(
                    progress = { e.nivel / 100f }, color = col.encendido, trackColor = col.apagado, strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(c.tema.formas.barra.dp)),
                )
                Text(detalle, color = col.textoSuave, fontSize = 13.sp)
            }
            EstiloBateria.TEXTO -> Text("Batería ${e.nivel} % · $detalle", color = col.texto)
        }
    }
}

private fun textoDuracion(ms: Long): String {
    val minutos = (ms / 60_000).toInt()
    return if (minutos < 60) "$minutos min" else "${minutos / 60} h ${minutos % 60} min"
}

// ---------- perfiles ----------

@Composable
private fun PerfilesRapidos(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val perfiles = remember { Perfiles(contexto) }
    val lista = remember(c.version) { perfiles.todos() }
    if (lista.isEmpty()) return
    val forzado = remember(c.version) { perfiles.forzado }
    val colores = FilterChipDefaults.filterChipColors(
        containerColor = col.apagado, labelColor = col.sobreApagado,
        selectedContainerColor = col.encendido, selectedLabelColor = col.sobreEncendido,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = forzado == null, colors = colores, border = null,
            onClick = { perfiles.forzar(null); c.refrescar() }, label = { Text("Según horario") },
        )
        lista.forEach { p ->
            FilterChip(
                selected = forzado == p.id, colors = colores, border = null,
                onClick = { perfiles.forzar(if (forzado == p.id) null else p.id); c.refrescar() }, label = { Text(p.nombre) },
            )
        }
    }
}

// ---------- volumen ----------

@Composable
private fun Volumen(c: ContextoPieza) {
    val contexto = LocalContext.current
    val audio = remember { contexto.getSystemService(AudioManager::class.java) }
    @Composable
    fun Canal(canal: Int, icono: androidx.compose.ui.graphics.vector.ImageVector, minimo: Int) {
        val maximo = audio.getStreamMaxVolume(canal).coerceAtLeast(1)
        var valor by remember(c.version) { mutableStateOf(audio.getStreamVolume(canal) / maximo.toFloat()) }
        BarraDeValor(c.tema, c.tema.panel.estiloBrillo, icono, valor) { v ->
            valor = v
            runCatching { audio.setStreamVolume(canal, (v * maximo).toInt().coerceIn(minimo, maximo), 0) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canal(AudioManager.STREAM_MUSIC, Icons.Outlined.MusicNote, 0)
        // El timbre nunca llega a 0: eso pasaría el teléfono a vibrar.
        Canal(AudioManager.STREAM_RING, Icons.Outlined.PhoneInTalk, 1)
    }
}

// ---------- notificaciones ----------

/** Lo que hay en la barra, agrupado por app. Tocar abre; deslizar a un lado o la X la descarta. */
@Composable
private fun Notificaciones(c: ContextoPieza) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val escucha = EscuchaNotificaciones.activa
    val avisos = remember(c.version, EscuchaNotificaciones.cambios) { escucha?.enLaBarra().orEmpty().sortedByDescending { it.postTime } }
    var abiertas by remember { mutableStateOf(emptySet<String>()) }

    Tarjeta(c) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = col.acento)
            Text("  Notificaciones", color = col.texto, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                abrirDesdePanel(contexto, Intent(contexto, MainActivity::class.java).putExtra(MainActivity.EXTRA_MODULO, Modulo.AVISOS.name), c)
            }) { Icon(Icons.Outlined.History, contentDescription = "Historial", tint = col.textoSuave) }
            if (avisos.isNotEmpty()) {
                TextButton(onClick = { runCatching { escucha?.cancelAllNotifications() }; c.refrescar() }) { Text("Borrar", color = col.acento) }
            }
        }
        when {
            escucha == null -> Text("Hace falta el acceso a notificaciones (módulo Tonos).", color = col.textoSuave)
            avisos.isEmpty() -> Text("Nada nuevo.", color = col.textoSuave)
            else -> avisos.groupBy { it.packageName }.forEach { (paquete, deApp) ->
                Text(nombreDeApp(contexto, paquete), color = col.acento, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                val todas = paquete in abiertas
                (if (todas) deApp else deApp.take(3)).forEach { a ->
                    key(a.key) { FilaDeAviso(a, c, alDescartar = { runCatching { escucha.cancelNotification(a.key) }; c.refrescar() }) }
                }
                // Tocar "y N más" muestra todas las de esa app; "Ver menos" las vuelve a juntar.
                if (deApp.size > 3) {
                    TextButton(onClick = { abiertas = if (todas) abiertas - paquete else abiertas + paquete }) {
                        Text(if (todas) "Ver menos" else "y ${deApp.size - 3} más: ver todas", color = col.acento, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaDeAviso(a: StatusBarNotification, c: ContextoPieza, alDescartar: () -> Unit, enMini: Boolean = false) {
    val contexto = LocalContext.current
    val col = c.tema.colores
    val notificacion = a.notification
    val textoPropio = EscuchaNotificaciones.textoDe(a)
    // Sin título ni texto (una notificación con diseño propio), al menos se ve de qué app es.
    val titulo = notificacion.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        .ifBlank { if (textoPropio.isBlank()) nombreDeApp(contexto, a.packageName) else "" }
    val texto = textoPropio.ifBlank { if (notificacion.extras.getCharSequence(Notification.EXTRA_TITLE).isNullOrBlank()) "Toca para abrir" else "" }
    // Los botones de la app (Responder, Marcar como leído...), sin las respuestas que inventa el sistema.
    val acciones = notificacion.actions.orEmpty().filter { accion ->
        accion.actionIntent != null && !accion.title.isNullOrBlank() && !accion.isContextual
    }
    // La respuesta abierta se guarda fuera de la fila: si se empieza desde el mini, sigue en el completo.
    val respondiendo = respuestaAbierta?.takeIf { it.clave == a.key && !enMini }?.let { acciones.getOrNull(it.indice) }
    var enviado by remember(a.key) { mutableStateOf(false) }
    // Deslizar a un lado la descarta, como en Android; la X queda para quien prefiera el botón.
    DeslizarParaDescartar(habilitado = a.isClearable, alDescartar = alDescartar) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(col.tarjetaAlta)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .combinedClickable(onClick = {
                    notificacion.contentIntent?.let { mandar(contexto, it) }
                    // Como hace Android al tocarla: si la app lo pide, se quita de la barra.
                    if (notificacion.flags and Notification.FLAG_AUTO_CANCEL != 0) {
                        runCatching { EscuchaNotificaciones.activa?.cancelNotification(a.key) }
                    }
                    c.cerrar()
                })
                .padding(start = 12.dp),
        ) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                if (titulo.isNotBlank()) Text(titulo, color = col.texto, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                if (texto.isNotBlank()) Text(texto, color = col.textoSuave, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                if (enviado) Text("Respuesta enviada", color = col.acento, fontSize = 12.sp)
            }
            if (a.isClearable) {
                IconButton(onClick = alDescartar) { Icon(Icons.Outlined.Close, contentDescription = "Descartar", tint = col.textoSuave) }
            }
        }
        if (acciones.isNotEmpty() && respondiendo == null) {
            FlowRow(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 2.dp)) {
                acciones.forEachIndexed { indice, accion ->
                    TextButton(onClick = {
                        when {
                            aceptaTexto(accion) -> {
                                respuestaAbierta = Respuesta(a.key, indice)
                                enviado = false
                                // En el mini no hay lugar para el teclado: se escribe en el panel completo.
                                if (enMini) c.abrirCompleto()
                            }
                            else -> {
                                mandar(contexto, accion.actionIntent)
                                // Si abre una pantalla de la app, el panel se quita para dejarla ver.
                                if (Build.VERSION.SDK_INT >= 31 && accion.actionIntent.isActivity) c.cerrar() else c.refrescar()
                            }
                        }
                    }) { Text(accion.title.toString(), color = col.acento, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        respondiendo?.let { accion ->
            CampoDeRespuesta(
                c = c,
                pista = accion.remoteInputs.orEmpty().firstOrNull { it.allowFreeFormInput }?.label?.toString() ?: accion.title.toString(),
                alCancelar = { olvidarRespuesta() },
                alEnviar = { escrito ->
                    if (responder(contexto, accion, escrito)) {
                        olvidarRespuesta()
                        enviado = true
                        c.refrescar()
                    }
                },
            )
        }
    }
    }
}

/** A qué notificación (y a cuál de sus botones) se está respondiendo ahora en el panel. */
private class Respuesta(val clave: String, val indice: Int)

private var respuestaAbierta by mutableStateOf<Respuesta?>(null)

/** Cierra el campo de respuesta (al enviar, al cancelar o al cerrarse el panel). */
internal fun olvidarRespuesta() {
    respuestaAbierta = null
}

internal fun hayRespuestaAbierta(): Boolean = respuestaAbierta != null

/** La acción pide que se le escriba algo (Responder de WhatsApp, Telegram, Gmail...). */
private fun aceptaTexto(accion: Notification.Action): Boolean =
    accion.remoteInputs.orEmpty().any { it.allowFreeFormInput }

/**
 * Manda [texto] a la app como si se hubiera escrito en la notificación de
 * Android: el texto va en los RemoteInput de la acción y la app lo recibe
 * igual que desde la barra del sistema.
 */
private fun responder(contexto: Context, accion: Notification.Action, texto: String): Boolean {
    val entradas = accion.remoteInputs.orEmpty().filter { it.allowFreeFormInput }.toTypedArray()
    if (entradas.isEmpty() || texto.isBlank()) return false
    val intento = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
    val resultados = Bundle().apply { entradas.forEach { putCharSequence(it.resultKey, texto) } }
    RemoteInput.addResultsToIntent(entradas, intento, resultados)
    RemoteInput.setResultsSource(intento, RemoteInput.SOURCE_FREE_FORM_INPUT)
    val opciones = if (Build.VERSION.SDK_INT >= 34) {
        @Suppress("DEPRECATION")
        ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle()
    } else {
        null
    }
    return runCatching { accion.actionIntent.send(contexto, 0, intento, null, null, null, opciones) }.isSuccess
}

@Composable
private fun CampoDeRespuesta(c: ContextoPieza, pista: String, alCancelar: () -> Unit, alEnviar: (String) -> Unit) {
    val col = c.tema.colores
    var escrito by remember { mutableStateOf("") }
    val foco = remember { FocusRequester() }
    val aLaVista = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        runCatching { foco.requestFocus() }
        // Cuando el teclado termina de subir, el panel se achica: se desplaza para que el campo siga a la vista.
        delay(350)
        runCatching { aLaVista.bringIntoView() }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(aLaVista).padding(start = 8.dp, bottom = 6.dp),
    ) {
        OutlinedTextField(
            value = escrito,
            onValueChange = { escrito = it },
            placeholder = { Text(pista, color = col.textoSuave) },
            maxLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { alEnviar(escrito) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = col.texto,
                unfocusedTextColor = col.texto,
                focusedBorderColor = col.acento,
                unfocusedBorderColor = col.textoSuave,
                cursorColor = col.acento,
            ),
            modifier = Modifier.weight(1f).focusRequester(foco),
        )
        IconButton(onClick = alCancelar) { Icon(Icons.Outlined.Close, contentDescription = "Cancelar", tint = col.textoSuave) }
        IconButton(onClick = { alEnviar(escrito) }, enabled = escrito.isNotBlank()) {
            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Enviar", tint = if (escrito.isNotBlank()) col.acento else col.textoSuave)
        }
    }
}

