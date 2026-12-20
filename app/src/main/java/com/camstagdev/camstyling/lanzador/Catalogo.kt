package com.camstagdev.camstyling.lanzador

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import com.camstagdev.camstyling.temas.PaqueteDeIconos
import com.camstagdev.camstyling.temas.Tema
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Una app que se puede abrir desde el inicio. [clave] la identifica aunque
 * haya perfiles de trabajo: "componente#número de usuario".
 */
class AppDeInicio(
    val clave: String,
    val etiqueta: String,
    val componente: ComponentName,
    val usuario: UserHandle,
    val icono: ImageBitmap,
    /** Si el ícono es uno del tema (iconos.apps): sobre él va el fondo de íconos del tema o el vidrio. */
    val delTema: Boolean = false,
) {
    val paquete: String get() = componente.packageName
}

/**
 * Las apps con ícono de todos los perfiles del teléfono (personal y de
 * trabajo), leídas con LauncherApps. Android avisa cuando se instala, se
 * actualiza o se borra una; no se revisa nada en segundo plano.
 */
class Catalogo(contexto: Context, private val alcance: CoroutineScope) {

    private val app = contexto.applicationContext
    private val lanzador = app.getSystemService(LauncherApps::class.java)
    private val usuarios = app.getSystemService(UserManager::class.java)
    private val tamanoIcono = (56 * app.resources.displayMetrics.density).toInt().coerceIn(96, 168)
    private val propios = Personalizados(app)

    /** Todas, por nombre. */
    var apps by mutableStateOf<List<AppDeInicio>>(emptyList())
        private set

    var cargado by mutableStateOf(false)
        private set

    // Es estado de Compose: las páginas y el dock buscan aquí y se redibujan cuando termina la carga.
    private var porClave by mutableStateOf<Map<String, AppDeInicio>>(emptyMap())

    /** El paquete de íconos en uso (del tema o elegido aparte), o null para los de cada app. */
    private var iconos: PaqueteDeIconos? = null

    /** Cambia el paquete de íconos y vuelve a dibujar todos. */
    fun usarPaquete(paquete: String?) {
        if (paquete == iconos?.paquete) return
        alcance.launch {
            iconos = paquete?.let { withContext(Dispatchers.IO) { PaqueteDeIconos.cargar(app, it) } }
            porClave = emptyMap()
            recargar()
        }
    }
    private var carga: Job? = null

    /** Los íconos propios del tema en uso, por paquete o por "paquete/clase" (iconos.apps). */
    // Se cambia en el hilo principal y se lee al dibujar los íconos en segundo plano.
    @Volatile
    private var iconosDelTema: Map<String, File> = emptyMap()
    private var huellaDelTema: Map<String, Long> = emptyMap()

    /** Cambia los íconos por app del tema; si son los mismos archivos, no hace nada. */
    fun usarIconosDelTema(tema: Tema?) {
        val nuevos = tema?.iconos?.apps.orEmpty().mapNotNull { (clave, ruta) -> tema?.archivo(ruta)?.let { clave to it } }.toMap()
        val huella = nuevos.mapValues { it.value.lastModified() }
        if (huella == huellaDelTema) return
        huellaDelTema = huella
        iconosDelTema = nuevos
        alcance.launch {
            porClave = emptyMap()
            recargar()
        }
    }

    fun buscar(clave: String): AppDeInicio? = porClave[clave]

    /** Después de cambiar el ícono o el nombre de una app: se vuelve a dibujar solo esa. */
    fun redibujar(clave: String) {
        porClave = porClave - clave
        recargar()
    }

    private val cambios = object : LauncherApps.Callback() {
        override fun onPackageRemoved(paquete: String, usuario: UserHandle) = recargar(paquete)
        override fun onPackageAdded(paquete: String, usuario: UserHandle) = recargar(paquete)
        override fun onPackageChanged(paquete: String, usuario: UserHandle) = recargar(paquete)
        override fun onPackagesAvailable(paquetes: Array<out String>, usuario: UserHandle, reemplazando: Boolean) = recargar(*paquetes)
        override fun onPackagesUnavailable(paquetes: Array<out String>, usuario: UserHandle, reemplazando: Boolean) = recargar(*paquetes)
    }

    fun empezar() {
        lanzador.registerCallback(cambios)
        recargar()
    }

    fun terminar() = runCatching { lanzador.unregisterCallback(cambios) }

    /** Vuelve a leer; los íconos de [cambiados] se dibujan de nuevo (los demás se reusan). */
    fun recargar(vararg cambiados: String) {
        if (cambiados.isNotEmpty()) porClave = porClave.filterValues { it.paquete !in cambiados }
        carga?.cancel()
        carga = alcance.launch {
            val lista = withContext(Dispatchers.Default) { leer() }
            porClave = lista.associateBy { it.clave }
            apps = lista
            cargado = true
        }
    }

    private fun leer(): List<AppDeInicio> {
        val anteriores = porClave
        return usuarios.userProfiles.flatMap { usuario ->
            runCatching { lanzador.getActivityList(null, usuario) }.getOrDefault(emptyList()).mapNotNull { info ->
                val clave = clave(info.componentName, usuario)
                // Reusar el ícono ya dibujado si la app no cambió.
                val previa = anteriores[clave]
                val etiqueta = propios.nombre(clave) ?: info.label?.toString().orEmpty()
                if (previa != null && previa.etiqueta == etiqueta) return@mapNotNull previa
                runCatching {
                    val (imagen, delTema) = icono(clave, info)
                    AppDeInicio(clave, etiqueta, info.componentName, usuario, imagen, delTema)
                }.getOrNull()
            }
        }.sortedBy { it.etiqueta.lowercase() }
    }

    /** El ícono de la app y si es uno del tema. */
    private fun icono(clave: String, info: LauncherActivityInfo): Pair<ImageBitmap, Boolean> {
        propios.leerIcono(clave, tamanoIcono)?.let { return it.asImageBitmap() to false }
        val delTema = iconosDelTema[info.componentName.flattenToShortString()] ?: iconosDelTema[info.componentName.flattenToString()]
            ?: iconosDelTema[info.componentName.packageName]
        delTema?.let { f ->
            runCatching { BitmapFactory.decodeFile(f.path)?.scale(tamanoIcono, tamanoIcono) }.getOrNull()?.let { return it.asImageBitmap() to true }
        }
        val delPaquete = iconos?.icono(info.componentName)?.let { app.packageManager.getUserBadgedIcon(it, info.user) }
        return (delPaquete ?: info.getBadgedIcon(0)).toBitmap(tamanoIcono, tamanoIcono).asImageBitmap() to false
    }

    fun clave(componente: ComponentName, usuario: UserHandle): String =
        "${componente.flattenToString()}#${usuarios.getSerialNumberForUser(usuario)}"

    fun abrir(app: AppDeInicio, desde: Rect? = null) = runCatching {
        lanzador.startMainActivity(app.componente, app.usuario, desde, null)
    }

    fun abrirInfo(app: AppDeInicio) = runCatching {
        lanzador.startAppDetailsActivity(app.componente, app.usuario, null, null)
    }

    /** Desinstalar (Android pregunta antes). */
    fun desinstalar(contexto: Context, app: AppDeInicio) = runCatching {
        contexto.startActivity(
            Intent(Intent.ACTION_DELETE, android.net.Uri.fromParts("package", app.paquete, null))
                .putExtra(Intent.EXTRA_USER, app.usuario)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Los atajos de la app (solo si Camstyling es el inicio elegido; si no, Android no los da). */
    fun atajos(app: AppDeInicio): List<ShortcutInfo> {
        if (!lanzador.hasShortcutHostPermission()) return emptyList()
        val consulta = LauncherApps.ShortcutQuery()
            .setPackage(app.paquete)
            .setActivity(app.componente)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
            )
        return runCatching { lanzador.getShortcuts(consulta, app.usuario).orEmpty() }.getOrDefault(emptyList())
            // Primero los fijos de la app (manifest), después los que cambian (los últimos chats, por ejemplo).
            .sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank })).take(6)
    }

    /** El ícono de un atajo, o null si la app no le puso. */
    fun iconoDeAtajo(atajo: ShortcutInfo, densidad: Int): ImageBitmap? = runCatching {
        lanzador.getShortcutIconDrawable(atajo, densidad)?.toBitmap(96, 96)?.asImageBitmap()
    }.getOrNull()

    fun abrirAtajo(atajo: ShortcutInfo) = runCatching {
        lanzador.startShortcut(atajo.`package`, atajo.id, null, null, atajo.userHandle)
    }

    /** La primera app que responde a una categoría ("teléfono", "cámara"...), para armar el dock la primera vez. */
    fun porCategoria(categoria: String): AppDeInicio? = porAccion(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, categoria))

    /** La app que abre ese intento; si hay varias sin elegir, la primera de ellas. */
    fun porAccion(intento: Intent): AppDeInicio? {
        val pm = app.packageManager
        val elegido = pm.resolveActivity(intento, 0)?.activityInfo?.packageName
        val paquetes = if (elegido != null && elegido != "android") {
            listOf(elegido)
        } else {
            pm.queryIntentActivities(intento, 0).map { it.activityInfo.packageName }
        }
        val propio = Process.myUserHandle()
        return paquetes.firstNotNullOfOrNull { p -> apps.firstOrNull { it.paquete == p && it.usuario == propio } }
    }
}
