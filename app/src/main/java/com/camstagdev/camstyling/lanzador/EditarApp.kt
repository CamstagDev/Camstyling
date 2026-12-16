package com.camstagdev.camstyling.lanzador

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.camstagdev.camstyling.temas.PaqueteDeIconos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cambiar el ícono y el nombre de una sola app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoEditarApp(lanzador: Lanzador, app: AppDeInicio, alCerrar: () -> Unit) {
    val propios = remember { Personalizados(lanzador) }
    val alcance = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(app.etiqueta) }
    var eligiendoPaquete by remember { mutableStateOf(false) }

    fun listo(texto: String) {
        lanzador.catalogo.redibujar(app.clave)
        Toast.makeText(lanzador, texto, Toast.LENGTH_SHORT).show()
    }

    val imagen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) alcance.launch {
            val r = withContext(Dispatchers.IO) { runCatching { propios.ponerIcono(app.clave, uri) } }
            if (r.isSuccess) listo("Ícono cambiado") else Toast.makeText(lanzador, "No se pudo usar esa imagen", Toast.LENGTH_SHORT).show()
        }
    }

    if (eligiendoPaquete) {
        ElegirDePaquete(
            alElegir = { paquete, dibujo ->
                eligiendoPaquete = false
                alcance.launch {
                    val r = withContext(Dispatchers.IO) {
                        runCatching { propios.ponerIcono(app.clave, requireNotNull(paquete.dibujo(dibujo))) }
                    }
                    if (r.isSuccess) listo("Ícono cambiado")
                }
            },
            alCerrar = { eligiendoPaquete = false },
        )
        return
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Ícono y nombre") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(lanzador.catalogo.buscar(app.clave)?.icono ?: app.icono, contentDescription = null, modifier = Modifier.size(64.dp))
                }
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { propios.ponerNombre(app.clave, nombre); listo("Nombre cambiado") }) { Text("Guardar nombre") }
                    OutlinedButton(onClick = { propios.ponerNombre(app.clave, null); listo("Nombre original") }) { Text("Original") }
                }
                Text("Ícono", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { imagen.launch(arrayOf("image/*")) }) { Text("Una imagen") }
                    FilledTonalButton(onClick = { eligiendoPaquete = true }) { Text("De un paquete") }
                    OutlinedButton(onClick = { propios.quitarIcono(app.clave); listo("Ícono original") }) { Text("Original") }
                }
                Text(
                    "Solo cambia en el inicio de Camstyling. El ícono propio gana sobre el paquete de íconos del tema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Listo") } },
    )
}

/** Elegir un paquete de íconos instalado y uno de sus dibujos, con buscador. */
@Composable
internal fun ElegirDePaquete(alElegir: (PaqueteDeIconos, String) -> Unit, alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val instalados = remember { PaqueteDeIconos.instalados(contexto) }
    var elegido by remember { mutableStateOf<String?>(instalados.singleOrNull()?.first) }
    var busqueda by remember { mutableStateOf("") }

    val paquete by produceState<PaqueteDeIconos?>(null, elegido) {
        value = null
        value = elegido?.let { p -> withContext(Dispatchers.IO) { PaqueteDeIconos.cargar(contexto, p) } }
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Paquete de íconos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    instalados.isEmpty() -> Text("No hay paquetes de íconos instalados. Se instalan desde la tienda (los de Nova o ADW sirven).")
                    elegido == null -> instalados.forEach { (p, nombre) ->
                        Text(nombre, Modifier.fillMaxWidth().clickable { elegido = p }.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                    else -> {
                        OutlinedTextField(busqueda, { busqueda = it }, label = { Text("Buscar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val p = paquete
                        if (p == null) {
                            CircularProgressIndicator()
                        } else {
                            val nombres = p.nombres.filter { it.contains(busqueda.trim().replace(' ', '_'), ignoreCase = true) }
                            LazyVerticalGrid(GridCells.Fixed(4), Modifier.height(360.dp)) {
                                items(nombres, key = { it }) { n -> DibujoDePaquete(p, n) { alElegir(p, n) } }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
        dismissButton = if (elegido != null && instalados.size > 1) {
            { TextButton(onClick = { elegido = null; busqueda = "" }) { Text("Otro paquete") } }
        } else {
            null
        },
    )
}

@Composable
private fun DibujoDePaquete(paquete: PaqueteDeIconos, nombre: String, alTocar: () -> Unit) {
    val imagen by produceState<ImageBitmap?>(null, paquete, nombre) {
        value = withContext(Dispatchers.IO) { runCatching { paquete.dibujo(nombre)?.toBitmap(128, 128)?.asImageBitmap() }.getOrNull() }
    }
    Box(Modifier.padding(6.dp).size(56.dp).clickable(onClick = alTocar), contentAlignment = Alignment.Center) {
        imagen?.let { Image(it, contentDescription = nombre, modifier = Modifier.size(48.dp)) }
    }
}
