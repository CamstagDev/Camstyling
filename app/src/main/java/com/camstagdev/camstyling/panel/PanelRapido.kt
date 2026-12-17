package com.camstagdev.camstyling.panel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.LocalTema
import com.camstagdev.camstyling.temas.imagenDelTema

/**
 * El panel de Camstyling: baja desde arriba, en el inicio o (con el servicio
 * de accesibilidad) sobre cualquier app. Qué piezas muestra, en qué orden y
 * con qué colores y formas lo decide el tema elegido.
 *
 * Sigue el dedo con [estado]: se puede cerrar arrastrándolo hacia arriba
 * (desde la manija, desde lo oscuro de abajo o cuando el contenido ya no
 * se desplaza más) y volver a bajarlo antes de soltar.
 */
@Composable
fun PanelRapido(estado: EstadoPanel, enSistema: Boolean, alCerrar: () -> Unit) {
    val tema = LocalTema.current
    val col = tema.colores
    var version by remember { mutableIntStateOf(0) }
    val contexto = ContextoPieza(tema, version, refrescar = { version++ }, cerrar = alCerrar, enSistema = enSistema)
    val fondo = remember(tema.id, tema.panel.imagenFondo) { imagenDelTema(tema, tema.panel.imagenFondo) }
    val alto = LocalConfiguration.current.screenHeightDp.dp
    val arrastre = rememberDraggableState { estado.arrastrar(it) }
    val anidado = remember(estado) { ArrastreAnidado(estado) }

    // Tocar fuera del panel lo cierra; arrastrar ahí hacia arriba también.
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Color.Black.copy(alpha = 0.35f * estado.avance.value)) }
            .pointerInput(Unit) { detectTapGestures { alCerrar() } }
            .draggable(arrastre, Orientation.Vertical, onDragStopped = { estado.soltar(it) }),
    ) {
        // Esta caja no se mueve: mide hasta dónde llega el panel abierto.
        Box(Modifier.fillMaxWidth().onGloballyPositioned { estado.alto = it.boundsInRoot().bottom.coerceAtLeast(1f) }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = -(1f - estado.avance.value) * estado.alto }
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
                        Modifier
                            .heightIn(max = alto * 0.85f)
                            .nestedScroll(anidado)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        tema.panel.piezas.forEach { id -> Piezas.todas[id]?.invoke(contexto) }
                    }
                }
                // La manija: arrastrarla sube o baja el panel con el dedo.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .draggable(arrastre, Orientation.Vertical, onDragStopped = { estado.soltar(it) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(col.textoSuave))
                }
            }
        }
    }
}

/**
 * Arrastrar el contenido del panel: primero se desplaza; lo que sobra hacia
 * arriba (ya llegó al final) cierra el panel con el dedo, y si está a medio
 * cerrar, bajar el dedo lo vuelve a abrir antes de desplazar.
 */
private class ArrastreAnidado(private val estado: EstadoPanel) : NestedScrollConnection {
    private val aMedias get() = estado.avance.value < 1f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || !aMedias || available.y <= 0f) return Offset.Zero
        estado.arrastrar(available.y)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
        estado.arrastrar(available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!aMedias) return Velocity.Zero
        estado.soltar(available.y)
        return available
    }
}
