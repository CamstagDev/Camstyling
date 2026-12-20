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
    val reloj: AjustesReloj,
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
                reloj = j.optJSONObject("reloj")?.let(AjustesReloj::deJson) ?: AjustesReloj(),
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
    /**
     * Fondo de los íconos de apps del tema cuando no hay imagen `iconos.fondoIcono`: una figura de este
     * color detrás de cada uno. null (lo normal) = sin fondo, los íconos se ven como vienen.
     */
    val fondoIcono: Color? = null,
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
            fondoIcono = j.colorONulo("fondoIcono"),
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
 * [titulos] y [reloj] son otras familias para los títulos y para la hora
 * (null = la misma [familia]); [pesoReloj] es el grosor de la hora, de 100
 * (finísima) a 900 (negrita), o null para el de siempre.
 */
data class Letra(
    val familia: String = "sans",
    val escala: Float = 1f,
    val titulos: String? = null,
    val reloj: String? = null,
    val pesoReloj: Int? = null,
) {
    /** La familia de los títulos y la de la hora, ya resueltas. */
    val familiaTitulos: String get() = titulos ?: familia
    val familiaReloj: String get() = reloj ?: familia

    companion object {
        fun deJson(j: JSONObject) = Letra(
            familia = normalizar(j.optString("familia", j.optString("fuente", "sans"))),
            escala = j.optDouble("escala", 1.0).toFloat().coerceIn(0.7f, 1.5f),
            titulos = j.textoONulo("titulos")?.let(::normalizar),
            reloj = j.textoONulo("reloj")?.let(::normalizar),
            pesoReloj = if (j.has("pesoReloj") && !j.isNull("pesoReloj")) (j.optInt("pesoReloj", 400) / 100 * 100).coerceIn(100, 900) else null,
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

/** Cómo entra el panel al bajarlo. */
enum class AnimacionPanel { DESLIZAR, DESVANECER, ESCALA, REBOTE }

/** Qué hacen los botones del panel al tocarlos. */
enum class AnimacionBotones { NINGUNA, ENCOGER, REBOTE, BRILLO }

/** Las imágenes de un botón del panel: prendido y apagado (si falta una, se usa la otra). */
data class ImagenesBoton(val encendido: String?, val apagado: String?) {
    fun para(prendido: Boolean?): String? = if (prendido == true) encendido ?: apagado else apagado ?: encendido
}

/**
 * Íconos de estado del panel. [bateria]: "baja" (hasta 20 %), "media"
 * (hasta 60 %), "alta" y "cargando". [wifi] y [datos]: una imagen por
 * nivel de señal, de 0 (nada) a 4 (llena).
 */
data class IconosEstado(
    val bateria: Map<String, String> = emptyMap(),
    val wifi: List<String?> = emptyList(),
    val datos: List<String?> = emptyList(),
) {
    fun deBateria(nivel: Int, cargando: Boolean): String? =
        (if (cargando) bateria["cargando"] else null) ?: bateria[
            when {
                nivel <= 20 -> "baja"
                nivel <= 60 -> "media"
                else -> "alta"
            },
        ]

    /** La imagen del nivel [nivel] (0 a 4); si falta, la del nivel más cercano que haya. */
    fun deSenal(lista: List<String?>, nivel: Int): String? {
        if (lista.none { it != null }) return null
        val n = nivel.coerceIn(0, 4)
        return (0..4).sortedBy { kotlin.math.abs(it - n) * 2 + if (it > n) 1 else 0 }.firstNotNullOfOrNull { lista.getOrNull(it) }
    }

    companion object {
        fun deJson(j: JSONObject): IconosEstado {
            fun niveles(v: Any?): List<String?> = when (v) {
                is JSONArray -> (0 until minOf(v.length(), 5)).map { i -> v.optString(i).takeIf { it.isNotBlank() && !v.isNull(i) } }
                is JSONObject -> (0..4).map { v.textoONulo(it.toString()) }
                else -> emptyList()
            }
            return IconosEstado(
                bateria = j.optJSONObject("bateria")?.let { o ->
                    listOf("baja", "media", "alta", "cargando").mapNotNull { k -> o.textoONulo(k)?.let { k to it } }.toMap()
                } ?: emptyMap(),
                wifi = niveles(j.opt("wifi")),
                datos = niveles(j.opt("datos")),
            )
        }
    }
}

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
    /**
     * Imágenes propias para los botones, por id: {"wifi": "imagenes/wifi.png"}
     * o, distintas prendido y apagado, {"wifi": {"encendido": ..., "apagado": ...}}.
     */
    val iconosInterruptores: Map<String, ImagenesBoton> = emptyMap(),
    val animacion: AnimacionPanel = AnimacionPanel.DESLIZAR,
    /** Alto de los botones del panel, en dp (los del mini son un poco más bajos). */
    val altoBotones: Int = 40,
    val animacionBotones: AnimacionBotones = AnimacionBotones.NINGUNA,
    val iconosEstado: IconosEstado = IconosEstado(),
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
                    o.keys().asSequence().mapNotNull { k ->
                        val imagenes = when (val v = o.opt(k)) {
                            is JSONObject -> ImagenesBoton(v.textoONulo("encendido"), v.textoONulo("apagado"))
                            else -> o.textoONulo(k)?.let { ImagenesBoton(it, it) }
                        }
                        imagenes?.takeIf { it.encendido != null || it.apagado != null }?.let { k.trim().lowercase() to it }
                    }.toMap()
                } ?: emptyMap(),
                animacion = j.enumeracion("animacion", b.animacion),
                altoBotones = j.optInt("altoBotones", b.altoBotones).coerceIn(32, 72),
                animacionBotones = j.enumeracion("animacionBotones", b.animacionBotones),
                iconosEstado = j.optJSONObject("iconosEstado")?.let(IconosEstado::deJson) ?: IconosEstado(),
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
    /** Fondos que cambian solos en la mañana, la tarde y la noche. */
    val fondosPorHora: FondosPorHora = FondosPorHora(),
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
            fondosPorHora = j.optJSONObject("fondosPorHora")?.let(FondosPorHora::deJson) ?: FondosPorHora(),
        )
    }
}

/** Las tres partes del día de los fondos por hora, en orden. */
enum class ParteDelDia(val clave: String, val nombre: String, val desdePorDefecto: Int) {
    MANANA("manana", "Mañana", 6 * 60),
    TARDE("tarde", "Tarde", 13 * 60),
    NOCHE("noche", "Noche", 19 * 60),
}

/**
 * Una parte del día: desde qué minuto del día empieza (0 a 1439), su imagen
 * dentro del tema y, si su fondo lo pide, otro color para la hora y los
 * nombres del inicio (por ejemplo, claro sobre el fondo de la noche).
 */
data class FranjaDeFondo(val desde: Int, val imagen: String?, val colorTexto: Color? = null)

/**
 * Fondos por hora: el tema pone solo una imagen en la mañana, otra en la
 * tarde y otra en la noche; cada parte dura hasta que empieza la siguiente.
 * [pantalla] es "inicio", "bloqueo" o "las_dos".
 */
data class FondosPorHora(
    val activo: Boolean = false,
    val pantalla: String = "las_dos",
    val franjas: Map<ParteDelDia, FranjaDeFondo> = ParteDelDia.entries.associateWith { FranjaDeFondo(it.desdePorDefecto, null) },
) {
    /** Si de verdad hay algo que poner. */
    val enUso: Boolean get() = activo && franjas.values.any { it.imagen != null }

    /** Las partes ordenadas por la hora en que empiezan. */
    private val ordenadas get() = franjas.entries.sortedBy { it.value.desde }

    /** La parte del día del minuto [minuto]: la última que ya empezó (antes de la primera, la de la noche anterior). */
    fun parteDe(minuto: Int): ParteDelDia = ordenadas.lastOrNull { it.value.desde <= minuto }?.key ?: ordenadas.last().key

    /** Cuántos minutos faltan para que empiece la próxima parte (1 a 1440). */
    fun minutosHastaElCambio(minuto: Int): Int {
        val proxima = ordenadas.firstOrNull { it.value.desde > minuto }?.value?.desde ?: (ordenadas.first().value.desde + 24 * 60)
        return (proxima - minuto).coerceIn(1, 24 * 60)
    }

    companion object {
        /** "07:30" o un número de minutos. */
        fun minutoDe(v: Any?, porDefecto: Int): Int {
            val minuto = when (v) {
                is Number -> v.toInt()
                is String -> {
                    val partes = v.trim().split(':')
                    val h = partes.getOrNull(0)?.toIntOrNull() ?: return porDefecto
                    h * 60 + (partes.getOrNull(1)?.toIntOrNull() ?: 0)
                }
                else -> porDefecto
            }
            return minuto.coerceIn(0, 24 * 60 - 1)
        }

        fun textoDe(minuto: Int) = "%02d:%02d".format(minuto / 60, minuto % 60)

        fun deJson(j: JSONObject) = FondosPorHora(
            activo = j.optBoolean("activo", true),
            pantalla = j.textoONulo("pantalla")?.lowercase() ?: "las_dos",
            franjas = ParteDelDia.entries.associateWith { p ->
                val o = j.optJSONObject(p.clave)
                FranjaDeFondo(minutoDe(o?.opt("desde"), p.desdePorDefecto), o?.textoONulo("imagen"), o?.colorONulo("colorTexto"))
            },
        )
    }
}

/**
 * La hora y la fecha, en el inicio y en el panel. Los formatos son los de
 * Android ("h:mm", "EEEE d 'de' MMMM"); los colores, null para los de
 * siempre ("textoInicio" en el inicio, "texto" y "textoSuave" en el panel).
 */
data class AjustesReloj(
    val formatoHora: String = "h:mm",
    val formatoHora24: String = "H:mm",
    val formatoFecha: String = "EEEE d 'de' MMMM",
    val mayusculas: Boolean = false,
    val mostrarFecha: Boolean = true,
    val tamanoFecha: Int = 16,
    val color: Color? = null,
    val colorFecha: Color? = null,
    /** Tamaño de la hora en el panel, en sp. */
    val tamanoPanel: Int = 36,
    /** Si el panel usa también los colores [color] y [colorFecha]. */
    val coloresEnPanel: Boolean = false,
) {
    companion object {
        fun deJson(j: JSONObject): AjustesReloj {
            val b = AjustesReloj()
            return AjustesReloj(
                formatoHora = j.textoONulo("formatoHora") ?: b.formatoHora,
                formatoHora24 = j.textoONulo("formatoHora24") ?: j.textoONulo("formatoHora")?.replace('h', 'H') ?: b.formatoHora24,
                formatoFecha = j.textoONulo("formatoFecha") ?: b.formatoFecha,
                mayusculas = j.optBoolean("mayusculas", false),
                mostrarFecha = j.optBoolean("mostrarFecha", true),
                tamanoFecha = j.optInt("tamanoFecha", 16).coerceIn(10, 40),
                color = j.colorONulo("color"),
                colorFecha = j.colorONulo("colorFecha"),
                tamanoPanel = j.optInt("tamanoPanel", 36).coerceIn(16, 72),
                coloresEnPanel = j.optBoolean("coloresEnPanel", false),
            )
        }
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
    /** Un ícono propio por app: {"com.whatsapp": "iconos/whatsapp.png"} (o por actividad, "paquete/clase"). */
    val apps: Map<String, String> = emptyMap(),
    /**
     * Imagen que va detrás de cada ícono de [apps] (los íconos van entonces sin fondo, recortados).
     * Con el efecto vidrio no se usa: en su lugar va un fondo de vidrio esmerilado.
     */
    val fondoIcono: String? = null,
) {
    companion object {
        fun deJson(j: JSONObject) = Iconos(
            j.textoONulo("paquete"), j.textoONulo("forma"), j.textoONulo("fondoCarpeta"),
            fondoIcono = j.textoONulo("fondoIcono"),
            apps = j.optJSONObject("apps")?.let { o -> o.keys().asSequence().mapNotNull { k -> o.textoONulo(k)?.let { k.trim() to it } }.toMap() } ?: emptyMap(),
        )
    }
}

internal fun JSONObject.textoONulo(nombre: String): String? =
    if (!has(nombre) || isNull(nombre)) null else optString(nombre).takeIf { it.isNotBlank() }

private fun JSONArray.textos(): List<String> = (0 until length()).map { getString(it).trim().lowercase() }

private inline fun <reified T : Enum<T>> JSONObject.enumeracion(nombre: String, porDefecto: T): T =
    textoONulo(nombre)?.let { v -> enumValues<T>().firstOrNull { it.name.equals(v, ignoreCase = true) } } ?: porDefecto

/** "#RRGGBB" o "#AARRGGBB". Si está mal escrito, el color por defecto. */
private fun JSONObject.color(nombre: String, porDefecto: Color): Color = colorONulo(nombre) ?: porDefecto

private fun JSONObject.colorONulo(nombre: String): Color? {
    val t = textoONulo(nombre)?.removePrefix("#") ?: return null
    val v = t.toLongOrNull(16) ?: return null
    return when (t.length) {
        6 -> Color(0xFF000000L or v)
        8 -> Color(v)
        else -> null
    }
}
