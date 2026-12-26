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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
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
import com.camstagdev.camstyling.temas.AnimacionBotones
import com.camstagdev.camstyling.temas.EstiloBateria
import com.camstagdev.camstyling.temas.ParteVidrio
import com.camstagdev.camstyling.temas.Tema
import com.camstagdev.camstyling.temas.bordeDeVidrio
import com.camstagdev.camstyling.temas.familiaReloj
import com.camstagdev.camstyling.temas.rememberImagenDelTema
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.nombreDeApp
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(c.tema.formas.tarjeta.dp)).background(c.tema.colores.tarjeta)
            .bordeDeVidrio(RoundedCornerShape(c.tema.formas.tarjeta.dp), ParteVidrio.TARJETAS).padding(14.dp),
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
    val reloj = c.tema.reloj
    val letraHora = remember(c.tema) { familiaReloj(c.tema) }
    val peso = c.tema.letra.pesoReloj?.let { FontWeight(it) } ?: FontWeight.Light
    fun formato(patron: String): String = runCatching { DateFormat.format(patron, ahora).toString() }.getOrDefault("")
        .let { if (reloj.mayusculas) it.uppercase() else it }
    val hora = formato(if (DateFormat.is24HourFormat(contexto)) reloj.formatoHora24 else reloj.formatoHora)
    val colorHora = (if (reloj.coloresEnPanel) reloj.color else null) ?: col.texto
    val colorFecha = (if (reloj.coloresEnPanel) reloj.colorFecha ?: reloj.color else null) ?: col.textoSuave
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(hora, color = colorHora, fontSize = reloj.tamanoPanel.sp, fontWeight = peso, fontFamily = letraHora)
            if (reloj.mostrarFecha) Text(formato(reloj.formatoFecha), color = colorFecha)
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
                        BotonInterruptor(i, c, alto = panel.altoBotones, conNombre = panel.nombresInterruptores, modifier = Modifier.weight(1f).padding(4.dp))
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
    // Wi-Fi y datos: si el tema trae íconos por nivel de señal, se usa el del nivel de ahora.
    val niveles = when (i.id) {
        "wifi" -> c.tema.panel.iconosEstado.wifi
        "datos" -> c.tema.panel.iconosEstado.datos
        else -> emptyList()
    }
    var senal by remember { mutableStateOf<Int?>(null) }
    if (niveles.any { it != null } && prendido == true) {
        // Solo mientras se ve el panel, y cada 10 s: la señal no cambia tanto.
        LaunchedEffect(i.id, c.version) {
            while (true) {
                senal = nivelDeSenal(contexto, i.id)
                delay(10_000)
            }
        }
    }
    val efecto = c.tema.panel.animacionBotones
    val escala = remember { Animatable(1f) }
    val destello = remember { Animatable(0f) }
    val alcance = rememberCoroutineScope()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(alto.dp)
                .graphicsLayer { scaleX = escala.value; scaleY = escala.value }
                .clip(RoundedCornerShape(c.tema.formas.interruptor.dp))
                .background(if (prendido == true) col.encendido else col.apagado)
                .drawWithContent {
                    drawContent()
                    if (destello.value > 0f) drawRect(Color.White.copy(alpha = destello.value))
                }
                .combinedClickable(
                    onClick = {
                        animarToque(efecto, escala, destello, alcance)
                        if (runCatching { i.tocar(contexto) }.getOrDefault(false)) c.cerrar() else c.refrescar()
                    },
                    onLongClick = { i.ajuste?.let { abrirDesdePanel(contexto, Intent(it), c) } },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val rutaPropia = (if (prendido == true) senal?.let { c.tema.panel.iconosEstado.deSenal(niveles, it) } else null)
                ?: c.tema.panel.iconosInterruptores[i.id]?.para(prendido)
            val propia = rememberImagenDelTema(c.tema, rutaPropia, maximo = 256)
            if (propia != null) {
                // Las imágenes de los temas traen detalles (un lazo, una carita): más grandes que un ícono normal para que se vean.
                Image(propia, contentDescription = nombre, contentScale = ContentScale.Fit, modifier = Modifier.size((alto * 0.65f).dp))
            } else {
                Icon(icono, contentDescription = nombre, tint = if (prendido == true) col.sobreEncendido else col.sobreApagado)
            }
        }
        if (conNombre) {
            Text(nombre, color = col.texto, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** El efecto del tema al tocar un botón: se encoge, rebota o destella, y vuelve. */
private fun animarToque(efecto: AnimacionBotones, escala: Animatable<Float, AnimationVector1D>, destello: Animatable<Float, AnimationVector1D>, alcance: CoroutineScope) {
    when (efecto) {
        AnimacionBotones.NINGUNA -> Unit
        AnimacionBotones.ENCOGER -> alcance.launch {
            escala.animateTo(0.9f, tween(80))
            escala.animateTo(1f, tween(140))
        }
        AnimacionBotones.REBOTE -> alcance.launch {
            escala.animateTo(0.82f, tween(70))
            escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
        }
        AnimacionBotones.BRILLO -> alcance.launch {
            destello.snapTo(0.45f)
            destello.animateTo(0f, tween(420))
        }
    }
}

/**
 * El nivel de señal de 0 a 4 del Wi-Fi o de los datos móviles, o null si
 * no se sabe. Ninguno de los dos pide permisos.
 */
private fun nivelDeSenal(contexto: Context, id: String): Int? = runCatching {
    when (id) {
        "wifi" -> {
            val conexiones = contexto.getSystemService(ConnectivityManager::class.java)
            val redes = conexiones.allNetworks.mapNotNull { conexiones.getNetworkCapabilities(it) }
            val fuerza = redes.firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }?.signalStrength
                ?.takeIf { it != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED } ?: return@runCatching 0
            // dBm de -100 (nada) a -55 (llena), en 5 niveles, como el sistema.
            ((fuerza + 100) * 4 / 45).coerceIn(0, 4)
        }
        "datos" -> contexto.getSystemService(TelephonyManager::class.java).signalStrength?.level?.coerceIn(0, 4)
        else -> null
    }
}.getOrNull()

// ---------- panel mini ----------

/**
 * Lo que se ve con el panel a media pantalla: una fila con los botones más
 * usados, la barra de brillo y las últimas notificaciones, según el tema
 * (panel.mini) y lo que la persona eligió en Temas.
 */
@Composable
internal fun ContenidoMini(c: ContextoPieza, interruptores: List<String>) {
    val mini = c.tema.panel.mini
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val botones = interruptores.mapNotNull { Interruptores.todos[it] }.take(AjustesMini.MAXIMO)
        if (botones.isNotEmpty()) {
            EscucharLinterna(c)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                botones.forEach { i -> BotonInterruptor(i, c, alto = (c.tema.panel.altoBotones * 6 / 7).coerceAtLeast(30), conNombre = false, modifier = Modifier.weight(1f)) }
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
            key(a.key) { FilaDeAviso(a, c, enMini = true, alDescartar = { escucha.descartar(a); c.refrescar() }) }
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
        actividades.take(4).forEach { a -> key(a.key) { FilaEnCurso(a, c) } }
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
        // Quitar lo que ya no interesa (un pedido entregado que espera calificación). La música no pasa por aquí.
        IconButton(onClick = { EscuchaNotificaciones.activa?.descartar(a); c.refrescar() }) {
            Icon(Icons.Outlined.Close, contentDescription = "Quitar", tint = col.textoSuave)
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

    val rutaImagen = c.tema.panel.iconosEstado.deBateria(e.nivel, e.cargando)
    val imagen = rememberImagenDelTema(c.tema, rutaImagen, maximo = 256)
    // Compacta: una sola franja baja, para que el panel deje ver las notificaciones.
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(c.tema.formas.tarjeta.dp)).background(col.tarjeta)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (imagen != null) {
            Image(imagen, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(8.dp))
        }
        when (c.tema.panel.estiloBateria) {
            EstiloBateria.ANILLO -> {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { e.nivel / 100f }, color = col.encendido, trackColor = col.apagado,
                        strokeWidth = 3.dp, strokeCap = StrokeCap.Round, modifier = Modifier.size(34.dp),
                    )
                    Text("${e.nivel}", color = col.texto, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(detalle, color = col.textoSuave, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            EstiloBateria.BARRA -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (e.cargando && imagen == null) {
                        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = col.acento, modifier = Modifier.size(16.dp))
                    }
                    Text("${e.nivel} %", color = col.texto, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("  $detalle", color = col.textoSuave, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = { e.nivel / 100f }, color = col.encendido, trackColor = col.apagado, strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(c.tema.formas.barra.dp)),
                )
            }
            EstiloBateria.TEXTO -> Text("Batería ${e.nivel} % · $detalle", color = col.texto, fontSize = 13.sp)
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
        BarraDeValor(c.tema, c.tema.panel.estiloBrillo, icono, valor, alto = 32) { v ->
            valor = v
            runCatching { audio.setStreamVolume(canal, (v * maximo).toInt().coerceIn(minimo, maximo), 0) }
        }
    }
    // Las dos barras en una fila, mitad y mitad, y más delgadas que la del brillo.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { Canal(AudioManager.STREAM_MUSIC, Icons.Outlined.MusicNote, 0) }
        // El timbre nunca llega a 0: eso pasaría el teléfono a vibrar.
        Box(Modifier.weight(1f)) { Canal(AudioManager.STREAM_RING, Icons.Outlined.PhoneInTalk, 1) }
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
                // El nombre de la app y, si tiene varias que se pueden borrar, un botón para borrar solo las de ella.
                val borrables = deApp.filter { it.isClearable }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(nombreDeApp(contexto, paquete), color = col.acento, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (borrables.size > 1) {
                        TextButton(
                            onClick = {
                                borrables.forEach { a -> runCatching { escucha.cancelNotification(a.key) } }
                                abiertas = abiertas - paquete
                                c.refrescar()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp),
                        ) { Text("Borrar las ${borrables.size}", color = col.acento, fontSize = 12.sp) }
                    }
                }
                val todas = paquete in abiertas
                (if (todas) deApp else deApp.take(3)).forEach { a ->
                    key(a.key) { FilaDeAviso(a, c, alDescartar = { escucha.descartar(a); c.refrescar() }) }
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
    // Las fijas también se quitan (se apartan); las de música no, para no cortarla.
    val sePuedeQuitar = a.isClearable || !EscuchaNotificaciones.esMultimedia(notificacion)
    DeslizarParaDescartar(habilitado = sePuedeQuitar, alDescartar = alDescartar) {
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
            // También en las que la app dejó fijas: esas se apartan en vez de borrarse.
            if (sePuedeQuitar) {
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

