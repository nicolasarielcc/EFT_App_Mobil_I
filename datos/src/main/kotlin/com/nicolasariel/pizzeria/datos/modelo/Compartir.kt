package com.nicolasariel.pizzeria.datos.modelo

import com.nicolasariel.pizzeria.utilidades.formatearPesos

/** Enlace profundo (`pizzeria://pedido/{id}`) con el que se abre un pedido desde fuera de la app. */
object EnlacePedido {
    const val ESQUEMA = "pizzeria"
    const val HOST = "pedido"

    private val REGEX = Regex("^$ESQUEMA://$HOST/(\\d+)/?$")

    fun construir(idPedido: Int): String = "$ESQUEMA://$HOST/$idPedido"

    /** Extrae el id de un enlace válido, o `null` si el texto no corresponde a un pedido. */
    fun extraerId(enlace: String?): Int? =
        enlace?.let { REGEX.matchEntire(it.trim())?.groupValues?.get(1)?.toIntOrNull() }
}

/** Asunto del mensaje al compartir un pedido (correo o mensaje de texto). */
fun Pedido.asuntoCompartir(): String = "Pedido #$id - Pizzería"

/** Cuerpo de texto plano para compartir un pedido con otra aplicación. */
fun Pedido.textoCompartir(): String = buildString {
    appendLine("Pedido #$id - ${estado.etiqueta}")
    appendLine("Cliente: ${cliente.nombre} (${cliente.correo})")
    items.forEach {
        val tamano = it.tamano?.let { t -> " (${t.etiqueta})" }.orEmpty()
        appendLine("- ${it.cantidad} × ${it.producto.nombre}$tamano = ${formatearPesos(it.subtotal)}")
    }
    appendLine("Entrega: $direccion")
    if (preferenciasEntrega.isNotBlank()) appendLine("Preferencias de entrega: $preferenciasEntrega")
    repartidor?.let { appendLine("Repartidor: ${it.nombre}") }
    appendLine("Total: ${formatearPesos(total)}")
    append("Detalle: ${EnlacePedido.construir(id)}")
}

/** Exportación de pedidos a CSV (separador `;`, valores entre comillas escapadas). */
object PedidosCsv {
    val ENCABEZADO = listOf("id", "cliente", "correo", "productos", "estado", "total", "direccion", "repartidor")

    fun generar(pedidos: List<Pedido>): String = buildString {
        appendLine(ENCABEZADO.joinToString(";"))
        pedidos.forEach { p ->
            val fila = listOf(
                p.id.toString(),
                p.cliente.nombre,
                p.cliente.correo,
                p.items.joinToString(" + ") { "${it.cantidad}x ${it.producto.nombre}" },
                p.estado.etiqueta,
                p.total.toString(),
                p.direccion,
                p.repartidor?.nombre ?: ""
            )
            appendLine(fila.joinToString(";") { campo(it) })
        }
    }

    private fun campo(valor: String): String = "\"" + valor.replace("\"", "\"\"") + "\""
}
