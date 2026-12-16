package com.camstagdev.camstyling.lanzador

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Mientras llega el panel con temas: atajos a la barra del sistema. */
@Composable
fun PanelProvisional(lanzador: Lanzador, alCerrar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().margenesDeInicio().padding(8.dp).clip(RoundedCornerShape(24.dp))
            .background(Color(0xF2181A22)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(onClick = { alCerrar(); SistemaDeInicio.bajarNotificaciones(lanzador) }) { Text("Notificaciones") }
        FilledTonalButton(onClick = { alCerrar(); SistemaDeInicio.bajarAjustesRapidos(lanzador) }) { Text("Ajustes rápidos") }
    }
}
