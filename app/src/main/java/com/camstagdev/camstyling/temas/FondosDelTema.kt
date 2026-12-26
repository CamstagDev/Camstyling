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
 * Los fondos del tema: el fijo, o uno para la mañana, la tarde y la noche
 * (inicio.fondosPorHora). Cada uno puede ser una imagen del tema o una
 * carpeta de fotos de este teléfono ([CarpetasDeFondo]) que va cambiando
 * cada tanto. Para no gastar batería no hay nada prendido: un solo trabajo
 * de WorkManager despierta cuando empieza la próxima parte del día o toca
 * la próxima foto, pone la imagen y se vuelve a programar.
 */
object FondosDelTema {

    private const val NOMBRE = "fondos-del-tema"
    private const val HORA = 60 * 60 * 1000L

    /** La parte del día que se ve ahora en el inicio (la actualiza el inicio al cambiar de parte). */
    var parteVista by mutableStateOf<ParteDelDia?>(null)

    /**
     * El color de la hora y los nombres del inicio ahora: el de la parte del
     * día si el tema trae uno, o null para el de siempre.
     */
    fun colorTextoAhora(tema: Tema): Color? {
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.activo) return null
        return fondos.franjas[parteVista ?: parteActual(tema)]?.colorTexto
    }

    /** Si el tema usa fondos por hora: activos y con una imagen o una carpeta en alguna parte. */
    fun porHora(contexto: Context, tema: Tema): Boolean {
        val fondos = tema.inicio.fondosPorHora
        if (!fondos.activo) return false
        val carpetas = CarpetasDeFondo(contexto)
        return fondos.franjas.values.any { it.imagen != null } ||
            ParteDelDia.entries.any { carpetas.carpeta(tema.id, it.clave) != null }
    }

    /** La parte de los fondos que toca ahora: la del día, o la fija si el tema no usa fondos por hora. */
    fun parteDeAhora(contexto: Context, tema: Tema): String =
        if (porHora(contexto, tema)) parteActual(tema).clave else CarpetasDeFondo.FIJO

    /** Si el tema en uso pone el fondo solo (por hora o con fotos de una carpeta). */
    fun controlaElFondo(contexto: Context): Boolean {
        val tema = Temas.cargar(contexto)
        return porHora(contexto, tema) || CarpetasDeFondo(contexto).carpeta(tema.id, CarpetasDeFondo.FIJO) != null
    }

    /** La parte del día de ahora según el tema. */
    fun parteActual(tema: Tema, ahora: LocalTime = LocalTime.now()): ParteDelDia =
        tema.inicio.fondosPorHora.parteDe(ahora.hour * 60 + ahora.minute)

    private fun pantallaDe(tema: Tema) = when (tema.inicio.fondosPorHora.pantalla) {
        "inicio" -> Pantalla.INICIO
        "bloqueo" -> Pantalla.BLOQUEO
        else -> Pantalla.LAS_DOS
    }

    /**
     * Arma el trabajo: [ahora] lo corre ya (al elegir o editar el tema);
     * si no, cuando empieza la próxima parte del día o toca la próxima foto.
     * Si el tema no pone el fondo solo, lo quita.
     */
    fun programar(contexto: Context, ahora: Boolean = true, forzar: Boolean = false) {
        val trabajos = WorkManager.getInstance(contexto)
        val tema = Temas.cargar(contexto)
        CarpetasDeFondo(contexto).traerLoDeAntes(tema)
        if (!controlaElFondo(contexto)) {
            trabajos.cancelUniqueWork(NOMBRE)
            return
        }
        val espera = if (ahora) 0L else esperaHastaLoQueSigue(contexto, tema)
        val pedido = OneTimeWorkRequestBuilder<CambioDeFondoDelTema>()
            .setInitialDelay(espera, TimeUnit.SECONDS)
            .setInputData(workDataOf("forzar" to forzar))
            .build()
        trabajos.enqueueUniqueWork(NOMBRE, ExistingWorkPolicy.REPLACE, pedido)
    }

    /** Segundos hasta el próximo cambio: la próxima parte del día o, con una carpeta, la próxima foto. */
    private fun esperaHastaLoQueSigue(contexto: Context, tema: Tema): Long {
        val hora = LocalTime.now()
        val carpetas = CarpetasDeFondo(contexto)
        // Un minuto de margen, para despertar ya dentro de la parte nueva.
        val hastaLaParte = if (porHora(contexto, tema)) {
            tema.inicio.fondosPorHora.minutosHastaElCambio(hora.hour * 60 + hora.minute) * 60L - hora.second + 60L
        } else {
            Long.MAX_VALUE
        }
        val hastaLaFoto = if (carpetas.carpeta(tema.id, parteDeAhora(contexto, tema)) != null) {
            val pasado = (System.currentTimeMillis() - carpetas.ultimoCambio).coerceAtLeast(0)
            ((carpetas.horas * HORA - pasado) / 1000).coerceAtLeast(60)
        } else {
            Long.MAX_VALUE
        }
        return minOf(hastaLaParte, hastaLaFoto).takeIf { it != Long.MAX_VALUE } ?: (24 * 60 * 60L)
    }

    /**
     * Pone el fondo que toca ahora, si no es el que ya está (o siempre, con
     * [forzar]): de una carpeta, la foto que sigue cuando cambió la parte o
     * pasó el intervalo; si no, la imagen de la parte del día. Devuelve la
     * parte puesta ("fijo", "manana"...), o null.
     */
    fun aplicar(contexto: Context, forzar: Boolean): String? {
        val tema = Temas.cargar(contexto)
        val parte = parteDeAhora(contexto, tema)
        val prefs = contexto.getSharedPreferences("fondos-del-tema", Context.MODE_PRIVATE)
        val carpetas = CarpetasDeFondo(contexto)
        val carpeta = carpetas.carpeta(tema.id, parte)
        if (carpeta != null) {
            val huella = "${tema.id}|$parte|$carpeta|${tema.inicio.fondosPorHora.pantalla}"
            // Un 10 % de margen: el trabajo nunca cae justo a la hora.
            val yaPaso = System.currentTimeMillis() - carpetas.ultimoCambio >= carpetas.horas * HORA * 9 / 10
            if (!forzar && !yaPaso && prefs.getString("puesto", null) == huella) return null
            val foto = carpetas.siguiente(tema.id, parte) ?: return null
            Fondos.poner(contexto, foto.uri, pantallaDe(tema))
            carpetas.ponerUltimaImagen(tema.id, parte, foto.nombre)
            carpetas.ultimoCambio = System.currentTimeMillis()
            prefs.edit { putString("puesto", huella) }
            return parte
        }
        if (parte == CarpetasDeFondo.FIJO) return null
        val fondos = tema.inicio.fondosPorHora
        // Si esa parte no trae imagen, se queda la que estaba.
        val archivo = tema.archivo(fondos.franjas[parteActual(tema)]?.imagen) ?: return null
        val huella = "${tema.id}|$parte|${archivo.path}|${archivo.lastModified()}|${fondos.pantalla}"
        if (!forzar && prefs.getString("puesto", null) == huella) return null
        Fondos.poner(contexto, Uri.fromFile(archivo), pantallaDe(tema))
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
