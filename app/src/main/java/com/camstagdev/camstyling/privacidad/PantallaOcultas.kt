@file:OptIn(ExperimentalMaterial3Api::class)

package com.camstagdev.camstyling.privacidad

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.camstagdev.camstyling.lanzador.AlmacenEscritorio
import com.camstagdev.camstyling.lanzador.AppDeInicio
import com.camstagdev.camstyling.lanzador.Catalogo
import com.camstagdev.camstyling.ui.Explicacion
import com.camstagdev.camstyling.ui.Tarjeta
import com.camstagdev.camstyling.ui.Titulo
import kotlinx.coroutines.delay

private enum class Etapa { CREAR, DESBLOQUEAR, ABIERTA, CAMBIAR }

/**
 * Las apps ocultas: no salen en el inicio, el cajón ni la búsqueda. Solo
 * aquí, con contraseña, se ven, se abren y se ocultan o se muestran. Se
 * vuelve a cerrar al salir de la pantalla o de la app.
 */
@Composable
fun PantallaOcultas(vecesAlFrente: Int, alVolver: () -> Unit) {
    val contexto = LocalContext.current
    var etapa by remember { mutableStateOf(if (Contrasena.existe(contexto)) Etapa.DESBLOQUEAR else Etapa.CREAR) }
    // Al volver de otra app (o de abrir una oculta), se cierra otra vez.
    var abiertaEn by remember { mutableIntStateOf(-1) }
    LaunchedEffect(vecesAlFrente) {
        if (etapa == Etapa.ABIERTA && abiertaEn != vecesAlFrente) etapa = Etapa.DESBLOQUEAR
    }

    // Que no salga en capturas ni en la vista de apps recientes.
    val vista = LocalView.current
    DisposableEffect(Unit) {
        val ventana = (vista.context as? Activity)?.window
        ventana?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { ventana?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Apps ocultas") },
                navigationIcon = { IconButton(onClick = alVolver) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver") } },
                actions = {
                    if (etapa == Etapa.ABIERTA) {
                        IconButton(onClick = { etapa = Etapa.DESBLOQUEAR }) { Icon(Icons.Outlined.Lock, contentDescription = "Cerrar") }
                    }
                },
            )
        },
    ) { margen ->
        Contenedor(margen) {
            when (etapa) {
                Etapa.CREAR -> NuevaContrasena(
                    titulo = "Crea una contraseña",
                    explicacion = "Para ocultar apps primero hace falta una contraseña: se pide cada vez que entras aquí. " +
                        "Guárdala bien: si la olvidas, se puede borrar, pero todas las apps ocultas vuelven a verse.",
                    alListo = { Contrasena.crear(contexto, it); abiertaEn = vecesAlFrente; etapa = Etapa.ABIERTA },
                    alCancelar = null,
                )
                Etapa.CAMBIAR -> NuevaContrasena(
                    titulo = "Contraseña nueva",
                    explicacion = "Reemplaza a la de ahora.",
                    alListo = { Contrasena.crear(contexto, it); etapa = Etapa.ABIERTA },
                    alCancelar = { etapa = Etapa.ABIERTA },
                )
                Etapa.DESBLOQUEAR -> Desbloquear(
                    alAbrir = { abiertaEn = vecesAlFrente; etapa = Etapa.ABIERTA },
                    alOlvidar = {
                        val almacen = AlmacenEscritorio(contexto)
                        almacen.guardar(almacen.leer().copy(ocultas = emptySet()))
                        Contrasena.borrar(contexto)
                        etapa = Etapa.CREAR
                    },
                )
                Etapa.ABIERTA -> ListaDeApps(alCambiarContrasena = { etapa = Etapa.CAMBIAR })
            }
        }
    }
}

@Composable
private fun Contenedor(margen: PaddingValues, contenido: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Column(
        Modifier.padding(margen).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { contenido() }
}

@Composable
private fun CampoContrasena(valor: String, etiqueta: String, alCambiar: (String) -> Unit, alEnviar: () -> Unit) {
    OutlinedTextField(
        valor, alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { alEnviar() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NuevaContrasena(titulo: String, explicacion: String, alListo: (String) -> Unit, alCancelar: (() -> Unit)?) {
    var primera by remember { mutableStateOf("") }
    var segunda by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    fun listo() {
        error = when {
            primera.length < Contrasena.MINIMO -> "Usa al menos ${Contrasena.MINIMO} caracteres."
            primera != segunda -> "Las dos no son iguales."
            else -> null
        }
        if (error == null) alListo(primera)
    }
    Text(titulo, style = MaterialTheme.typography.titleLarge)
    Explicacion(explicacion)
    CampoContrasena(primera, "Contraseña", { primera = it; error = null }, ::listo)
    CampoContrasena(segunda, "Otra vez", { segunda = it; error = null }, ::listo)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = ::listo) { Text("Guardar") }
        if (alCancelar != null) OutlinedButton(onClick = alCancelar) { Text("Cancelar") }
    }
}

@Composable
private fun Desbloquear(alAbrir: () -> Unit, alOlvidar: () -> Unit) {
    val contexto = LocalContext.current
    var texto by remember { mutableStateOf("") }
    var fallos by remember { mutableIntStateOf(0) }
    var esperar by remember { mutableIntStateOf(0) }
    var olvidando by remember { mutableStateOf(false) }

    // Después de 5 fallos, 30 segundos de espera.
    LaunchedEffect(esperar) {
        if (esperar > 0) { delay(1000); esperar-- }
    }

    fun probar() {
        if (esperar > 0 || texto.isEmpty()) return
        if (Contrasena.comprobar(contexto, texto)) {
            alAbrir()
        } else {
            fallos++
            texto = ""
            if (fallos % 5 == 0) esperar = 30
        }
    }

    Text("Escribe la contraseña", style = MaterialTheme.typography.titleLarge)
    CampoContrasena(texto, "Contraseña", { texto = it }, ::probar)
    when {
        esperar > 0 -> Text("Demasiados intentos. Espera $esperar s.", color = MaterialTheme.colorScheme.error)
        fallos > 0 -> Text("No es esa.", color = MaterialTheme.colorScheme.error)
    }
    FilledTonalButton(onClick = ::probar, enabled = esperar == 0) { Text("Abrir") }
    TextButton(onClick = { olvidando = true }) { Text("Olvidé la contraseña") }

    if (olvidando) {
        AlertDialog(
            onDismissRequest = { olvidando = false },
            title = { Text("¿Borrar la contraseña?") },
            text = { Text("No se puede recuperar. Se borra y todas las apps ocultas vuelven a verse en el inicio y el cajón. Después puedes crear otra.") },
            confirmButton = { TextButton(onClick = { olvidando = false; alOlvidar() }) { Text("Borrar y mostrar todo") } },
            dismissButton = { TextButton(onClick = { olvidando = false }) { Text("Cancelar") } },
        )
    }
}

/** Todas las apps: arriba las ocultas (se pueden abrir desde aquí), abajo las demás para ocultarlas. */
@Composable
private fun ListaDeApps(alCambiarContrasena: () -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val catalogo = remember { Catalogo(contexto, alcance) }
    DisposableEffect(Unit) {
        catalogo.empezar()
        onDispose { catalogo.terminar() }
    }
    val almacen = remember { AlmacenEscritorio(contexto) }
    var ocultas by remember { mutableStateOf(almacen.leer().ocultas) }
    var busqueda by remember { mutableStateOf("") }

    fun cambiar(clave: String, ocultar: Boolean) {
        val e = almacen.leer()
        val nuevas = if (ocultar) e.ocultas + clave else e.ocultas - clave
        almacen.guardar(e.copy(ocultas = nuevas))
        ocultas = nuevas
    }

    val apps = catalogo.apps.filter { it.paquete != contexto.packageName && (busqueda.isBlank() || it.etiqueta.contains(busqueda, ignoreCase = true)) }
    val (escondidas, visibles) = apps.partition { it.clave in ocultas }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Explicacion("Las ocultas no salen en el inicio, el dock, las carpetas, el cajón ni la búsqueda. Toca una oculta para abrirla.")
        }
        item {
            OutlinedTextField(busqueda, { busqueda = it }, label = { Text("Buscar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        if (!catalogo.cargado) item { CircularProgressIndicator() }
        item { Titulo("Ocultas (${escondidas.size})") }
        if (escondidas.isEmpty() && catalogo.cargado) item { Explicacion("Todavía no ocultaste ninguna.") }
        items(escondidas, key = { "o" + it.clave }) { app ->
            FilaApp(app, oculta = true, alAbrir = { catalogo.abrir(app) }, alCambiar = { cambiar(app.clave, it) })
        }
        item { Titulo("Las demás") }
        items(visibles, key = { "v" + it.clave }) { app ->
            FilaApp(app, oculta = false, alAbrir = null, alCambiar = { cambiar(app.clave, it) })
        }
        item {
            Tarjeta {
                Explicacion("La contraseña se pide cada vez que entras. Si la olvidas, se puede borrar, pero las ocultas vuelven a verse.")
                OutlinedButton(onClick = alCambiarContrasena) { Text("Cambiar la contraseña") }
            }
        }
    }
}

@Composable
private fun FilaApp(app: AppDeInicio, oculta: Boolean, alAbrir: (() -> Unit)?, alCambiar: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().let { m -> if (alAbrir != null) m.clickable(onClick = alAbrir) else m }.padding(vertical = 4.dp),
    ) {
        Image(app.icono, contentDescription = null, modifier = Modifier.size(40.dp))
        Text(app.etiqueta, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = oculta, onCheckedChange = alCambiar)
    }
}

