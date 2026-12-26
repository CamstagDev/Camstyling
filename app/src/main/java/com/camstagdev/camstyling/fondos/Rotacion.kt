package com.camstagdev.camstyling.fondos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/**
 * El trabajo del antiguo menú Fondos (fotos de una carpeta cada tanto).
 * Ahora eso vive en el tema (ver FondosDelTema y CarpetasDeFondo); si quedó
 * programado de antes, al despertar se quita solo.
 */
class CambioDeFondo(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        WorkManager.getInstance(applicationContext).cancelUniqueWork("fondos")
        return Result.success()
    }
}
