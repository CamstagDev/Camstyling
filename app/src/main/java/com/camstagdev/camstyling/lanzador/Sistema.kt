package com.camstagdev.camstyling.lanzador

import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * "Usar como inicio". El diálogo de Android para elegir la app de inicio
 * solo funciona abierto con startActivityForResult (con startActivity se
 * cierra al instante). Si Android no lo muestra (porque ya se rechazó dos
 * veces o el teléfono no lo tiene), se abre Ajustes > App de inicio.
 */
@Composable
fun rememberPedirSerInicio(): () -> Unit {
    val contexto = LocalContext.current
    var abierto by remember { mutableLongStateOf(0L) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Volvió casi enseguida y sin cambiar nada: Android no mostró el diálogo.
        if (!SistemaDeInicio.esInicio(contexto) && System.currentTimeMillis() - abierto < 700) SistemaDeInicio.abrirAjustesDeInicio(contexto)
    }
    return {
        val roles = contexto.getSystemService(RoleManager::class.java)
        if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
            abierto = System.currentTimeMillis()
            runCatching { pedir.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                .onFailure { SistemaDeInicio.abrirAjustesDeInicio(contexto) }
        } else {
            SistemaDeInicio.abrirAjustesDeInicio(contexto)
        }
    }
}

/** Lo que el inicio le pide al sistema. */
object SistemaDeInicio {

    /** Si Camstyling es la pantalla de inicio elegida. */
    fun esInicio(contexto: Context): Boolean {
        val roles = contexto.getSystemService(RoleManager::class.java)
        return roles?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }

    /** Ajustes > Apps > App de inicio (o los ajustes generales si el teléfono no la tiene). */
    fun abrirAjustesDeInicio(contexto: Context) {
        val ok = runCatching { contexto.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (!ok) runCatching { contexto.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /**
     * Baja la barra de notificaciones del sistema. Android no tiene una forma
     * pública: se usa la que usan todos los launchers (permiso EXPAND_STATUS_BAR,
     * que se da solo). Si algún día falla, no pasa nada.
     */
    @SuppressLint("WrongConstant")
    fun bajarNotificaciones(contexto: Context) {
        runCatching {
            val barra = contexto.getSystemService("statusbar") ?: return
            barra.javaClass.getMethod("expandNotificationsPanel").invoke(barra)
        }
    }

    fun bajarAjustesRapidos(contexto: Context) {
        runCatching {
            val barra = contexto.getSystemService("statusbar") ?: return
            barra.javaClass.getMethod("expandSettingsPanel").invoke(barra)
        }
    }
}
