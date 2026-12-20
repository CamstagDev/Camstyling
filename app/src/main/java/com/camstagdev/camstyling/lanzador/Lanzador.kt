package com.camstagdev.camstyling.lanzador

import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.camstagdev.camstyling.MainActivity
import com.camstagdev.camstyling.avisos.EscuchaNotificaciones
import com.camstagdev.camstyling.panel.ServicioPanel
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.TemaCamstyling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * La pantalla de inicio de Camstyling. Es la actividad que Android abre con
 * el botón (o el gesto) de inicio cuando se elige Camstyling como app de
 * inicio. Los módulos de siempre siguen en MainActivity ("Ajustes de
 * Camstyling").
 */
class Lanzador : ComponentActivity() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var catalogo: Catalogo
        private set
    lateinit var widgets: Widgets
        private set
    private lateinit var almacen: AlmacenEscritorio

    var escritorio by mutableStateOf(Escritorio.NUEVO)
        private set

    /** Sube cada vez que se toca "inicio" estando ya en el inicio: cierra todo y vuelve a la primera página. */
    var vueltasAlInicio by mutableIntStateOf(0)
        private set

    /** Sube cada vez que el inicio vuelve a verse (para releer permisos y si es el inicio elegido). */
    var vecesAlFrente by mutableIntStateOf(0)
        private set

    /** El widget que se mantuvo presionado, para preguntar si se quita. */
    var widgetMantenido by mutableStateOf<Int?>(null)

    private var widgetPendiente: Pair<Int, AppWidgetProviderInfo>? = null

    private val vincularWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val (id, info) = widgetPendiente ?: return@registerForActivityResult
        if (r.resultCode == Activity.RESULT_OK) configurarWidget(id, info) else cancelarWidget(id)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        ModoSeguro.vigilar(this)
        // Un fallo al abrir el inicio también cuenta.
        ModoSeguro.inicioVisible = true
        almacen = AlmacenEscritorio(this)
        escritorio = almacen.leer()
        encenderPuntos()
        catalogo = Catalogo(this, alcance)
        widgets = Widgets(this)
        widgets.alMantener = { widgetMantenido = it }
        catalogo.empezar()
        usos = prefsUsos.all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()
        mostrar()
    }

    /** Si el inicio está en modo seguro (se cayó varias veces seguidas). */
    var seguro by mutableStateOf(false)
        private set

    private fun mostrar() {
        seguro = ModoSeguro.activo(this)
        setContent {
            if (seguro) {
                InicioSeguro(this, alSalir = { ModoSeguro.salir(this); seguro = false })
            } else {
                TemaCamstyling { PantallaLanzador(this) }
            }
        }
    }

    /** Borra páginas, dock, carpetas y widgets; las apps ocultas y los ajustes de la cuadrícula se quedan. */
    fun restablecerDiseno() {
        escritorio.paginas.flatten().filterIsInstance<Elemento.Widget>().forEach { widgets.borrar(it.id) }
        cambiar(escritorio.copy(paginas = listOf(emptyList()), dock = emptyList(), armado = false))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // El fondo de pantalla siempre centrado (el inicio no lo mueve al pasar de página): así el fondo
        // desenfocado del cajón con vidrio cae justo sobre el de verdad.
        runCatching { WallpaperManager.getInstance(this).setWallpaperOffsets(window.decorView.windowToken, 0.5f, 0.5f) }
    }

    override fun onStart() {
        super.onStart()
        ModoSeguro.inicioVisible = true
        widgets.empezar()
    }

    override fun onResume() {
        super.onResume()
        // Las apps ocultas se cambian en Camstyling (otra pantalla): releer al volver.
        val guardado = almacen.leer()
        if (guardado != escritorio) escritorio = guardado
        encenderPuntos()
        vecesAlFrente++
    }

    override fun onStop() {
        ModoSeguro.inicioVisible = false
        widgets.terminar()
        super.onStop()
    }

    override fun onDestroy() {
        catalogo.terminar()
        alcance.cancel()
        super.onDestroy()
    }

    override fun onNewIntent(intento: Intent) {
        super.onNewIntent(intento)
        if (intento.action == Intent.ACTION_MAIN) {
            vueltasAlInicio++
            // Inicio también cierra el panel que baja sobre todo (es otra ventana: no se entera solo).
            ServicioPanel.activo?.cerrarPanel()
        }
    }

    /** Cuántas veces se abrió cada app desde el inicio (para ordenar el cajón por uso). Solo en el teléfono. */
    var usos by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    private val prefsUsos by lazy { getSharedPreferences("lanzador_usos", MODE_PRIVATE) }

    fun abrir(app: AppDeInicio) {
        catalogo.abrir(app)
        val n = (usos[app.clave] ?: 0) + 1
        usos = usos + (app.clave to n)
        prefsUsos.edit().putInt(app.clave, n).apply()
    }

    fun cambiar(nuevo: Escritorio) {
        escritorio = nuevo
        almacen.guardar(nuevo)
        if (Puntos.encendidos != nuevo.puntos) encenderPuntos()
    }

    /** Avisa al servicio de notificaciones si tiene que contar para los puntos. */
    private fun encenderPuntos() {
        Puntos.encendidos = escritorio.puntos
        EscuchaNotificaciones.activa?.recontar()
    }

    /** La primera vez: un dock con teléfono, mensajes, navegador, cámara y galería, y los ajustes en la primera página. */
    fun armarSiHaceFalta() {
        if (escritorio.armado || !catalogo.cargado) return
        val dock = listOfNotNull(
            catalogo.porAccion(Intent(Intent.ACTION_DIAL)),
            catalogo.porCategoria(Intent.CATEGORY_APP_MESSAGING),
            catalogo.porCategoria(Intent.CATEGORY_APP_BROWSER),
            catalogo.porAccion(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
            catalogo.porCategoria(Intent.CATEGORY_APP_GALLERY),
        ).map { it.clave }.distinct().take(escritorio.tamanoDock).map { Elemento.App(it) }
        val propia = catalogo.apps.firstOrNull { it.paquete == packageName }
        val primera = listOfNotNull(propia).map { Elemento.App(it.clave) }
        cambiar(escritorio.copy(dock = dock, paginas = listOf(primera), armado = true))
    }

    fun abrirAjustes(modulo: Modulo? = null) {
        startActivity(Intent(this, MainActivity::class.java).apply { if (modulo != null) putExtra(MainActivity.EXTRA_MODULO, modulo.name) })
    }

    /** Paso 1 al agregar un widget: pedir permiso para ponerlo (Android pregunta solo la primera vez por app). */
    fun agregarWidget(info: AppWidgetProviderInfo) {
        val id = widgets.host.allocateAppWidgetId()
        widgetPendiente = id to info
        if (widgets.gestor.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            configurarWidget(id, info)
        } else {
            vincularWidget.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
            )
        }
    }

    /** Paso 2: si el widget tiene su pantalla de configuración, abrirla. */
    private fun configurarWidget(id: Int, info: AppWidgetProviderInfo) {
        if (info.configure == null) {
            ponerWidget(id, info)
            return
        }
        widgetPendiente = id to info
        val abierto = runCatching {
            widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, PEDIDO_CONFIGURAR, null)
        }.isSuccess
        if (!abierto) ponerWidget(id, info)
    }

    @Deprecated("Solo para la configuración de widgets, que usa requestCode.")
    @Suppress("DEPRECATION")
    override fun onActivityResult(pedido: Int, resultado: Int, datos: Intent?) {
        super.onActivityResult(pedido, resultado, datos)
        if (pedido != PEDIDO_CONFIGURAR) return
        val (id, info) = widgetPendiente ?: return
        if (resultado == Activity.RESULT_OK) ponerWidget(id, info) else cancelarWidget(id)
    }

    private fun ponerWidget(id: Int, info: AppWidgetProviderInfo) {
        widgetPendiente = null
        cambiar(escritorio.agregar(Elemento.Widget(id, widgets.filas(info))))
    }

    private fun cancelarWidget(id: Int) {
        widgetPendiente = null
        widgets.borrar(id)
    }

    private companion object {
        const val PEDIDO_CONFIGURAR = 71
    }
}
