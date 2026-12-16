package com.camstagdev.camstyling.temas

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Un paquete de íconos de los que usan Nova, ADW y la mayoría de launchers:
 * una app con un appfilter.xml que dice qué dibujo va para cada app.
 */
class PaqueteDeIconos private constructor(
    val paquete: String,
    private val recursos: Resources,
    private val dibujos: Map<String, String>,
) {
    /** El ícono para esa app, o null si el paquete no trae uno. */
    @SuppressLint("DiscouragedApi", "UseCompatLoadingForDrawables")
    fun icono(componente: ComponentName): Drawable? {
        val nombre = dibujos[componente.flattenToString()] ?: dibujos[componente.packageName] ?: return null
        val id = recursos.getIdentifier(nombre, "drawable", paquete).takeIf { it != 0 } ?: return null
        return runCatching { recursos.getDrawable(id, null) }.getOrNull()
    }

    /** Los nombres de todos los dibujos del paquete, sin repetir, para elegir uno a mano. */
    val nombres: List<String> by lazy { dibujos.values.distinct().sorted() }

    /** Un dibujo del paquete por su nombre. */
    @SuppressLint("DiscouragedApi", "UseCompatLoadingForDrawables")
    fun dibujo(nombre: String): Drawable? {
        val id = recursos.getIdentifier(nombre, "drawable", paquete).takeIf { it != 0 } ?: return null
        return runCatching { recursos.getDrawable(id, null) }.getOrNull()
    }

    companion object {
        private val ACCIONES = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.gau.go.launcherex.theme")

        /** Los paquetes de íconos instalados: paquete -> nombre. */
        fun instalados(contexto: Context): List<Pair<String, String>> {
            val pm = contexto.packageManager
            return ACCIONES.flatMap { accion -> pm.queryIntentActivities(Intent(accion), 0) }
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }

        @SuppressLint("DiscouragedApi")
        fun cargar(contexto: Context, paquete: String): PaqueteDeIconos? = runCatching {
            val recursos = contexto.packageManager.getResourcesForApplication(paquete)
            val dibujos = HashMap<String, String>()

            fun leer(xml: XmlPullParser) {
                while (xml.next() != XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType != XmlPullParser.START_TAG || xml.name != "item") continue
                    val comp = xml.getAttributeValue(null, "component") ?: continue
                    val dibujo = xml.getAttributeValue(null, "drawable") ?: continue
                    // "ComponentInfo{paquete/clase}"
                    val dentro = comp.substringAfter("{", "").substringBefore("}", "")
                    if (dentro.isEmpty()) continue
                    val nombre = ComponentName.unflattenFromString(dentro)?.flattenToString() ?: dentro
                    dibujos.putIfAbsent(nombre, dibujo)
                    dibujos.putIfAbsent(nombre.substringBefore("/"), dibujo)
                }
            }

            val id = recursos.getIdentifier("appfilter", "xml", paquete)
            if (id != 0) {
                leer(recursos.getXml(id))
            } else {
                recursos.assets.open("appfilter.xml").use { entrada ->
                    val xml = XmlPullParserFactory.newInstance().newPullParser()
                    xml.setInput(entrada, null)
                    leer(xml)
                }
            }
            PaqueteDeIconos(paquete, recursos, dibujos)
        }.getOrNull()
    }
}
