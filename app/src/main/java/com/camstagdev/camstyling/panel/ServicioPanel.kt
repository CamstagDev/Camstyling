package com.camstagdev.camstyling.panel

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.camstagdev.camstyling.temas.Temas
import com.camstagdev.camstyling.temas.TemaDeCamstyling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren

/** Dónde se escucha el gesto hacia abajo fuera del inicio. */
enum class LadoDelPanel(val texto: String) {
    IZQUIERDA("Mitad izquierda"),
    DERECHA("Mitad derecha"),
    TODO("Todo el ancho"),
}

/** Los ajustes del panel en todo el teléfono (prefs "panel"). */
class AjustesDelPanel(contexto: Context) {
    val prefs: SharedPreferences = contexto.applicationContext.getSharedPreferences("panel", Context.MODE_PRIVATE)

    /** Si el servicio, ya prendido en Accesibilidad, escucha el gesto en todas las apps. */
    var enTodoElTelefono: Boolean
        get() = prefs.getBoolean("todo", true)
        set(v) = prefs.edit { putBoolean("todo", v) }

    /**
     * Por defecto, todo el ancho. Antes era la mitad izquierda: quien la tenía guardada sin haberla
     * elegido después del cambio ("lado2" sin marcar) pasa una sola vez a todo el ancho.
     */
    var lado: LadoDelPanel
        get() {
            val guardado = prefs.getString("lado", null)
            if (!prefs.getBoolean("lado2", false)) {
                prefs.edit {
                    putBoolean("lado2", true)
                    if (guardado == LadoDelPanel.IZQUIERDA.name) putString("lado", LadoDelPanel.TODO.name)
                }
                if (guardado == LadoDelPanel.IZQUIERDA.name) return LadoDelPanel.TODO
            }
            return runCatching { LadoDelPanel.valueOf(guardado!!) }.getOrDefault(LadoDelPanel.TODO)
        }
        set(v) = prefs.edit { putString("lado", v.name); putBoolean("lado2", true) }

    /** Qué tan oscuro deja la pantalla "Atenuar más" (de 20 a 80 %). */
    var atenuacion: Int
        get() = prefs.getInt("atenuacion", 40)
        set(v) = prefs.edit { putInt("atenuacion", v.coerceIn(20, 80)) }

    /** Si el panel para primero en el mini (como Android) o baja completo de una vez. */
    var dosPasos: Boolean
        get() = prefs.getBoolean("dos_pasos", true)
        set(v) = prefs.edit { putBoolean("dos_pasos", v) }

    /** El orden de los botones del panel completo que eligió la persona, o null para usar el del tema. */
    var ordenInterruptores: List<String>?
        get() = prefs.getString("orden_interruptores", null)?.split(',')?.filter { it.isNotBlank() }
        set(v) = prefs.edit { if (v == null) remove("orden_interruptores") else putString("orden_interruptores", v.joinToString(",")) }

    /** Los botones que la persona escondió del panel completo. */
    var interruptoresOcultos: Set<String>
        get() = prefs.getString("interruptores_ocultos", null)?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()
        set(v) = prefs.edit { putString("interruptores_ocultos", v.joinToString(",")) }

    /** Los botones del panel mini que eligió la persona, o null para usar los del tema. */
    var interruptoresMini: List<String>?
        get() = prefs.getString("interruptores_mini", null)?.split(',')?.filter { it.isNotBlank() }
        set(v) = prefs.edit { if (v == null) remove("interruptores_mini") else putString("interruptores_mini", v.joinToString(",")) }
}

/** "Atenuar más": una capa oscura sobre toda la pantalla, por debajo del brillo mínimo. */
object Atenuador {
    var prendido by mutableStateOf(false)
        internal set

    /** Devuelve false si el servicio de accesibilidad no está prendido (no se puede dibujar sobre las apps). */
    fun alternar(contexto: Context): Boolean {
        val servicio = ServicioPanel.activo ?: return false
        servicio.atenuar(!prendido)
        return true
    }
}

/**
 * Servicio de accesibilidad de Camstyling. Solo dibuja: una franja
 * invisible arriba de la pantalla que abre el panel al deslizar hacia abajo,
 * el panel mismo y la capa de "Atenuar más". No lee el contenido de otras
 * apps ni escucha eventos de ellas (ver res/xml/servicio_panel.xml), así que
 * no gasta batería mientras no se usa.
 */
class ServicioPanel : AccessibilityService() {

    private val ventanas by lazy { getSystemService(WindowManager::class.java) }
    private val ajustes by lazy { AjustesDelPanel(this) }
    private val dueno = DuenoDeVistas()
    private val principal = Handler(Looper.getMainLooper())

    private var franja: View? = null
    private var panel: View? = null
    private var estado: EstadoPanel? = null
    private var capa: View? = null

    // Con reloj de cuadros, para animar el panel fuera de una pantalla.
    private val alcance = CoroutineScope(AndroidUiDispatcher.Main + SupervisorJob())

    private val alCambiarAjustes = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> ponerFranja() }

    override fun onServiceConnected() {
        activo = this
        dueno.crear()
        Temas.cargar(this)
        ajustes.prefs.registerOnSharedPreferenceChangeListener(alCambiarAjustes)
        ponerFranja()
    }

    override fun onAccessibilityEvent(evento: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        apagar()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        apagar()
        super.onDestroy()
    }

    private fun apagar() {
        if (activo !== this) return
        ajustes.prefs.unregisterOnSharedPreferenceChangeListener(alCambiarAjustes)
        quitar(franja); franja = null
        quitar(panel); panel = null
        quitar(capa); capa = null
        estado = null
        alcance.coroutineContext.cancelChildren()
        Atenuador.prendido = false
        dueno.destruir()
        activo = null
    }

    private fun quitar(vista: View?) {
        if (vista != null) runCatching { ventanas.removeView(vista) }
    }

    private fun base(ancho: Int, alto: Int, banderas: Int) = WindowManager.LayoutParams(
        ancho, alto,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        banderas or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun altoBarraDeEstado(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else (24 * resources.displayMetrics.density).toInt()
    }

    /** Pone o quita la franja de arriba según los ajustes. */
    @SuppressLint("ClickableViewAccessibility")
    private fun ponerFranja() {
        // Leer "lado" la primera vez guarda un ajuste, y eso vuelve a llamar a esta función:
        // se lee antes de quitar la franja para que no queden dos puestas.
        val lado = ajustes.lado
        quitar(franja)
        franja = null
        if (!ajustes.enTodoElTelefono) return
        val anchoPantalla = resources.displayMetrics.widthPixels
        val toque = ViewConfiguration.get(this).scaledTouchSlop
        val vista = View(this)
        var inicioY = 0f
        var ultimoY = 0f
        var siguiendo = false
        var velocidad: VelocityTracker? = null
        // El panel aparece apenas el dedo baja un poco y después lo sigue hasta soltar.
        // La franja recibe todo el gesto aunque el dedo ya esté sobre el panel.
        vista.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    inicioY = e.rawY
                    siguiendo = false
                    velocidad?.recycle()
                    velocidad = VelocityTracker.obtain().apply { addMovement(e) }
                }
                MotionEvent.ACTION_MOVE -> {
                    velocidad?.addMovement(e)
                    if (!siguiendo && e.rawY - inicioY > toque) {
                        siguiendo = true
                        // Cuenta desde donde tocó: lo que el dedo ya bajó mientras se arma el panel no se pierde.
                        ultimoY = inicioY
                        abrirPanel(conElDedo = true)
                    }
                    if (siguiendo) {
                        estado?.arrastrar(e.rawY - ultimoY)
                        ultimoY = e.rawY
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (siguiendo) {
                        val v = velocidad?.takeIf { e.actionMasked == MotionEvent.ACTION_UP }
                            ?.apply { computeCurrentVelocity(1000) }?.yVelocity ?: 0f
                        estado?.soltar(v)
                    }
                    siguiendo = false
                    velocidad?.recycle()
                    velocidad = null
                }
            }
            true
        }
        val parametros = base(
            if (lado == LadoDelPanel.TODO) WindowManager.LayoutParams.MATCH_PARENT else anchoPantalla / 2,
            altoBarraDeEstado(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        ).apply {
            gravity = Gravity.TOP or if (lado == LadoDelPanel.DERECHA) Gravity.END else Gravity.START
        }
        runCatching { ventanas.addView(vista, parametros) }.onSuccess { franja = vista }
    }

    /**
     * Abre el panel sobre la app que esté a la vista. Con [conElDedo] queda
     * cerrado y lo baja el arrastre de la franja; si no, baja solo.
     */
    fun abrirPanel(conElDedo: Boolean = false) {
        if (panel != null) {
            if (!conElDedo) estado?.abrir()
            return
        }
        val tema = Temas.cargar(this)
        lateinit var nuevo: EstadoPanel
        // Solo quita su propia ventana (si entretanto se abrió otra, la deja).
        nuevo = EstadoPanel(alcance, altoInicial = resources.displayMetrics.heightPixels * 0.6f, alCerrarse = { if (estado === nuevo) cerrarPanel() })
        estado = nuevo
        val contenedor = object : FrameLayout(this) {
            override fun dispatchKeyEvent(evento: KeyEvent): Boolean {
                if (evento.keyCode == KeyEvent.KEYCODE_BACK) {
                    // Con una respuesta a medio escribir, Atrás primero cierra el campo y el teclado.
                    if (evento.action == KeyEvent.ACTION_UP) {
                        if (hayRespuestaAbierta()) {
                            olvidarRespuesta()
                            clearFocus()
                        } else {
                            nuevo.cerrar()
                        }
                    }
                    return true
                }
                return super.dispatchKeyEvent(evento)
            }
        }
        contenedor.setViewTreeLifecycleOwner(dueno)
        contenedor.setViewTreeSavedStateRegistryOwner(dueno)
        contenedor.addView(ComposeView(this).apply {
            setContent { TemaDeCamstyling { PanelRapido(nuevo, enSistema = true, alCerrar = { nuevo.cerrar() }) } }
        })
        val parametros = base(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, 0).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            val radio = (tema.panel.desenfoque * resources.displayMetrics.density).toInt()
            if (radio > 0 && Build.VERSION.SDK_INT >= 31 && ventanas.isCrossWindowBlurEnabled) {
                flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = radio
            }
        }
        runCatching { ventanas.addView(contenedor, parametros) }
            .onSuccess {
                panel = contenedor
                if (!conElDedo) nuevo.abrir()
            }
            .onFailure { estado = null }
    }

    /** Quita el panel al instante (sin animación). */
    fun cerrarPanel() {
        olvidarRespuesta()
        quitar(panel)
        panel = null
        estado = null
    }

    internal fun atenuar(prender: Boolean) {
        quitar(capa)
        capa = null
        Atenuador.prendido = false
        if (!prender) return
        val vista = View(this).apply { setBackgroundColor(android.graphics.Color.argb(ajustes.atenuacion * 255 / 100, 0, 0, 0)) }
        val parametros = base(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        )
        runCatching { ventanas.addView(vista, parametros) }.onSuccess {
            capa = vista
            Atenuador.prendido = true
        }
    }

    companion object {
        @Volatile
        var activo: ServicioPanel? = null
            private set

        /** Captura de pantalla (cierra el panel antes, para que no salga en la foto). */
        fun capturar(): Boolean {
            val s = activo ?: return false
            s.cerrarPanel()
            s.principal.postDelayed({ s.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) }, 450)
            return true
        }

        fun bloquear(): Boolean {
            val s = activo ?: return false
            s.cerrarPanel()
            s.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            return true
        }
    }
}

/** Lo mínimo que necesita Compose para dibujar en una ventana de un servicio. */
private class DuenoDeVistas : LifecycleOwner, SavedStateRegistryOwner {
    private val ciclo = LifecycleRegistry(this)
    private val guardado = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = ciclo
    override val savedStateRegistry: SavedStateRegistry get() = guardado.savedStateRegistry

    fun crear() {
        if (ciclo.currentState != Lifecycle.State.INITIALIZED) return
        guardado.performRestore(null)
        ciclo.currentState = Lifecycle.State.RESUMED
    }

    fun destruir() {
        if (ciclo.currentState == Lifecycle.State.INITIALIZED) return
        ciclo.currentState = Lifecycle.State.DESTROYED
    }
}
