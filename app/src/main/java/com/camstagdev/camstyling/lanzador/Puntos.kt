package com.camstagdev.camstyling.lanzador

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Los puntos de notificación de los íconos: cuántas notificaciones tiene
 * cada app en la barra. Los cuenta el servicio que ya escucha las
 * notificaciones (módulo Avisos), solo cuando llega o se quita una y solo
 * si los puntos están prendidos en el inicio: no hay trabajo extra.
 */
object Puntos {

    /** Lo prende el inicio según su ajuste. */
    @Volatile
    var encendidos = false

    /** paquete -> cuántas. */
    var cuentas by mutableStateOf<Map<String, Int>>(emptyMap())
        internal set
}
