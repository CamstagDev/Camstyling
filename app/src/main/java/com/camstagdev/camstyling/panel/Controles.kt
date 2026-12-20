package com.camstagdev.camstyling.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.EstiloBrillo
import com.camstagdev.camstyling.temas.Tema

/**
 * Una barra que se arrastra (brillo, volumen), con el estilo del tema:
 * GRUESO (barra alta que se llena, con el ícono adentro), BARRA (deslizador
 * de Material) o MINIMO (deslizador fino sin ícono).
 */
@Composable
fun BarraDeValor(tema: Tema, estilo: EstiloBrillo, icono: ImageVector, valor: Float, alto: Int = 38, alCambiar: (Float) -> Unit) {
    val c = tema.colores
    val cambiar by rememberUpdatedState(alCambiar)
    when (estilo) {
        EstiloBrillo.GRUESO -> {
            val forma = RoundedCornerShape(tema.formas.barra.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(alto.dp)
                    .clip(forma)
                    .background(c.apagado)
                    .pointerInput(Unit) {
                        detectTapGestures { p -> cambiar((p.x / size.width).coerceIn(0f, 1f)) }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { cambio, _ -> cambiar((cambio.position.x / size.width).coerceIn(0f, 1f)) }
                    },
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(valor.coerceIn(0.06f, 1f)).clip(forma).background(c.encendido))
                Icon(
                    icono, contentDescription = null,
                    tint = if (valor > 0.12f) c.sobreEncendido else c.sobreApagado,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size((alto * 0.5f).coerceAtMost(22f).dp),
                )
            }
        }
        EstiloBrillo.BARRA, EstiloBrillo.MINIMO -> Row(verticalAlignment = Alignment.CenterVertically) {
            if (estilo == EstiloBrillo.BARRA) Icon(icono, contentDescription = null, tint = c.texto, modifier = Modifier.padding(end = 8.dp))
            Slider(
                value = valor, onValueChange = alCambiar,
                colors = SliderDefaults.colors(thumbColor = c.encendido, activeTrackColor = c.encendido, inactiveTrackColor = c.apagado),
                modifier = Modifier.weight(1f),
            )
        }
    }
}
