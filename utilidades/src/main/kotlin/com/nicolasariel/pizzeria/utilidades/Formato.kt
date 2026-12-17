package com.nicolasariel.pizzeria.utilidades

/** Formatea un monto en pesos chilenos con separador de miles: 12990 -> "$12.990". */
fun formatearPesos(monto: Int): String {
    val negativo = monto < 0
    val digitos = kotlin.math.abs(monto).toString()
    val conPuntos = digitos.reversed().chunked(3).joinToString(".").reversed()
    return (if (negativo) "-$" else "$") + conPuntos
}

/** Fecha y hora cortas para el historial: `17/12 14:05`. */
fun formatearFechaHora(epochMs: Long, zona: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
    java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm")
        .format(java.time.Instant.ofEpochMilli(epochMs).atZone(zona))
