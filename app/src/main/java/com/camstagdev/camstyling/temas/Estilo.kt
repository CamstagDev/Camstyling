package com.camstagdev.camstyling.temas

import android.graphics.BitmapFactory
import android.graphics.Typeface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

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
        darkColorScheme(
            primary = c.acento,
            onPrimary = c.sobreAcento,
            secondaryContainer = c.tarjetaAlta,
            onSecondaryContainer = c.texto,
            background = c.fondo,
            onBackground = c.texto,
            surface = c.fondo,
            onSurface = c.texto,
            surfaceContainer = c.tarjeta,
            surfaceContainerHigh = c.tarjetaAlta,
            surfaceContainerHighest = c.tarjetaAlta,
            onSurfaceVariant = c.textoSuave,
            error = c.error,
        )
    }
    val letra = remember(tema) { tipografia(tema) }
    CompositionLocalProvider(LocalTema provides tema) {
        MaterialTheme(colorScheme = colores, typography = letra, content = contenido)
    }
}

/** La familia de letra del tema ("sans", "serif", "mono" o un archivo suyo). */
fun familia(tema: Tema): FontFamily = when (tema.letra.familia) {
    "sans" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    else -> archivoDeLetra(tema)?.let { runCatching { FontFamily(Font(it)) }.getOrNull() } ?: FontFamily.SansSerif
}

/** Cómo se llama la letra del tema, para mostrarla; dice si el archivo no se pudo usar. */
fun nombreDeLetra(tema: Tema): String = when (val f = tema.letra.familia) {
    "sans" -> "Sans"
    "serif" -> "Serif"
    "mono" -> "Mono"
    else -> if (archivoDeLetra(tema) != null) f.substringAfterLast('/') else "$f (no se encontró o no se pudo leer: se usa Sans)"
}

/** El archivo de letra del tema, solo si existe y Android lo puede leer. */
private fun archivoDeLetra(tema: Tema) =
    tema.archivo(tema.letra.familia)?.takeIf { runCatching { Typeface.createFromFile(it) }.isSuccess }

private fun tipografia(tema: Tema): Typography {
    val base = Typography()
    val f = familia(tema)
    val e = tema.letra.escala
    fun TextStyle.ajustar() = copy(fontFamily = f, fontSize = fontSize * e, lineHeight = lineHeight * e)
    return Typography(
        displayLarge = base.displayLarge.ajustar(), displayMedium = base.displayMedium.ajustar(), displaySmall = base.displaySmall.ajustar(),
        headlineLarge = base.headlineLarge.ajustar(), headlineMedium = base.headlineMedium.ajustar(), headlineSmall = base.headlineSmall.ajustar(),
        titleLarge = base.titleLarge.ajustar(), titleMedium = base.titleMedium.ajustar(), titleSmall = base.titleSmall.ajustar(),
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

/** La letra del tema para las vistas de Android (el reloj del inicio). */
fun tipoDeLetra(tema: Tema): Typeface = when (tema.letra.familia) {
    "sans" -> Typeface.SANS_SERIF
    "serif" -> Typeface.SERIF
    "mono" -> Typeface.MONOSPACE
    else -> archivoDeLetra(tema)?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() } ?: Typeface.SANS_SERIF
}
