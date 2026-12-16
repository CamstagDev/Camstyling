package com.camstagdev.camstyling.lanzador

import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Lo que el inicio le pide al sistema. */
object SistemaDeInicio {

    /** Si Camstyling es la pantalla de inicio elegida. */
    fun esInicio(contexto: Context): Boolean {
        val roles = contexto.getSystemService(RoleManager::class.java)
        return roles?.isRoleHeld(RoleManager.ROLE_HOME) == true
    }

    /**
     * El intento que pide a Android usar Camstyling como inicio (un diálogo
     * del sistema). Si el teléfono no lo tiene, la pantalla de "App de inicio".
     */
    fun pedirSerInicio(contexto: Context): Intent {
        val roles = contexto.getSystemService(RoleManager::class.java)
        return if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
            roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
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
