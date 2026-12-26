package com.camstagdev.camstyling.panel

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NetworkCell
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.camstagdev.camstyling.temas.FondosDelTema
import com.camstagdev.camstyling.perfiles.AtajosDePerfil
import com.camstagdev.camstyling.perfiles.Perfiles

/**
 * Un botón del panel. [estado] dice si está prendido (null = no se sabe o
 * no aplica); [tocar] lo cambia o abre el ajuste del sistema cuando Android
 * no deja cambiarlo desde una app; [ajuste] se abre al mantenerlo presionado.
 * Devuelve true en [tocar] si el panel debe cerrarse.
 */
class Interruptor(
    val id: String,
    val nombre: (Context) -> String,
    val icono: (Context) -> ImageVector,
    val estado: (Context) -> Boolean?,
    val tocar: (Context) -> Boolean,
    val ajuste: Intent?,
)

/**
 * Todos los interruptores que un tema puede poner en el panel, por id.
 * Para agregar uno nuevo: sumarlo aquí y en docs/temas.md.
 */
object Interruptores {

    private fun abrir(contexto: Context, intento: Intent): Boolean {
        runCatching { contexto.startActivity(intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return true
    }

    private fun texto(t: String): (Context) -> String = { t }
    private fun icono(i: ImageVector): (Context) -> ImageVector = { i }

    /** La linterna: Android no dice si está prendida sin escuchar, así que lo anota el panel. */
    @Volatile
    var linternaPrendida = false

    val todos: Map<String, Interruptor> = listOf(
        Interruptor(
            "wifi", texto("Wi-Fi"), icono(Icons.Outlined.Wifi),
            estado = { c -> runCatching { c.getSystemService(WifiManager::class.java).isWifiEnabled }.getOrNull() },
            // Desde Android 10 una app no puede prender el Wi-Fi: se abre el panel del sistema.
            tocar = { c -> abrir(c, Intent(Settings.Panel.ACTION_WIFI)) },
            ajuste = Intent(Settings.ACTION_WIFI_SETTINGS),
        ),
        Interruptor(
            "bluetooth", texto("Bluetooth"), icono(Icons.Outlined.Bluetooth),
            estado = { c -> runCatching { c.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled }.getOrNull() },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
        ),
        Interruptor(
            "datos", texto("Internet"), icono(Icons.Outlined.NetworkCell),
            estado = { null },
            tocar = { c -> abrir(c, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)) },
            ajuste = Intent(Settings.ACTION_DATA_ROAMING_SETTINGS),
        ),
        Interruptor(
            "linterna", texto("Linterna"), icono(Icons.Outlined.FlashlightOn),
            estado = { linternaPrendida },
            tocar = { c ->
                runCatching {
                    val camaras = c.getSystemService(CameraManager::class.java)
                    val id = camaras.cameraIdList.first { camaras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                    camaras.setTorchMode(id, !linternaPrendida)
                    linternaPrendida = !linternaPrendida
                }
                false
            },
            ajuste = null,
        ),
        Interruptor(
            "nomolestar", texto("No molestar"), icono(Icons.Outlined.DoNotDisturbOn),
            estado = { c -> c.getSystemService(NotificationManager::class.java).currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL },
            tocar = { c ->
                val n = c.getSystemService(NotificationManager::class.java)
                if (!n.isNotificationPolicyAccessGranted) {
                    abrir(c, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                } else {
                    val prendido = n.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
                    n.setInterruptionFilter(if (prendido) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    false
                }
            },
            ajuste = Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS),
        ),
        Interruptor(
            "sonido",
            nombre = { c ->
                when (c.getSystemService(AudioManager::class.java).ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> "Sonido"
                    AudioManager.RINGER_MODE_VIBRATE -> "Vibrar"
                    else -> "Silencio"
                }
            },
            icono = { c ->
                when (c.getSystemService(AudioManager::class.java).ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> Icons.AutoMirrored.Outlined.VolumeUp
                    AudioManager.RINGER_MODE_VIBRATE -> Icons.Outlined.Vibration
                    else -> Icons.AutoMirrored.Outlined.VolumeOff
                }
            },
            estado = { c -> c.getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_NORMAL },
            // Sonido -> vibrar -> silencio (silencio solo con acceso a "No molestar").
            tocar = { c ->
                val audio = c.getSystemService(AudioManager::class.java)
                val puedeSilencio = c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
                audio.ringerMode = when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE -> if (puedeSilencio) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                false
            },
            ajuste = Intent(Settings.ACTION_SOUND_SETTINGS),
        ),
        Interruptor(
            "rotacion", texto("Girar"), icono(Icons.Outlined.ScreenRotation),
            estado = { c -> Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1 },
            tocar = { c ->
                if (!Settings.System.canWrite(c)) {
                    abrir(c, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:${c.packageName}")))
                } else {
                    val ahora = Settings.System.getInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
                    Settings.System.putInt(c.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1 - ahora)
                    false
                }
            },
            ajuste = Intent(Settings.ACTION_DISPLAY_SETTINGS),
        ),
        Interruptor(
            "ubicacion", texto("Ubicación"), icono(Icons.Outlined.LocationOn),
            estado = { c -> c.getSystemService(LocationManager::class.java).isLocationEnabled },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        ),
        Interruptor(
            "modoavion", texto("Modo avión"), icono(Icons.Outlined.AirplanemodeActive),
            estado = { c -> Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1 },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
        ),
        Interruptor(
            "nfc", texto("NFC"), icono(Icons.Outlined.Nfc),
            estado = { c -> runCatching { NfcAdapter.getDefaultAdapter(c)?.isEnabled }.getOrNull() },
            // Una app no puede prender el NFC: se abre su ajuste.
            tocar = { c -> abrir(c, Intent(Settings.ACTION_NFC_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_NFC_SETTINGS),
        ),
        Interruptor(
            "ahorro", texto("Ahorro de batería"), icono(Icons.Outlined.BatterySaver),
            estado = { c -> c.getSystemService(PowerManager::class.java).isPowerSaveMode },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
        ),
        Interruptor(
            "compartir", texto("Compartir internet"), icono(Icons.Outlined.WifiTethering),
            estado = { null },
            // El ajuste de zona Wi-Fi no tiene acción pública: se intenta el de Android y, si no, el de redes.
            tocar = { c ->
                val zona = Intent("android.settings.TETHER_SETTINGS")
                if (zona.resolveActivity(c.packageManager) != null) abrir(c, zona) else abrir(c, Intent(Settings.ACTION_WIRELESS_SETTINGS))
            },
            ajuste = Intent(Settings.ACTION_WIRELESS_SETTINGS),
        ),
        Interruptor(
            "transmitir", texto("Transmitir"), icono(Icons.Outlined.Cast),
            estado = { null },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_CAST_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_CAST_SETTINGS),
        ),
        Interruptor(
            "oscuro", texto("Tema oscuro"), icono(Icons.Outlined.DarkMode),
            estado = { c -> c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES },
            tocar = { c -> abrir(c, Intent(Settings.ACTION_DISPLAY_SETTINGS)) },
            ajuste = Intent(Settings.ACTION_DISPLAY_SETTINGS),
        ),
        // Lo nuevo de Camstyling:
        Interruptor(
            "atenuar", texto("Atenuar más"), icono(Icons.Outlined.BrightnessLow),
            estado = { Atenuador.prendido },
            tocar = { c -> if (!Atenuador.alternar(c)) abrir(c, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) else false },
            ajuste = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        ),
        Interruptor(
            "perfil",
            nombre = { c -> AtajosDePerfil.texto(c) },
            icono = icono(Icons.Outlined.Schedule),
            estado = { c -> Perfiles(c).forzado != null },
            tocar = { c -> AtajosDePerfil.cambiar(c); false },
            ajuste = null,
        ),
        Interruptor(
            "captura", texto("Captura"), icono(Icons.Outlined.Screenshot),
            estado = { null },
            tocar = { c -> if (!ServicioPanel.capturar()) abrir(c, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) else true },
            ajuste = null,
        ),
        Interruptor(
            "bloquear", texto("Bloquear"), icono(Icons.Outlined.Lock),
            estado = { null },
            tocar = { c -> if (!ServicioPanel.bloquear()) abrir(c, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) else true },
            ajuste = null,
        ),
        Interruptor(
            "fondo", texto("Otro fondo"), icono(Icons.Outlined.Wallpaper),
            estado = { null },
            tocar = { c -> Thread { runCatching { FondosDelTema.aplicar(c.applicationContext, forzar = true) } }.start(); false },
            ajuste = null,
        ),
        Interruptor(
            "notificaciones", texto("Barra del sistema"), icono(Icons.Outlined.NotificationsActive),
            estado = { null },
            tocar = { c -> com.camstagdev.camstyling.lanzador.SistemaDeInicio.bajarNotificaciones(c); true },
            ajuste = null,
        ),
    ).associateBy { it.id }

    /**
     * Los botones del panel completo, en orden: primero los que ordenó la
     * persona en Temas (o, si no tocó nada, los del tema), después todos los
     * demás, para que ninguno quede fuera. Sin los que escondió.
     */
    fun delPanel(contexto: Context, delTema: List<String>): List<Interruptor> {
        val ajustes = AjustesDelPanel(contexto)
        val orden = (ajustes.ordenInterruptores ?: delTema) + todos.keys
        val ocultos = ajustes.interruptoresOcultos
        return orden.distinct().filter { it !in ocultos }.mapNotNull { todos[it] }
    }
}
