package com.nicolasariel.pizzeria.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RojoPizzeria = Color(0xFFB71C1C)
private val AmarilloQueso = Color(0xFFF9A825)

private val EsquemaClaro = lightColorScheme(
    primary = RojoPizzeria,
    onPrimary = Color.White,
    secondary = AmarilloQueso,
    onSecondary = Color.Black
)

private val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF690005),
    secondary = AmarilloQueso,
    onSecondary = Color.Black
)

/** Tema Material 3 de la pizzería, con esquema claro y oscuro según el sistema. */
@Composable
fun PizzeriaTema(
    oscuro: Boolean = isSystemInDarkTheme(),
    contenido: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (oscuro) EsquemaOscuro else EsquemaClaro,
        content = contenido
    )
}
