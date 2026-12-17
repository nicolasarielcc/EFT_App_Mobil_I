package com.nicolasariel.pizzeria.utilidades

/**
 * Regla del Broadcast Receiver de conectividad: se sincroniza solo en la **transición**
 * de "sin Wi-Fi" a "con Wi-Fi", para no repetir la alerta con cada cambio de red.
 */
fun debeSincronizar(wifiAntes: Boolean, wifiAhora: Boolean): Boolean = !wifiAntes && wifiAhora
