package com.camstagdev.camstyling.temas

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.camstagdev.camstyling.fondos.Fondos
import com.camstagdev.camstyling.fondos.Pantalla
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Los fondos por hora del tema (inicio.fondosPorHora): una imagen para la
 * mañana, otra para la tarde y otra para la noche. Para no gastar batería
 * no hay nada prendido: un solo trabajo de WorkManager despierta cuando
 * empieza la próxima parte del día, pone su imagen y se vuelve a programar
 * para la siguiente (tres veces al día).
 */
object FondosDelTema {

    private const val NOMBRE = "fondos-del-tema"

    /** La parte del día que se ve ahora en el inicio (la actualiza el inicio al cambiar de parte). */
    var parteVista by mutableStateOf<ParteDelDia?>(null)

    /**
     * El color de la hora y los nombres del inicio ahora: el de la parte del
     * día si el tema trae uno, o null para el de siempre.
     */
    fun colorTextoAhora(tema: Tema): Color? {
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.enUso) return null
        return fondos.franjas[parteVista ?: parteActual(tema)]?.colorTexto
    }

    /** Si el tema en uso controla el fondo (entonces el cambio con fotos de una carpeta se pausa). */
    fun controlaElFondo(contexto: Context): Boolean = Temas.cargar(contexto).inicio.fondosPorHora.enUso

    /** La parte del día de ahora según el tema. */
    fun parteActual(tema: Tema, ahora: LocalTime = LocalTime.now()): ParteDelDia =
        tema.inicio.fondosPorHora.parteDe(ahora.hour * 60 + ahora.minute)

    /**
     * Arma el trabajo: [ahora] lo corre ya (al elegir o editar el tema);
     * si no, cuando empieza la próxima parte del día. Si el tema no tiene
     * fondos por hora, lo quita.
     */
    fun programar(contexto: Context, ahora: Boolean = true, forzar: Boolean = false) {
        val trabajos = WorkManager.getInstance(contexto)
        val tema = Temas.cargar(contexto)
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.enUso) {
            trabajos.cancelUniqueWork(NOMBRE)
            return
        }
        val hora = LocalTime.now()
        // Un minuto de margen, para despertar ya dentro de la parte nueva.
        val espera = if (ahora) 0L else (fondos.minutosHastaElCambio(hora.hour * 60 + hora.minute) * 60L - hora.second + 60L)
        val pedido = OneTimeWorkRequestBuilder<CambioDeFondoDelTema>()
            .setInitialDelay(espera, TimeUnit.SECONDS)
            .setInputData(workDataOf("forzar" to forzar))
            .build()
        trabajos.enqueueUniqueWork(NOMBRE, ExistingWorkPolicy.REPLACE, pedido)
    }

    /**
     * Pone la imagen de la parte del día de ahora, si no es la que ya está
     * (o siempre, con [forzar]). Devuelve la parte puesta, o null.
     */
    fun aplicar(contexto: Context, forzar: Boolean): ParteDelDia? {
        val tema = Temas.cargar(contexto)
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.enUso) return null
        val parte = parteActual(tema)
        // Si esa parte no trae imagen, se queda la que estaba.
        val archivo = tema.archivo(fondos.franjas[parte]?.imagen) ?: return null
        val huella = "${tema.id}|${parte.name}|${archivo.path}|${archivo.lastModified()}|${fondos.pantalla}"
        val prefs = contexto.getSharedPreferences("fondos-del-tema", Context.MODE_PRIVATE)
        if (!forzar && prefs.getString("puesto", null) == huella) return null
        val pantalla = when (fondos.pantalla) {
            "inicio" -> Pantalla.INICIO
            "bloqueo" -> Pantalla.BLOQUEO
            else -> Pantalla.LAS_DOS
        }
        Fondos.poner(contexto, Uri.fromFile(archivo), pantalla)
        prefs.edit { putString("puesto", huella) }
        return parte
    }
}

/** El trabajo: pone el fondo que toca y se programa para la próxima parte del día. */
class CambioDeFondoDelTema(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        // Si falla (imagen dañada) se intenta en la próxima parte del día.
        runCatching { FondosDelTema.aplicar(applicationContext, inputData.getBoolean("forzar", false)) }
        FondosDelTema.programar(applicationContext, ahora = false)
        Result.success()
    }
}

/** El color del texto del inicio ahora (cambia con la parte del día si el tema lo pide). */
fun colorTextoInicio(tema: Tema): Color = FondosDelTema.colorTextoAhora(tema) ?: tema.colores.textoInicio
