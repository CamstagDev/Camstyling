package com.camstagdev.camstyling.temas

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Un tema de Camstyling, leído de su `tema.json` (ver docs/temas.md).
 * Todo tiene un valor por defecto: un tema puede traer solo lo que cambia.
 * [carpeta] es donde están sus archivos (letras, imágenes); null para el
 * tema que viene con la app.
 */
data class Tema(
    val id: String,
    val nombre: String,
    val autor: String,
    val descripcion: String,
    val colores: Colores,
    val formas: Formas,
    val letra: Letra,
    val panel: AjustesPanel,
    val inicio: AjustesInicio,
    val iconos: Iconos,
    val carpeta: File?,
) {
    /** Un archivo del tema, por su ruta dentro del tema ("imagenes/fondo.png"). Nunca sale de su carpeta. */
    fun archivo(ruta: String?): File? {
        val base = carpeta ?: return null
        if (ruta.isNullOrBlank()) return null
        val f = File(base, ruta).canonicalFile
        return f.takeIf { it.path.startsWith(base.canonicalPath + File.separator) && it.isFile }
    }

    companion object {
        /** La versión del formato que entiende esta app. Un tema con un formato mayor igual se intenta leer. */
        const val FORMATO = 1

        fun deJson(texto: String, carpeta: File?): Tema {
            // El Bloc de notas de Windows guarda con BOM al principio: JSONObject no lo acepta.
            val j = JSONObject(texto.removePrefix("\uFEFF"))
            val base = Colores()
            return Tema(
                id = j.getString("id").filter { it.isLetterOrDigit() || it == '-' || it == '_' }.ifEmpty { error("El tema no tiene id") },
                nombre = j.optString("nombre", j.getString("id")),
                autor = j.optString("autor"),
                descripcion = j.optString("descripcion"),
                colores = j.optJSONObject("colores")?.let { Colores.deJson(it, base) } ?: base,
                formas = j.optJSONObject("formas")?.let(Formas::deJson) ?: Formas(),
                letra = Letra.de(j.opt("letra")),
                panel = j.optJSONObject("panel")?.let(AjustesPanel::deJson) ?: AjustesPanel(),
                inicio = j.optJSONObject("inicio")?.let(AjustesInicio::deJson) ?: AjustesInicio(),
                iconos = j.optJSONObject("iconos")?.let(Iconos::deJson) ?: Iconos(),
                carpeta = carpeta,
            )
        }
    }
}

/** Los colores. En el JSON van como "#RRGGBB" o "#AARRGGBB". */
data class Colores(
    val acento: Color = Color(0xFF2EC4A6),
    val sobreAcento: Color = Color(0xFF0D0E13),
    val fondo: Color = Color(0xFF0D0E13),
    val texto: Color = Color(0xFFE6E7EC),
    val textoSuave: Color = Color(0xFF9EA2B0),
    val tarjeta: Color = Color(0xFF181A22),
    val tarjetaAlta: Color = Color(0xFF1F222C),
    val error: Color = Color(0xFFFF6B6B),
    val fondoPanel: Color = Color(0xF00D0E13),
    val encendido: Color = Color(0xFF2EC4A6),
    val sobreEncendido: Color = Color(0xFF0D0E13),
    val apagado: Color = Color(0xFF262935),
    val sobreApagado: Color = Color(0xFFE6E7EC),
    val textoInicio: Color = Color.White,
    val dock: Color = Color(0x24FFFFFF),
    val cajon: Color = Color(0xF2101114),
    /** El punto de notificación de los íconos y su número. */
    val punto: Color = Color(0xFFFF5A5F),
    val sobrePunto: Color = Color.White,
    /** El fondo del ícono de las carpetas y el de una carpeta abierta. */
    val carpeta: Color = Color(0x40FFFFFF),
    val carpetaAbierta: Color = Color(0xFF181A22),
) {
    companion object {
        fun deJson(j: JSONObject, b: Colores) = Colores(
            acento = j.color("acento", b.acento),
            sobreAcento = j.color("sobreAcento", b.sobreAcento),
            fondo = j.color("fondo", b.fondo),
            texto = j.color("texto", b.texto),
            textoSuave = j.color("textoSuave", b.textoSuave),
            tarjeta = j.color("tarjeta", b.tarjeta),
            tarjetaAlta = j.color("tarjetaAlta", b.tarjetaAlta),
            error = j.color("error", b.error),
            fondoPanel = j.color("fondoPanel", b.fondoPanel),
            encendido = j.color("encendido", j.color("acento", b.encendido)),
            sobreEncendido = j.color("sobreEncendido", b.sobreEncendido),
            apagado = j.color("apagado", b.apagado),
            sobreApagado = j.color("sobreApagado", b.sobreApagado),
            textoInicio = j.color("textoInicio", b.textoInicio),
            dock = j.color("dock", b.dock),
            cajon = j.color("cajon", b.cajon),
            punto = j.color("punto", b.punto),
            sobrePunto = j.color("sobrePunto", b.sobrePunto),
            carpeta = j.color("carpeta", b.carpeta),
            carpetaAbierta = j.color("carpetaAbierta", j.color("tarjeta", b.carpetaAbierta)),
        )
    }
}

/** Redondeo de las esquinas, en dp (0 = cuadrado). */
data class Formas(
    val panel: Int = 28,
    val tarjeta: Int = 22,
    val interruptor: Int = 20,
    val barra: Int = 16,
    val dock: Int = 28,
    /** Las esquinas del ícono de las carpetas, en porcentaje del lado (0 = cuadrado, 50 = círculo). */
    val carpeta: Int = 33,
) {
    companion object {
        fun deJson(j: JSONObject) = Formas(
            panel = j.optInt("panel", 28).coerceIn(0, 60),
            tarjeta = j.optInt("tarjeta", 22).coerceIn(0, 60),
            interruptor = j.optInt("interruptor", 20).coerceIn(0, 60),
            barra = j.optInt("barra", 16).coerceIn(0, 60),
            dock = j.optInt("dock", 28).coerceIn(0, 60),
            carpeta = j.optInt("carpeta", 33).coerceIn(0, 50),
        )
    }
}

/**
 * "sans", "serif", "mono" o un archivo .ttf/.otf del tema ("letras/mia.ttf").
 * [familia] ya viene normalizada: los nombres conocidos en minúsculas.
 */
data class Letra(val familia: String = "sans", val escala: Float = 1f) {
    companion object {
        fun deJson(j: JSONObject) = Letra(
            normalizar(j.optString("familia", j.optString("fuente", "sans"))),
            j.optDouble("escala", 1.0).toFloat().coerceIn(0.7f, 1.5f),
        )

        /** "letra" puede ser un objeto ({"familia": "serif"}) o solo el nombre ("serif"). */
        fun de(valor: Any?): Letra = when (valor) {
            is JSONObject -> deJson(valor)
            is String -> Letra(normalizar(valor))
            else -> Letra()
        }

        /** Acepta los nombres de siempre ("sans-serif", "monospace", "Serif "...). Un archivo queda como está. */
        fun normalizar(texto: String): String {
            val t = texto.trim()
            return when (t.lowercase().replace(" ", "").replace("_", "-")) {
                "", "sans", "sans-serif", "sansserif", "normal", "default", "predeterminada" -> "sans"
                "serif", "serifa", "con-serifa" -> "serif"
                "mono", "monospace", "monoespaciada" -> "mono"
                else -> t
            }
        }
    }
}

/** Estilos de cada pieza del panel. */
enum class EstiloBrillo { GRUESO, BARRA, MINIMO }
enum class EstiloBateria { BARRA, ANILLO, TEXTO }

/** Qué muestra el panel, en qué orden y cómo. */
data class AjustesPanel(
    val piezas: List<String> = listOf("encabezado", "brillo", "interruptores", "multimedia", "encurso", "bateria", "perfiles", "volumen", "notificaciones"),
    val interruptores: List<String> = listOf(
        "wifi", "bluetooth", "datos", "linterna", "nomolestar", "sonido", "rotacion", "ubicacion",
        "nfc", "ahorro", "compartir", "transmitir", "atenuar", "perfil", "captura", "oscuro",
    ),
    val columnas: Int = 4,
    /** Filas de botones por página; los demás van en las páginas siguientes (deslizar a los lados). */
    val filas: Int = 2,
    val estiloBrillo: EstiloBrillo = EstiloBrillo.GRUESO,
    val estiloBateria: EstiloBateria = EstiloBateria.BARRA,
    val nombresInterruptores: Boolean = true,
    /** Imagen de fondo del panel, dentro del tema. */
    val imagenFondo: String? = null,
    /** Desenfoque de lo que queda detrás del panel, en dp (0 = sin desenfoque). Android 12 o más. */
    val desenfoque: Int = 0,
    /** El panel mini: la parada a media pantalla, como en Android. */
    val mini: AjustesMini = AjustesMini(),
    /** Una imagen de adorno arriba del panel (la pieza "adorno"). */
    val adorno: String? = null,
    /** Alto del adorno, en dp. */
    val altoAdorno: Int = 72,
    /** Imágenes propias para los botones, por id: {"wifi": "imagenes/wifi.png"}. */
    val iconosInterruptores: Map<String, String> = emptyMap(),
) {
    companion object {
        fun deJson(j: JSONObject): AjustesPanel {
            val b = AjustesPanel()
            return AjustesPanel(
                piezas = j.optJSONArray("piezas")?.textos() ?: b.piezas,
                interruptores = j.optJSONArray("interruptores")?.textos() ?: b.interruptores,
                columnas = j.optInt("columnas", b.columnas).coerceIn(2, 6),
                filas = j.optInt("filas", b.filas).coerceIn(1, 6),
                estiloBrillo = j.enumeracion("estiloBrillo", b.estiloBrillo),
                estiloBateria = j.enumeracion("estiloBateria", b.estiloBateria),
                nombresInterruptores = j.optBoolean("nombresInterruptores", true),
                imagenFondo = j.textoONulo("imagenFondo"),
                desenfoque = j.optInt("desenfoque", 0).coerceIn(0, 80),
                mini = when (val m = j.opt("mini")) {
                    is JSONObject -> AjustesMini.deJson(m)
                    false -> AjustesMini(activo = false)
                    else -> b.mini
                },
                adorno = j.textoONulo("adorno"),
                altoAdorno = j.optInt("altoAdorno", 72).coerceIn(24, 240),
                iconosInterruptores = j.optJSONObject("iconosInterruptores")?.let { o ->
                    o.keys().asSequence().mapNotNull { k -> o.textoONulo(k)?.let { k.trim().lowercase() to it } }.toMap()
                } ?: emptyMap(),
            )
        }
    }
}

/**
 * El panel mini: lo que se ve al bajar el panel solo hasta la mitad.
 * [interruptores] son los botones de su fila (hasta 6), [brillo] si lleva la
 * barra de brillo, [enCurso] si muestra lo que suena y lo que está pasando
 * en otras apps (un viaje, una descarga), y [notificaciones] cuántas
 * muestra debajo (0 = ninguna).
 */
data class AjustesMini(
    val activo: Boolean = true,
    val interruptores: List<String> = listOf("wifi", "bluetooth", "linterna", "nomolestar", "sonido", "rotacion"),
    val brillo: Boolean = true,
    val enCurso: Boolean = true,
    val notificaciones: Int = 3,
) {
    companion object {
        const val MAXIMO = 6

        fun deJson(j: JSONObject): AjustesMini {
            val b = AjustesMini()
            return AjustesMini(
                activo = j.optBoolean("activo", true),
                interruptores = j.optJSONArray("interruptores")?.textos()?.take(MAXIMO) ?: b.interruptores,
                brillo = j.optBoolean("brillo", true),
                enCurso = j.optBoolean("enCurso", true),
                notificaciones = j.optInt("notificaciones", b.notificaciones).coerceIn(0, 6),
            )
        }
    }
}

/** Dónde va la calcomanía respecto del reloj. */
enum class LadoCalcomania { ARRIBA, ABAJO, IZQUIERDA, DERECHA }

/**
 * Detalles del inicio que el tema puede cambiar. Las imágenes son rutas
 * dentro del tema ("imagenes/dock.png") o null.
 */
data class AjustesInicio(
    val tamanoReloj: Int = 64,
    val sombraTexto: Boolean = true,
    /** Una imagen junto al reloj. */
    val calcomania: String? = null,
    /** Lado más largo de la calcomanía, en dp. */
    val tamanoCalcomania: Int = 96,
    val ladoCalcomania: LadoCalcomania = LadoCalcomania.ARRIBA,
    /** Imagen de fondo del dock (va encima del color "dock"). */
    val fondoDock: String? = null,
    /** Imagen de fondo del cajón de apps (va encima del color "cajon"). */
    val fondoCajon: String? = null,
    /** Fondo de pantalla que trae el tema: en Temas se pone con un botón. */
    val fondoPantalla: String? = null,
) {
    companion object {
        fun deJson(j: JSONObject) = AjustesInicio(
            tamanoReloj = j.optInt("tamanoReloj", 64).coerceIn(24, 120),
            sombraTexto = j.optBoolean("sombraTexto", true),
            calcomania = j.textoONulo("calcomania"),
            tamanoCalcomania = j.optInt("tamanoCalcomania", 96).coerceIn(32, 240),
            ladoCalcomania = j.enumeracion("ladoCalcomania", LadoCalcomania.ARRIBA),
            fondoDock = j.textoONulo("fondoDock"),
            fondoCajon = j.textoONulo("fondoCajon"),
            fondoPantalla = j.textoONulo("fondoPantalla"),
        )
    }
}

/**
 * Íconos: [paquete] es un paquete de íconos instalado (los de Nova/ADW, con
 * appfilter.xml); [forma] recorta todos los íconos ("circulo", "cuadrado",
 * "redondeado", "gota") o null para dejarlos como vienen.
 */
data class Iconos(
    val paquete: String? = null,
    val forma: String? = null,
    /** Imagen de fondo del ícono de las carpetas (va encima del color "carpeta"). */
    val fondoCarpeta: String? = null,
) {
    companion object {
        fun deJson(j: JSONObject) = Iconos(j.textoONulo("paquete"), j.textoONulo("forma"), j.textoONulo("fondoCarpeta"))
    }
}

internal fun JSONObject.textoONulo(nombre: String): String? =
    if (!has(nombre) || isNull(nombre)) null else optString(nombre).takeIf { it.isNotBlank() }

private fun JSONArray.textos(): List<String> = (0 until length()).map { getString(it).trim().lowercase() }

private inline fun <reified T : Enum<T>> JSONObject.enumeracion(nombre: String, porDefecto: T): T =
    textoONulo(nombre)?.let { v -> enumValues<T>().firstOrNull { it.name.equals(v, ignoreCase = true) } } ?: porDefecto

/** "#RRGGBB" o "#AARRGGBB". Si está mal escrito, el color por defecto. */
private fun JSONObject.color(nombre: String, porDefecto: Color): Color {
    val t = textoONulo(nombre)?.removePrefix("#") ?: return porDefecto
    val v = t.toLongOrNull(16) ?: return porDefecto
    return when (t.length) {
        6 -> Color(0xFF000000L or v)
        8 -> Color(v)
        else -> porDefecto
    }
}
