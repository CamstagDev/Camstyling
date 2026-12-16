package com.camstagdev.camstyling.ui

import androidx.compose.runtime.Composable
import com.camstagdev.camstyling.temas.TemaDeCamstyling

/** Los colores y la letra salen del tema elegido (módulo Temas). */
@Composable
fun TemaCamstyling(contenido: @Composable () -> Unit) = TemaDeCamstyling(contenido)
