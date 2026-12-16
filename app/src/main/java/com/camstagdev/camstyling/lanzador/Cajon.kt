package com.camstagdev.camstyling.lanzador

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.LocalTema
import java.text.Normalizer

/** Todas las apps por nombre, con buscador. Se abre deslizando hacia arriba. */
@Composable
fun Cajon(lanzador: Lanzador, conTeclado: Boolean, alCerrar: () -> Unit, alMantener: (Objetivo) -> Unit) {
    val escritorio = lanzador.escritorio
    val catalogo = lanzador.catalogo
    var busqueda by remember { mutableStateOf("") }
    var verOcultas by remember { mutableStateOf(false) }
    val umbral = with(LocalDensity.current) { 80.dp.toPx() }

    val foco = remember { FocusRequester() }
    LaunchedEffect(conTeclado) { if (conTeclado) runCatching { foco.requestFocus() } }

    val texto = sinAcentos(busqueda.trim())
    val usos = lanzador.usos
    val visibles = catalogo.apps.filter { app ->
        (verOcultas || app.clave !in escritorio.ocultas) && (texto.isEmpty() || sinAcentos(app.etiqueta).contains(texto, ignoreCase = true))
    }.let { lista ->
        if (escritorio.ordenCajon == OrdenCajon.USO) lista.sortedByDescending { usos[it.clave] ?: 0 } else lista
    }
    val comoSeVe = escritorio.copy(nombresInicio = escritorio.nombresCajon)

    fun abrir(app: AppDeInicio) {
        lanzador.abrir(app)
        alCerrar()
    }

    val tema = LocalTema.current
    Column(Modifier.fillMaxSize().background(tema.colores.cajon).margenesDeInicio()) {
        // La manija: deslizarla hacia abajo cierra el cajón.
        Box(
            Modifier.fillMaxWidth().height(36.dp).pointerInput(Unit) {
                var recorrido = 0f
                detectVerticalDragGestures(
                    onDragStart = { recorrido = 0f },
                    onVerticalDrag = { _, paso -> recorrido += paso },
                    onDragEnd = { if (recorrido > umbral) alCerrar() },
                )
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
        }
        OutlinedTextField(
            busqueda, { busqueda = it },
            placeholder = { Text("Buscar apps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { visibles.firstOrNull()?.let { abrir(it) } }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White.copy(alpha = 0.6f), unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).focusRequester(foco),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(escritorio.columnasCajon),
            modifier = Modifier.weight(1f).padding(top = 8.dp),
        ) {
            items(visibles, key = { it.clave }) { app ->
                IconoApp(app, comoSeVe, alTocar = { abrir(app) }, alMantener = { alMantener(Objetivo.EnCajon(app.clave)) })
            }
            if (escritorio.ocultas.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.Center) {
                        FilterChip(
                            selected = verOcultas,
                            onClick = { verOcultas = !verOcultas },
                            label = { Text("Ver las escondidas (${escritorio.ocultas.size})", color = Color.White) },
                        )
                    }
                }
            }
        }
    }
}

/** "Cámara" encuentra "Camara": se comparan sin tildes. */
private fun sinAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
