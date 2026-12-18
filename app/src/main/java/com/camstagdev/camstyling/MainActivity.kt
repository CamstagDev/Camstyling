package com.camstagdev.camstyling

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.camstagdev.camstyling.adicionales.PantallaAdicionales
import com.camstagdev.camstyling.avisos.PantallaAvisos
import com.camstagdev.camstyling.fondos.PantallaFondos
import com.camstagdev.camstyling.llamadas.PantallaLlamadas
import com.camstagdev.camstyling.perfiles.PantallaPerfiles
import com.camstagdev.camstyling.privacidad.PantallaOcultas
import com.camstagdev.camstyling.temas.PantallaTemas
import com.camstagdev.camstyling.tonos.PantallaTonos
import com.camstagdev.camstyling.ui.Bienvenida
import com.camstagdev.camstyling.sistema.PantallaPermisos
import com.camstagdev.camstyling.ui.Modulo
import com.camstagdev.camstyling.ui.PantallaBienvenida
import com.camstagdev.camstyling.ui.PantallaInicio
import com.camstagdev.camstyling.ui.TemaCamstyling
import com.camstagdev.camstyling.vibracion.PantallaVibracion

class MainActivity : ComponentActivity() {

    // Sube cada vez que la app vuelve al frente, para releer los permisos
    // (el usuario los da en Ajustes, fuera de la app).
    private var vecesAlFrente by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TemaCamstyling {
                // El inicio puede abrir directo un módulo (por ejemplo, Fondos).
                val pedido = intent.getStringExtra(EXTRA_MODULO)?.let { n -> Modulo.entries.firstOrNull { it.name == n } }
                var abierto by rememberSaveable { mutableStateOf(pedido) }
                // La primera vez (o desde "Guía de inicio"): la bienvenida con los permisos en orden.
                var guia by rememberSaveable { mutableStateOf(pedido == null && !Bienvenida.vista(this)) }
                if (guia) {
                    BackHandler { guia = false }
                    PantallaBienvenida(vecesAlFrente = vecesAlFrente, alTerminar = { guia = false })
                } else when (abierto) {
                    null -> PantallaInicio(vecesAlFrente = vecesAlFrente, alAbrir = { abierto = it }, alGuia = { guia = true })
                    Modulo.TONOS -> {
                        BackHandler { abierto = null }
                        PantallaTonos(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.VIBRACION -> {
                        BackHandler { abierto = null }
                        PantallaVibracion(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.FONDOS -> {
                        BackHandler { abierto = null }
                        PantallaFondos(alVolver = { abierto = null })
                    }
                    Modulo.PERFILES -> {
                        BackHandler { abierto = null }
                        PantallaPerfiles(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.AVISOS -> {
                        BackHandler { abierto = null }
                        PantallaAvisos(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.LLAMADAS -> {
                        BackHandler { abierto = null }
                        PantallaLlamadas(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.TEMAS -> {
                        BackHandler { abierto = null }
                        PantallaTemas(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.OCULTAS -> {
                        BackHandler { abierto = null }
                        PantallaOcultas(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.ADICIONALES -> {
                        BackHandler { abierto = null }
                        PantallaAdicionales(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                    Modulo.PERMISOS -> {
                        BackHandler { abierto = null }
                        PantallaPermisos(vecesAlFrente = vecesAlFrente, alVolver = { abierto = null })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vecesAlFrente++
    }

    companion object {
        const val EXTRA_MODULO = "modulo"
    }
}
