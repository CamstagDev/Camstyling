package com.camstagdev.camstyling.lanzador

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.UserManager
import android.view.GestureDetector
import android.view.MotionEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

/**
 * Los widgets del sistema dentro del inicio. El host solo escucha mientras
 * el inicio está a la vista (onStart/onStop), así los widgets no se
 * actualizan con la pantalla en otra app.
 */
class Widgets(contexto: Context) {

    private val app = contexto.applicationContext
    val gestor: AppWidgetManager = AppWidgetManager.getInstance(app)

    /** Lo que hacer al mantener presionado cada widget (quitarlo). */
    var alMantener: (Int) -> Unit = {}

    val host = object : AppWidgetHost(app, ID_HOST) {
        override fun onCreateView(contexto: Context, id: Int, info: AppWidgetProviderInfo?): AppWidgetHostView =
            VistaWidget(contexto) { alMantener(id) }
    }

    fun empezar() = runCatching { host.startListening() }
    fun terminar() = runCatching { host.stopListening() }

    fun info(id: Int): AppWidgetProviderInfo? = gestor.getAppWidgetInfo(id)

    fun borrar(id: Int) = runCatching { host.deleteAppWidgetId(id) }

    /** Cuántas filas de celdas pide el widget (de 1 a 4). */
    fun filas(info: AppWidgetProviderInfo): Int {
        val dp = info.minHeight / app.resources.displayMetrics.density
        return ceil((dp + 16) / 96f).toInt().coerceIn(1, 4)
    }

    /** Todos los widgets que ofrecen las apps de todos los perfiles, por app. */
    fun disponibles(): List<Opcion> {
        val pm = app.packageManager
        val usuarios = app.getSystemService(UserManager::class.java).userProfiles
        val tamano = (48 * app.resources.displayMetrics.density).toInt()
        return usuarios.flatMap { u -> runCatching { gestor.getInstalledProvidersForProfile(u) }.getOrDefault(emptyList()) }
            .mapNotNull { info ->
                runCatching {
                    val appNombre = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                    }.getOrDefault(info.provider.packageName)
                    val icono = info.loadIcon(app, app.resources.displayMetrics.densityDpi)?.toBitmap(tamano, tamano)?.asImageBitmap()
                    Opcion(info, appNombre, info.loadLabel(pm), icono)
                }.getOrNull()
            }
            .sortedWith(compareBy({ it.app.lowercase() }, { it.nombre.lowercase() }))
    }

    class Opcion(val info: AppWidgetProviderInfo, val app: String, val nombre: String, val icono: ImageBitmap?)

    companion object {
        const val ID_HOST = 1024
    }
}

/** La vista de un widget que avisa al mantenerla presionada (para quitarlo del inicio). */
private class VistaWidget(contexto: Context, private val alMantener: () -> Unit) : AppWidgetHostView(contexto) {

    private val detector = GestureDetector(contexto, object : GestureDetector.SimpleOnGestureListener() {
        override fun onLongPress(e: MotionEvent) = alMantener()
    })

    override fun onInterceptTouchEvent(evento: MotionEvent): Boolean {
        detector.onTouchEvent(evento)
        return false
    }
}

/** Elegir un widget para agregar al inicio. */
@Composable
fun SelectorDeWidget(widgets: Widgets, alElegir: (AppWidgetProviderInfo) -> Unit, alCerrar: () -> Unit) {
    var lista by remember { mutableStateOf<List<Widgets.Opcion>?>(null) }
    var busqueda by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { lista = withContext(Dispatchers.Default) { widgets.disponibles() } }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Agregar un widget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(busqueda, { busqueda = it }, label = { Text("Buscar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                val visibles = lista?.filter {
                    busqueda.isBlank() || it.app.contains(busqueda, true) || it.nombre.contains(busqueda, true)
                }
                if (visibles == null) {
                    CircularProgressIndicator()
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(visibles) { o ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { alElegir(o.info) }.padding(vertical = 8.dp),
                            ) {
                                o.icono?.let { Image(it, contentDescription = null, modifier = Modifier.size(40.dp)) }
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(o.nombre, style = MaterialTheme.typography.bodyLarge)
                                    Text(o.app, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

