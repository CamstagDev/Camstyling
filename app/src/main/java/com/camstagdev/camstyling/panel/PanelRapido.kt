package com.camstagdev.camstyling.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.imagenDelTema

/**
 * El panel de Camstyling: baja desde arriba, en el inicio o (con el servicio
 * de accesibilidad) sobre cualquier app. Qué piezas muestra, en qué orden y
 * con qué colores y formas lo decide el tema elegido.
 */
@Composable
fun PanelRapido(enSistema: Boolean, alCerrar: () -> Unit) {
    val tema = LocalTema.current
    val col = tema.colores
    var version by remember { mutableIntStateOf(0) }
    val contexto = ContextoPieza(tema, version, refrescar = { version++ }, cerrar = alCerrar, enSistema = enSistema)
    val fondo = remember(tema.id, tema.panel.imagenFondo) { imagenDelTema(tema, tema.panel.imagenFondo) }
    val umbral = with(LocalDensity.current) { 60.dp.toPx() }
    val alto = LocalConfiguration.current.screenHeightDp.dp

    // Tocar fuera del panel lo cierra.
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .pointerInput(Unit) { detectTapGestures { alCerrar() } },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
                .clip(RoundedCornerShape(tema.formas.panel.dp))
                .background(col.fondoPanel)
                // Los toques dentro del panel no lo cierran.
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Box {
                if (fondo != null) {
                    Image(fondo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                }
                Column(
                    Modifier.heightIn(max = alto * 0.85f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    tema.panel.piezas.forEach { id -> Piezas.todas[id]?.invoke(contexto) }
                }
            }
            // La manija: deslizar hacia arriba cierra el panel.
            Box(
                Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
                    var recorrido = 0f
                    detectVerticalDragGestures(
                        onDragStart = { recorrido = 0f },
                        onVerticalDrag = { _, paso -> recorrido += paso },
                        onDragEnd = { if (recorrido < -umbral) alCerrar() },
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(col.textoSuave))
            }
        }
    }
}
