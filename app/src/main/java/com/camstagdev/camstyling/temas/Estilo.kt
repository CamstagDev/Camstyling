package com.camstagdev.camstyling.temas

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Typeface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.view.WindowCompat

/** El tema elegido, para cualquier pantalla que lo quiera leer directo. */
val LocalTema = staticCompositionLocalOf<Tema> { error("Falta TemaDeCamstyling") }

/**
 * Pone el tema elegido: los colores y la letra de Material para las
 * pantallas de siempre, y [LocalTema] para el inicio y el panel.
 */
@Composable
fun TemaDeCamstyling(contenido: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val tema = Temas.actual ?: remember { Temas.cargar(contexto) }
    val c = tema.colores
    val colores = remember(c) {
        // Con el vidrio, las tarjetas son translúcidas: en las pantallas de siempre (y en los diálogos) van opacas.
        fun opaco(color: androidx.compose.ui.graphics.Color) = color.compositeOver(c.fondo)
        darkColorScheme(
            primary = c.acento,
            onPrimary = c.sobreAcento,
            secondaryContainer = opaco(c.tarjetaAlta),
            onSecondaryContainer = c.texto,
            background = c.fondo,
            onBackground = c.texto,
            surface = c.fondo,
            onSurface = c.texto,
            surfaceContainer = opaco(c.tarjeta),
            surfaceContainerHigh = opaco(c.tarjetaAlta),
            surfaceContainerHighest = opaco(c.tarjetaAlta),
            onSurfaceVariant = c.textoSuave,
            error = c.error,
        )
    }
    val letra = remember(tema) { tipografia(tema) }
    // Las pantallas de Camstyling: íconos de la barra de estado oscuros si el fondo del tema es claro.
    val vista = LocalView.current
    val claro = c.fondo.luminance() > 0.5f
    LaunchedEffect(claro) {
        val ventana = (vista.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = claro
            isAppearanceLightNavigationBars = claro
        }
    }
    CompositionLocalProvider(LocalTema provides tema) {
        MaterialTheme(colorScheme = colores, typography = letra, content = contenido)
    }
}

/** La familia de letra del tema ("sans", "serif", "mono" o un archivo suyo). */
fun familia(tema: Tema): FontFamily = familiaDe(tema, tema.letra.familia)

/** La letra de los títulos del tema (letra.titulos, o la de siempre). */
fun familiaTitulos(tema: Tema): FontFamily = familiaDe(tema, tema.letra.familiaTitulos)

/** La letra de la hora del tema (letra.reloj, o la de siempre). */
fun familiaReloj(tema: Tema): FontFamily = familiaDe(tema, tema.letra.familiaReloj)

/** Una familia por su nombre ("sans", "serif", "mono") o un archivo del tema. */
fun familiaDe(tema: Tema, nombre: String): FontFamily = when (nombre) {
    "sans" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    else -> archivoDeLetra(tema, nombre)?.let { runCatching { FontFamily(Font(it)) }.getOrNull() } ?: FontFamily.SansSerif
}

/** Cómo se llama la letra del tema, para mostrarla; dice si el archivo no se pudo usar. */
fun nombreDeLetra(tema: Tema): String = nombreDeLetra(tema, tema.letra.familia)

fun nombreDeLetra(tema: Tema, nombre: String): String = when (nombre) {
    "sans" -> "Sans"
    "serif" -> "Serif"
    "mono" -> "Mono"
    else -> if (archivoDeLetra(tema, nombre) != null) nombre.substringAfterLast('/') else "$nombre (no se encontró o no se pudo leer: se usa Sans)"
}

/** El archivo de letra del tema, solo si existe y Android lo puede leer. */
private fun archivoDeLetra(tema: Tema, ruta: String) =
    tema.archivo(ruta)?.takeIf { runCatching { Typeface.createFromFile(it) }.isSuccess }

private fun tipografia(tema: Tema): Typography {
    val base = Typography()
    val f = familia(tema)
    val t = familiaTitulos(tema)
    val e = tema.letra.escala
    fun TextStyle.ajustar(familia: FontFamily = f) = copy(fontFamily = familia, fontSize = fontSize * e, lineHeight = lineHeight * e)
    return Typography(
        displayLarge = base.displayLarge.ajustar(t), displayMedium = base.displayMedium.ajustar(t), displaySmall = base.displaySmall.ajustar(t),
        headlineLarge = base.headlineLarge.ajustar(t), headlineMedium = base.headlineMedium.ajustar(t), headlineSmall = base.headlineSmall.ajustar(t),
        titleLarge = base.titleLarge.ajustar(t), titleMedium = base.titleMedium.ajustar(t), titleSmall = base.titleSmall.ajustar(t),
        bodyLarge = base.bodyLarge.ajustar(), bodyMedium = base.bodyMedium.ajustar(), bodySmall = base.bodySmall.ajustar(),
        labelLarge = base.labelLarge.ajustar(), labelMedium = base.labelMedium.ajustar(), labelSmall = base.labelSmall.ajustar(),
    )
}

/**
 * Una imagen del tema (o null si no hay o no se puede leer). Se lee achicada
 * para que su lado más largo no pase de [maximo] px: una imagen enorme no
 * gasta memoria de más.
 */
fun imagenDelTema(tema: Tema, ruta: String?, maximo: Int = 2048): ImageBitmap? = tema.archivo(ruta)?.let { f ->
    runCatching {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, medidas)
        var muestra = 1
        while (maxOf(medidas.outWidth, medidas.outHeight) / (muestra * 2) >= maximo) muestra *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = muestra })?.asImageBitmap()
    }.getOrNull()
}

/** Una imagen del tema que se lee una sola vez por tema y ruta. */
@Composable
fun rememberImagenDelTema(tema: Tema, ruta: String?, maximo: Int = 2048): ImageBitmap? =
    remember(tema.id, tema.carpeta, ruta, maximo) { imagenDelTema(tema, ruta, maximo) }

/** La forma con que se recortan los íconos de las apps, o null para dejarlos como vienen. */
fun formaDeIcono(forma: String?): Shape? = when (forma?.lowercase()) {
    "circulo" -> CircleShape
    "cuadrado" -> RectangleShape
    "redondeado" -> RoundedCornerShape(percent = 24)
    "gota" -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 12)
    else -> null
}

/** La letra del tema para las vistas de Android. */
fun tipoDeLetra(tema: Tema): Typeface = tipoDe(tema, tema.letra.familia)

/** La letra de la hora para el reloj del inicio (una vista de Android), con su grosor. */
fun tipoDeLetraReloj(tema: Tema): Typeface {
    val base = tipoDe(tema, tema.letra.familiaReloj)
    val peso = tema.letra.pesoReloj ?: return base
    return runCatching { Typeface.create(base, peso, false) }.getOrDefault(base)
}

private fun tipoDe(tema: Tema, nombre: String): Typeface = when (nombre) {
    "sans" -> Typeface.SANS_SERIF
    "serif" -> Typeface.SERIF
    "mono" -> Typeface.MONOSPACE
    else -> archivoDeLetra(tema, nombre)?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() } ?: Typeface.SANS_SERIF
}
