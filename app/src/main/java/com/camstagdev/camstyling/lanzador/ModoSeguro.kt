package com.camstagdev.camstyling.lanzador

import android.content.Context
import android.os.Process
import android.util.Log
import androidx.core.content.edit
import kotlin.system.exitProcess

/**
 * Si el inicio se cae dos veces en dos minutos (un tema importado roto, un
 * diseño que no se puede dibujar...), la próxima vez abre el modo seguro:
 * un inicio mínimo sin tema, con la lista de apps y botones para
 * restablecer. Así la pantalla de inicio nunca queda en negro.
 *
 * Solo cuenta los fallos mientras el inicio está a la vista (o abriéndose).
 * Lo guarda en "lanzador_arranque", que no va al respaldo.
 *
 * Al segundo fallo el proceso se cierra sin avisarle a Android que se cayó:
 * si Android ve dos caídas seguidas del inicio, olvida cuál es el inicio
 * predeterminado y pregunta cuál usar, y el modo seguro solo aparecía si se
 * volvía a elegir Camstyling. Así Android vuelve a abrir el inicio solo y
 * entra directo al modo seguro.
 */
object ModoSeguro {

    private const val VENTANA_MS = 2 * 60_000L
    private const val FALLOS = 2

    @Volatile
    private var vigilando = false

    /** El inicio está a la vista o abriéndose (de onCreate a onStop). */
    @Volatile
    var inicioVisible = false

    private fun prefs(contexto: Context) = contexto.applicationContext.getSharedPreferences("lanzador_arranque", Context.MODE_PRIVATE)

    /** Anota cada fallo del proceso mientras el inicio está a la vista, y deja que Android siga como siempre. */
    fun vigilar(contexto: Context) {
        if (vigilando) return
        vigilando = true
        val app = contexto.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { hilo, error ->
            var aSeguro = false
            if (inicioVisible) {
                runCatching {
                    val ahora = System.currentTimeMillis()
                    val recientes = fallos(app).filter { ahora - it < VENTANA_MS } + ahora
                    // Si el modo seguro ya estaba y aun así se cae, Android sigue como siempre (sin bucles).
                    aSeguro = recientes.size >= FALLOS && !activo(app)
                    // commit(): el proceso se cierra justo después.
                    prefs(app).edit(commit = true) {
                        putString("fallos", recientes.joinToString(","))
                        putString("error", "${error.javaClass.simpleName}: ${error.message.orEmpty()}".take(300))
                        if (recientes.size >= FALLOS) putBoolean("activo", true)
                    }
                }
            }
            if (aSeguro) {
                // Cerrar sin contar como caída: Android reabre el inicio y este abre el modo seguro.
                Log.e("Camstyling", "El inicio se cayó otra vez: la próxima vez abre el modo seguro", error)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
            anterior?.uncaughtException(hilo, error)
        }
    }

    private fun fallos(contexto: Context): List<Long> =
        prefs(contexto).getString("fallos", "").orEmpty().split(",").mapNotNull { it.toLongOrNull() }

    /** Si el inicio tiene que abrir en modo seguro. */
    fun activo(contexto: Context): Boolean = prefs(contexto).getBoolean("activo", false)

    /** Lo último que falló, para mostrarlo. */
    fun ultimoError(contexto: Context): String? = prefs(contexto).getString("error", null)

    /** Vuelve al inicio normal y olvida los fallos. */
    fun salir(contexto: Context) = prefs(contexto).edit(commit = true) { clear() }
}
