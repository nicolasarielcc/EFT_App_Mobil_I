package com.nicolasariel.pizzeria.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/**
 * Hora actual que se refresca cada [cadaMs] mientras la pantalla está visible. Sirve para que las
 * cuentas regresivas ("Llega en 7 min") avancen solas, sin recargar datos ni gastar batería de más.
 */
@Composable
fun rememberAhora(cadaMs: Long = 15_000L, reloj: () -> Long = System::currentTimeMillis): State<Long> =
    produceState(initialValue = reloj()) {
        while (true) {
            delay(cadaMs)
            value = reloj()
        }
    }
