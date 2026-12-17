package com.nicolasariel.pizzeria.datos.modelo

enum class CategoriaProducto(val etiqueta: String) {
    PIZZA("Pizza"),
    BEBIDA("Bebida"),
    INGREDIENTE("Ingrediente")
}

/**
 * Ciclo de vida de un pedido: `EN_PREPARACION → LISTO → EN_CAMINO → ENTREGADO`.
 * `CANCELADO` es un estado final alcanzable desde cualquier estado no final.
 */
enum class EstadoPedido(val etiqueta: String, val esFinal: Boolean = false) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo para despacho"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado", esFinal = true),
    CANCELADO("Cancelado", esFinal = true);

    /** Siguiente estado del flujo normal, o `null` si el pedido ya terminó. */
    fun siguiente(): EstadoPedido? = when (this) {
        EN_PREPARACION -> LISTO
        LISTO -> EN_CAMINO
        EN_CAMINO -> ENTREGADO
        ENTREGADO, CANCELADO -> null
    }
}

/** Cliente de la pizzería. El correo es su identificador único. */
data class Cliente(
    val nombre: String,
    val correo: String,
    val telefono: String,
    val direccion: String = "",
    /** Preferencias de compra (p. ej. "sin cebolla, masa delgada") para personalizar el servicio. */
    val preferencias: String = ""
)

data class Repartidor(
    val id: Int,
    val nombre: String,
    val telefono: String,
    val zona: String,
    val disponible: Boolean = true
)

data class Producto(
    val id: Int,
    val nombre: String,
    val categoria: CategoriaProducto,
    val precio: Int
)

/** Tamaño de una pizza; el precio base del producto es el de la pizza mediana. */
enum class TamanoPizza(val etiqueta: String, val factorPrecio: Double) {
    PERSONAL("Personal", 0.8),
    MEDIANA("Mediana", 1.0),
    FAMILIAR("Familiar", 1.4)
}

data class ItemPedido(
    val producto: Producto,
    val cantidad: Int,
    /** Solo aplica a pizzas; `null` para bebidas e ingredientes. */
    val tamano: TamanoPizza? = null
) {
    val precioUnitario: Int
        get() = if (tamano == null) producto.precio else Math.round(producto.precio * tamano.factorPrecio).toInt()
    val subtotal: Int get() = precioUnitario * cantidad
}

data class Pedido(
    val id: Int,
    val cliente: Cliente,
    val items: List<ItemPedido>,
    val direccion: String,
    val estado: EstadoPedido = EstadoPedido.EN_PREPARACION,
    val repartidor: Repartidor? = null,
    /** Preferencias de entrega (p. ej. "tocar el timbre", "dejar en conserjería"). */
    val preferenciasEntrega: String = "",
    /** Instante de creación (milisegundos desde epoch). */
    val creadoEn: Long = 0L,
    /** Instante comprometido de entrega (milisegundos desde epoch), o `null` si no se fijó. */
    val entregaEstimada: Long? = null
) {
    val total: Int get() = items.sumOf { it.subtotal }

    /** Texto breve de los productos, p. ej. `2x Pizza Pepperoni + 1x Queso extra`. */
    val resumenProductos: String get() = items.joinToString(" + ") { "${it.cantidad}x ${it.producto.nombre}" }

    /** Tamaño de la primera pizza del pedido, si la hay. */
    val tamano: TamanoPizza? get() = items.firstNotNullOfOrNull { it.tamano }

    /** Minutos que faltan para la entrega comprometida (negativo si ya se pasó), o `null` si no hay. */
    fun minutosRestantes(ahora: Long): Long? = entregaEstimada?.let { Math.floorDiv(it - ahora, MS_POR_MINUTO) }

    /** Un pedido está atrasado si no terminó y superó su hora de entrega comprometida. */
    fun atrasado(ahora: Long): Boolean =
        !estado.esFinal && entregaEstimada != null && ahora > entregaEstimada

    companion object {
        const val MS_POR_MINUTO = 60_000L
    }
}

/** Evento de cambio de un pedido. `anterior` es `null` cuando el pedido acaba de crearse. */
data class CambioPedido(
    val pedido: Pedido,
    val anterior: EstadoPedido?
)

data class Resumen(
    val totalClientes: Int,
    val pedidosActivos: Int,
    val pedidosEntregados: Int,
    val pedidosCancelados: Int,
    val repartidoresDisponibles: Int,
    val ingresos: Int,
    val ultimoCliente: String?,
    val ultimaSincronizacion: String?
)

// ---------------------------------------------------------------- autenticación (EFT, Paso 1)

enum class Rol(val etiqueta: String) {
    /** Personal autorizado de la pizzería: gestiona pedidos, clientes y repartidores. */
    PERSONAL("Personal"),
    /** Cliente: solo consulta sus propios pedidos, historial y promociones. */
    CLIENTE("Cliente")
}

/** Usuario autenticado. Nunca contiene la contraseña (ni su hash). */
data class Usuario(
    val correo: String,
    val nombre: String,
    val rol: Rol
)

// ---------------------------------------------------------------- historial de actividades (EFT, Paso 3)

enum class TipoEvento(val etiqueta: String) {
    PEDIDO_CREADO("Pedido creado"),
    PEDIDO_ESTADO("Cambio de estado"),
    PEDIDO_EDITADO("Pedido editado"),
    PEDIDO_ELIMINADO("Pedido eliminado"),
    REPARTIDOR_ASIGNADO("Repartidor asignado"),
    CLIENTE("Cliente"),
    NOTA("Nota"),
    NOTIFICACION("Notificación"),
    SESION("Sesión")
}

/**
 * Registro de una actividad del sistema (quién hizo qué y cuándo). Las [TipoEvento.NOTA]
 * las crea el personal y se pueden editar o eliminar; el resto es automático e inmutable.
 */
data class EventoHistorial(
    val id: Int,
    val tipo: TipoEvento,
    val descripcion: String,
    val fecha: Long,
    val autor: String,
    val pedidoId: Int? = null,
    val clienteCorreo: String? = null
) {
    val editable: Boolean get() = tipo == TipoEvento.NOTA
}

// ---------------------------------------------------------------- notificaciones (EFT, Paso 4)

enum class TipoAviso(val etiqueta: String) {
    EN_CAMINO("Pedido en camino"),
    ENTREGADO("Pedido entregado"),
    PROXIMA_ENTREGA("Entrega próxima"),
    ATRASO("Pedido atrasado"),
    RECORDATORIO("Recordatorio"),
    PROMOCION("Promoción")
}

/**
 * Aviso automático generado por una regla del sistema. [destinatario] es el correo del cliente,
 * [DESTINO_PERSONAL] para el personal o [DESTINO_TODOS] para todos los clientes (promociones).
 */
data class Aviso(
    val id: Int,
    val tipo: TipoAviso,
    val titulo: String,
    val texto: String,
    val fecha: Long,
    val destinatario: String,
    val pedidoId: Int? = null
) {
    companion object {
        const val DESTINO_PERSONAL = "@personal"
        const val DESTINO_TODOS = "@clientes"
    }
}

/** Promoción vigente para un día o rango de fechas (los `Ranges` de S1 aplicados a promociones). */
data class Promocion(
    val id: String,
    val titulo: String,
    val detalle: String
)

/** Fotografía inmutable de todos los datos; la UI la observa y se recompone sola ante cualquier cambio. */
data class Instantanea(
    val clientes: List<Cliente> = emptyList(),
    val productos: List<Producto> = emptyList(),
    val repartidores: List<Repartidor> = emptyList(),
    val pedidos: List<Pedido> = emptyList(),
    val historial: List<EventoHistorial> = emptyList(),
    val avisos: List<Aviso> = emptyList(),
    val ultimaSincronizacion: String? = null
)

/** Indicadores de la pantalla principal, calculados a partir de una [Instantanea]. */
fun Instantanea.resumen(): Resumen = Resumen(
    totalClientes = clientes.size,
    pedidosActivos = pedidos.count { !it.estado.esFinal },
    pedidosEntregados = pedidos.count { it.estado == EstadoPedido.ENTREGADO },
    pedidosCancelados = pedidos.count { it.estado == EstadoPedido.CANCELADO },
    repartidoresDisponibles = repartidores.count { it.disponible },
    ingresos = pedidos.filter { it.estado != EstadoPedido.CANCELADO }.sumOf { it.total },
    ultimoCliente = clientes.lastOrNull()?.nombre,
    ultimaSincronizacion = ultimaSincronizacion
)
