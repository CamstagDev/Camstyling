package com.camstagdev.camstyling.lanzador

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** Lo que puede haber en una página del inicio. */
sealed interface Elemento {
    data class App(val clave: String) : Elemento
    data class Carpeta(val nombre: String, val claves: List<String>) : Elemento
    /** Un widget del sistema: ocupa todo el ancho y [filas] alto de celdas. */
    data class Widget(val id: Int, val filas: Int) : Elemento

    fun aJson(): JSONObject = when (this) {
        is App -> JSONObject().put("t", "app").put("k", clave)
        is Carpeta -> JSONObject().put("t", "carpeta").put("n", nombre).put("k", JSONArray(claves))
        is Widget -> JSONObject().put("t", "widget").put("id", id).put("filas", filas)
    }

    companion object {
        fun deJson(j: JSONObject): Elemento? = when (j.optString("t")) {
            "app" -> App(j.getString("k"))
            "carpeta" -> Carpeta(j.optString("n", "Carpeta"), j.getJSONArray("k").let { a -> (0 until a.length()).map { a.getString(it) } })
            "widget" -> Widget(j.getInt("id"), j.optInt("filas", 2).coerceIn(1, 6))
            else -> null
        }
    }
}

/** Lo que puede hacer un gesto en el inicio. */
enum class Accion(val texto: String) {
    PANEL("Panel de Camstyling"),
    CAJON("Cajón de apps"),
    BUSCAR("Buscar apps"),
    NOTIFICACIONES("Notificaciones del sistema"),
    AJUSTES_RAPIDOS("Ajustes rápidos del sistema"),
    BLOQUEAR("Bloquear la pantalla"),
    NADA("Nada"),
}

/** Cómo se ordena el cajón. */
enum class OrdenCajon(val texto: String) { NOMBRE("Por nombre"), USO("Las más usadas primero") }

/**
 * Las páginas, el dock, las apps escondidas y todos los ajustes del inicio.
 * La cuadrícula de cada página es de [columnas] x [filas] celdas: una app o
 * una carpeta ocupa una celda; un widget, todo el ancho y sus filas.
 */
data class Escritorio(
    val paginas: List<List<Elemento>>,
    val dock: List<String>,
    val ocultas: Set<String>,
    // Cuadrícula
    val columnas: Int = 5,
    val filas: Int = 6,
    val columnasCajon: Int = 5,
    val tamanoDock: Int = 5,
    // Íconos y nombres
    val tamanoIcono: Int = 56,
    val tamanoLetra: Int = 12,
    val nombresInicio: Boolean = true,
    val nombresCajon: Boolean = true,
    /** Puntos de notificación en los íconos (necesita el acceso a notificaciones). */
    val puntos: Boolean = false,
    /** Con el número adentro, o solo el punto. */
    val numeroEnPunto: Boolean = true,
    // Diseño
    val margen: Int = 4,
    val mostrarReloj: Boolean = true,
    val mostrarIndicador: Boolean = true,
    val ocultarBarraEstado: Boolean = false,
    val fondoDock: Boolean = true,
    /** Con el inicio bloqueado no se puede mover, quitar ni agregar nada (sí abrir). */
    val bloqueado: Boolean = false,
    // Gestos
    val gestoAbajo: Accion = Accion.PANEL,
    val gestoArriba: Accion = Accion.CAJON,
    val dobleToque: Accion = Accion.BLOQUEAR,
    // Cajón
    val ordenCajon: OrdenCajon = OrdenCajon.NOMBRE,
    val tecladoCajon: Boolean = false,
    // Búsqueda (todo sin internet)
    val calculadora: Boolean = true,
    val buscarAjustes: Boolean = true,
    /** Necesita el permiso de contactos. */
    val buscarContactos: Boolean = false,
    // De un vistazo (arriba del inicio)
    val vistazo: Boolean = false,
    /** El próximo evento del calendario (necesita el permiso de calendario). */
    val vistazoCalendario: Boolean = false,
    /** Si ya se armó el inicio la primera vez. */
    val armado: Boolean = false,
) {
    /** Compatibilidad con el nombre de antes. */
    val conNombres: Boolean get() = nombresInicio

    val celdasPorPagina: Int get() = columnas * filas

    /** Cuántas celdas ocupa un elemento. */
    fun celdas(e: Elemento): Int = if (e is Elemento.Widget) e.filas.coerceAtMost(filas) * columnas else 1

    fun ocupadas(pagina: List<Elemento>): Int = pagina.sumOf { celdas(it) }

    fun conPaginas(nuevas: List<List<Elemento>>) = copy(paginas = nuevas.ifEmpty { listOf(emptyList()) })

    /** Agrega a la última página con lugar (o a una nueva si están llenas). */
    fun agregar(elemento: Elemento): Escritorio {
        val lista = paginas.toMutableList()
        val ultima = lista.lastOrNull().orEmpty()
        if (ocupadas(ultima) + celdas(elemento) > celdasPorPagina && ultima.isNotEmpty()) lista += listOf(listOf(elemento))
        else lista[lista.lastIndex] = ultima + elemento
        return conPaginas(lista)
    }

    fun nuevaPagina(): Escritorio = conPaginas(paginas + listOf(emptyList()))

    /** Quita una página (sus apps vuelven al cajón; sus widgets se pierden). */
    fun sinPagina(pagina: Int): Escritorio = conPaginas(paginas.filterIndexed { i, _ -> i != pagina })

    fun quitar(pagina: Int, indice: Int): Escritorio =
        conPaginas(paginas.mapIndexed { i, p -> if (i == pagina) p.filterIndexed { j, _ -> j != indice } else p })

    fun reemplazar(pagina: Int, indice: Int, nuevo: Elemento): Escritorio =
        conPaginas(paginas.mapIndexed { i, p -> if (i == pagina) p.mapIndexed { j, e -> if (j == indice) nuevo else e } else p })

    /** Mueve un elemento un lugar (-1 antes, +1 después) dentro de su página. */
    fun mover(pagina: Int, indice: Int, paso: Int): Escritorio {
        val p = paginas[pagina].toMutableList()
        val destino = (indice + paso).coerceIn(0, p.lastIndex)
        if (destino == indice) return this
        val e = p.removeAt(indice)
        p.add(destino, e)
        return conPaginas(paginas.mapIndexed { i, vieja -> if (i == pagina) p else vieja })
    }

    /** Lo pasa a otra página (la crea si es la siguiente a la última). */
    fun aPagina(pagina: Int, indice: Int, destino: Int): Escritorio {
        val e = paginas[pagina][indice]
        val sin = paginas.mapIndexed { i, p -> if (i == pagina) p.filterIndexed { j, _ -> j != indice } else p }.toMutableList()
        if (destino > sin.lastIndex) sin += listOf(listOf(e)) else sin[destino] = sin[destino] + e
        return conPaginas(sin.filterIndexed { i, p -> p.isNotEmpty() || i == 0 })
    }

    /** Saca una app de todas partes (por ejemplo, al desinstalarla). */
    fun sinApp(clave: String): Escritorio = conPaginas(
        paginas.map { p ->
            p.mapNotNull { e ->
                when (e) {
                    is Elemento.App -> e.takeIf { it.clave != clave }
                    is Elemento.Carpeta -> e.copy(claves = e.claves - clave).takeIf { it.claves.isNotEmpty() }
                    is Elemento.Widget -> e
                }
            }
        },
    ).copy(dock = dock - clave)

    fun aJson(): JSONObject = JSONObject()
        .put("paginas", JSONArray(paginas.map { p -> JSONArray(p.map { it.aJson() }) }))
        .put("dock", JSONArray(dock))
        .put("ocultas", JSONArray(ocultas.toList()))
        .put("columnas", columnas).put("filas", filas).put("columnasCajon", columnasCajon).put("tamanoDock", tamanoDock)
        .put("tamanoIcono", tamanoIcono).put("tamanoLetra", tamanoLetra)
        .put("conNombres", nombresInicio).put("nombresCajon", nombresCajon)
        .put("puntos", puntos).put("numeroEnPunto", numeroEnPunto)
        .put("margen", margen).put("mostrarReloj", mostrarReloj).put("mostrarIndicador", mostrarIndicador)
        .put("ocultarBarraEstado", ocultarBarraEstado).put("fondoDock", fondoDock).put("bloqueado", bloqueado)
        .put("gestoAbajo", gestoAbajo.name).put("gestoArriba", gestoArriba.name).put("dobleToque", dobleToque.name)
        .put("ordenCajon", ordenCajon.name).put("tecladoCajon", tecladoCajon)
        .put("calculadora", calculadora).put("buscarAjustes", buscarAjustes).put("buscarContactos", buscarContactos)
        .put("vistazo", vistazo).put("vistazoCalendario", vistazoCalendario)
        .put("armado", armado)

    companion object {
        const val MAXIMO_DOCK = 7

        /** Pensado para el Motorola edge 50 y 60 (pantalla alta de 6,7"): 5 x 6. */
        val NUEVO = Escritorio(listOf(emptyList()), emptyList(), emptySet())

        fun deJson(j: JSONObject): Escritorio {
            val paginas = j.optJSONArray("paginas")?.let { ps ->
                (0 until ps.length()).map { i ->
                    val p = ps.getJSONArray(i)
                    (0 until p.length()).mapNotNull { runCatching { Elemento.deJson(p.getJSONObject(it)) }.getOrNull() }
                }
            }.orEmpty().ifEmpty { listOf(emptyList()) }
            fun lista(nombre: String) = j.optJSONArray(nombre)?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
            fun accion(nombre: String, porDefecto: Accion) =
                runCatching { Accion.valueOf(j.optString(nombre)) }.getOrDefault(porDefecto)
            val b = NUEVO
            val columnas = j.optInt("columnas", b.columnas).coerceIn(3, 8)
            return Escritorio(
                paginas = paginas,
                dock = lista("dock"),
                ocultas = lista("ocultas").toSet(),
                columnas = columnas,
                filas = j.optInt("filas", b.filas).coerceIn(3, 9),
                columnasCajon = j.optInt("columnasCajon", columnas).coerceIn(3, 8),
                tamanoDock = j.optInt("tamanoDock", b.tamanoDock).coerceIn(3, MAXIMO_DOCK),
                tamanoIcono = j.optInt("tamanoIcono", b.tamanoIcono).coerceIn(36, 80),
                tamanoLetra = j.optInt("tamanoLetra", b.tamanoLetra).coerceIn(9, 16),
                nombresInicio = j.optBoolean("conNombres", true),
                nombresCajon = j.optBoolean("nombresCajon", true),
                puntos = j.optBoolean("puntos", false),
                numeroEnPunto = j.optBoolean("numeroEnPunto", true),
                margen = j.optInt("margen", b.margen).coerceIn(0, 32),
                mostrarReloj = j.optBoolean("mostrarReloj", true),
                mostrarIndicador = j.optBoolean("mostrarIndicador", true),
                ocultarBarraEstado = j.optBoolean("ocultarBarraEstado", false),
                fondoDock = j.optBoolean("fondoDock", true),
                bloqueado = j.optBoolean("bloqueado", false),
                gestoAbajo = accion("gestoAbajo", b.gestoAbajo),
                gestoArriba = accion("gestoArriba", b.gestoArriba),
                dobleToque = accion("dobleToque", b.dobleToque),
                ordenCajon = runCatching { OrdenCajon.valueOf(j.optString("ordenCajon")) }.getOrDefault(OrdenCajon.NOMBRE),
                tecladoCajon = j.optBoolean("tecladoCajon", false),
                calculadora = j.optBoolean("calculadora", true),
                buscarAjustes = j.optBoolean("buscarAjustes", true),
                buscarContactos = j.optBoolean("buscarContactos", false),
                vistazo = j.optBoolean("vistazo", false),
                vistazoCalendario = j.optBoolean("vistazoCalendario", false),
                armado = j.optBoolean("armado", false),
            )
        }
    }
}

/** Guarda el escritorio en SharedPreferences ("lanzador"), que también va al respaldo. */
class AlmacenEscritorio(contexto: Context) {

    private val prefs = contexto.applicationContext.getSharedPreferences("lanzador", Context.MODE_PRIVATE)

    fun leer(): Escritorio = prefs.getString(CLAVE, null)
        ?.let { runCatching { Escritorio.deJson(JSONObject(it)) }.getOrNull() }
        ?: Escritorio.NUEVO

    fun guardar(e: Escritorio) = prefs.edit { putString(CLAVE, e.aJson().toString()) }

    private companion object {
        const val CLAVE = "escritorio"
    }
}
