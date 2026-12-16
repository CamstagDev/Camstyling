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

/** Qué hace deslizar hacia abajo en el inicio. */
enum class GestoAbajo(val texto: String) {
    PANEL("Panel de Camstyling"),
    NOTIFICACIONES("Notificaciones del sistema"),
    NADA("Nada"),
}

/** Las páginas, el dock, las apps escondidas y los ajustes del inicio. */
data class Escritorio(
    val paginas: List<List<Elemento>>,
    val dock: List<String>,
    val ocultas: Set<String>,
    val columnas: Int,
    val conNombres: Boolean,
    val tamanoIcono: Int,
    val gestoAbajo: GestoAbajo,
    /** Si ya se armó el inicio la primera vez. */
    val armado: Boolean,
) {
    fun conPaginas(nuevas: List<List<Elemento>>) = copy(paginas = nuevas.ifEmpty { listOf(emptyList()) })

    /** Agrega a la última página (o a una nueva si está llena). */
    fun agregar(elemento: Elemento): Escritorio {
        val lista = paginas.toMutableList()
        val ultima = lista.lastOrNull().orEmpty()
        if (ultima.size >= columnas * FILAS_POR_PAGINA) lista += listOf(listOf(elemento))
        else lista[lista.lastIndex] = ultima + elemento
        return conPaginas(lista)
    }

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
        .put("columnas", columnas)
        .put("conNombres", conNombres)
        .put("tamanoIcono", tamanoIcono)
        .put("gestoAbajo", gestoAbajo.name)
        .put("armado", armado)

    companion object {
        /** Las páginas se llenan hasta aquí; después se pasa a la siguiente. */
        const val FILAS_POR_PAGINA = 5
        const val MAXIMO_DOCK = 5

        /** Pensado para el Motorola edge 50 y 60 (pantalla alta de 6,7"): 5 columnas. */
        val NUEVO = Escritorio(listOf(emptyList()), emptyList(), emptySet(), 5, true, 56, GestoAbajo.PANEL, false)

        fun deJson(j: JSONObject): Escritorio {
            val paginas = j.optJSONArray("paginas")?.let { ps ->
                (0 until ps.length()).map { i ->
                    val p = ps.getJSONArray(i)
                    (0 until p.length()).mapNotNull { runCatching { Elemento.deJson(p.getJSONObject(it)) }.getOrNull() }
                }
            }.orEmpty().ifEmpty { listOf(emptyList()) }
            fun lista(nombre: String) = j.optJSONArray(nombre)?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
            return Escritorio(
                paginas = paginas,
                dock = lista("dock"),
                ocultas = lista("ocultas").toSet(),
                columnas = j.optInt("columnas", 5).coerceIn(3, 7),
                conNombres = j.optBoolean("conNombres", true),
                tamanoIcono = j.optInt("tamanoIcono", 56).coerceIn(40, 72),
                gestoAbajo = runCatching { GestoAbajo.valueOf(j.optString("gestoAbajo")) }.getOrDefault(GestoAbajo.PANEL),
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
