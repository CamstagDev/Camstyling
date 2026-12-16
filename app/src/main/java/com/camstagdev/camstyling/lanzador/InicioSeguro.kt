package com.camstagdev.camstyling.lanzador

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.temas.Temas

/**
 * El inicio mínimo del modo seguro: sin tema, sin widgets ni paquete de
 * íconos. Solo las apps, por nombre, y lo necesario para arreglar lo que
 * hizo caer el inicio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InicioSeguro(lanzador: Lanzador, alSalir: () -> Unit) {
    val catalogo = lanzador.catalogo
    var busqueda by remember { mutableStateOf("") }
    var borrarDiseno by remember { mutableStateOf(false) }
    val error = remember { ModoSeguro.ultimoError(lanzador) }
    BackHandler {}

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().margenesDeInicio(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Modo seguro", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
                Text(
                    "El inicio se cerró solo varias veces seguidas, así que abrió lo básico. " +
                        "Si cambiaste de tema o de diseño hace poco, restablécelo y vuelve al inicio normal.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (error != null) Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = alSalir) { Text("Volver al inicio normal") }
                    OutlinedButton(onClick = {
                        Temas.elegir(lanzador, Temas.PREDETERMINADO)
                        Temas.elegirPaquete(lanzador, null)
                        Toast.makeText(lanzador, "Tema de Camstyling puesto", Toast.LENGTH_SHORT).show()
                    }) { Text("Restablecer tema") }
                    OutlinedButton(onClick = { borrarDiseno = true }) { Text("Restablecer diseño") }
                    OutlinedButton(onClick = { lanzador.abrirAjustes() }) { Text("Camstyling") }
                }
                OutlinedTextField(
                    busqueda, { busqueda = it },
                    placeholder = { Text("Buscar apps") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                val ocultas = lanzador.escritorio.ocultas
                val apps = catalogo.apps.filter { it.clave !in ocultas && it.etiqueta.contains(busqueda.trim(), ignoreCase = true) }
                LazyColumn(Modifier.weight(1f)) {
                    items(apps, key = { it.clave }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { lanzador.abrir(app) }.padding(vertical = 6.dp),
                        ) {
                            Image(app.icono, contentDescription = null, modifier = Modifier.size(40.dp))
                            Text(app.etiqueta, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }

        if (borrarDiseno) {
            AlertDialog(
                onDismissRequest = { borrarDiseno = false },
                title = { Text("¿Restablecer el diseño?") },
                text = { Text("Se borran las páginas, el dock, las carpetas y los widgets del inicio, y vuelve a armarse como la primera vez. Las apps ocultas siguen ocultas.") },
                confirmButton = {
                    TextButton(onClick = {
                        borrarDiseno = false
                        lanzador.restablecerDiseno()
                        Toast.makeText(lanzador, "Diseño restablecido", Toast.LENGTH_SHORT).show()
                    }) { Text("Restablecer") }
                },
                dismissButton = { TextButton(onClick = { borrarDiseno = false }) { Text("Cancelar") } },
            )
        }
    }
}
