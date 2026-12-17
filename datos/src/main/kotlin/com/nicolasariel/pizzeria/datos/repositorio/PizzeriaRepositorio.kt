package com.nicolasariel.pizzeria.datos.repositorio

import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.CambioPedido
import com.nicolasariel.pizzeria.datos.modelo.CategoriaProducto
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.EventoHistorial
import com.nicolasariel.pizzeria.datos.modelo.Instantanea
import com.nicolasariel.pizzeria.datos.modelo.ItemPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Producto
import com.nicolasariel.pizzeria.datos.modelo.Repartidor
import com.nicolasariel.pizzeria.datos.modelo.Resumen
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.modelo.TipoAviso
import com.nicolasariel.pizzeria.datos.modelo.TipoEvento
import com.nicolasariel.pizzeria.datos.modelo.resumen
import com.nicolasariel.pizzeria.datos.reglas.MotorAlertas
import com.nicolasariel.pizzeria.datos.reglas.Promociones
import com.nicolasariel.pizzeria.utilidades.Validaciones
import com.nicolasariel.pizzeria.utilidades.formatearPesos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Datos para registrar un pedido: tipo de pizza, tamaño, ingredientes extra y preferencias de entrega. */
data class SolicitudPedido(
    val correoCliente: String,
    val idPizza: Int,
    val cantidad: Int,
    val direccion: String,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val idsIngredientes: List<Int> = emptyList(),
    val preferenciasEntrega: String = "",
    val minutosEntrega: Int = MINUTOS_ENTREGA_POR_DEFECTO
) {
    companion object {
        const val MINUTOS_ENTREGA_POR_DEFECTO = 30
    }
}

/** Cambios permitidos sobre un pedido que aún no terminó. */
data class EdicionPedido(
    val direccion: String,
    val preferenciasEntrega: String,
    val cantidad: Int,
    val tamano: TamanoPizza,
    val idsIngredientes: List<Int>,
    /** Si no es `null`, se reprograma la entrega a *ahora + minutos*. */
    val minutosEntrega: Int? = null
)

/**
 * Repositorio en memoria de la pizzería. Es la **única fuente de verdad** compartida por las
 * Activities, el Service, el Content Provider y el Broadcast Receiver.
 *
 * - [datos] es un `StateFlow` inmutable: la UI lo observa y refleja **en tiempo real** cualquier
 *   cambio (también los hechos por el Service o el Receiver) sin recargar manualmente.
 * - Las escrituras `suspend` simulan una latencia corta ([latenciaMs]) para mostrar progreso;
 *   las lecturas son instantáneas.
 * - Toda escritura queda registrada en el **historial** y los cambios de estado se publican en [cambios].
 * - Los errores de negocio se devuelven como `Result.failure` (nunca se lanzan hacia la UI).
 *
 * @param reloj fuente de tiempo inyectable para probar plazos y alertas sin esperar.
 * @param autor nombre de quien ejecuta las acciones (se guarda en el historial).
 */
class PizzeriaRepositorio(
    private val latenciaMs: Long = 150L,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val autor: () -> String = { "Sistema" }
) {
    private val candado = Any()
    private val clientes = mutableListOf<Cliente>()
    private val productos = mutableListOf<Producto>()
    private val repartidores = mutableListOf<Repartidor>()
    private val pedidos = mutableListOf<Pedido>()
    private val historial = mutableListOf<EventoHistorial>()
    private val avisos = mutableListOf<Aviso>()
    private val alertasEmitidas = mutableSetOf<String>()
    private var siguienteIdPedido = 1
    private var siguienteIdEvento = 1
    private var siguienteIdAviso = 1
    private var ultimaSincronizacion: String? = null

    private val _cambios = MutableSharedFlow<CambioPedido>(extraBufferCapacity = 32)

    /** Flujo de eventos: alta de pedido (`anterior == null`) y cambios de estado. */
    val cambios: SharedFlow<CambioPedido> = _cambios.asSharedFlow()

    private val _datos = MutableStateFlow(Instantanea())

    /** Estado completo y actual de la pizzería. */
    val datos: StateFlow<Instantanea> = _datos.asStateFlow()

    init {
        val ahora = reloj()
        clientes += listOf(
            Cliente("Ana Pérez", "ana.perez@duoc.cl", "+56 (912) 345-6781", "Av. Providencia 1234, Santiago", "Sin aceitunas"),
            Cliente("Luis Soto", "luis.soto@duoc.cl", "+56 (923) 456-7892", "Los Aromos 45, Ñuñoa", "Masa delgada"),
            Cliente("María Díaz", "maria.diaz@duoc.cl", "+56 (934) 567-8903", "Gran Avenida 890, San Miguel", "")
        )
        productos += listOf(
            Producto(1, "Pizza Margarita", CategoriaProducto.PIZZA, 8990),
            Producto(2, "Pizza Pepperoni", CategoriaProducto.PIZZA, 10990),
            Producto(3, "Pizza Hawaiana", CategoriaProducto.PIZZA, 9990),
            Producto(4, "Coca-Cola 1.5L", CategoriaProducto.BEBIDA, 2290),
            Producto(5, "Jugo Natural", CategoriaProducto.BEBIDA, 1990),
            Producto(6, "Queso extra", CategoriaProducto.INGREDIENTE, 1200),
            Producto(7, "Champiñones", CategoriaProducto.INGREDIENTE, 900),
            Producto(8, "Aceitunas", CategoriaProducto.INGREDIENTE, 800)
        )
        repartidores += listOf(
            Repartidor(1, "Diego Rojas", "+56 (941) 111-2223", "Centro"),
            Repartidor(2, "Camila Vera", "+56 (942) 222-3334", "Norte"),
            Repartidor(3, "Tomás Lagos", "+56 (943) 333-4445", "Sur")
        )
        pedidos += Pedido(
            id = siguienteIdPedido++,
            cliente = clientes[0],
            items = listOf(ItemPedido(productos[0], 2, TamanoPizza.FAMILIAR)),
            direccion = "Av. Providencia 1234, Santiago",
            estado = EstadoPedido.ENTREGADO,
            repartidor = repartidores[0],
            creadoEn = ahora - 2 * 3_600_000L,
            entregaEstimada = ahora - 3_600_000L
        )
        pedidos += Pedido(
            id = siguienteIdPedido++,
            cliente = clientes[1],
            items = listOf(ItemPedido(productos[1], 1, TamanoPizza.MEDIANA), ItemPedido(productos[3], 2)),
            direccion = "Los Aromos 45, Ñuñoa",
            preferenciasEntrega = "Tocar el timbre dos veces",
            creadoEn = ahora,
            entregaEstimada = ahora + 30 * Pedido.MS_POR_MINUTO
        )
        registrar(TipoEvento.PEDIDO_CREADO, "Pedido #1 registrado (datos iniciales)", pedidoId = 1, clienteCorreo = clientes[0].correo, fecha = ahora - 2 * 3_600_000L)
        registrar(TipoEvento.PEDIDO_ESTADO, "Pedido #1: En preparación → Entregado", pedidoId = 1, clienteCorreo = clientes[0].correo, fecha = ahora - 3_600_000L)
        registrar(TipoEvento.PEDIDO_CREADO, "Pedido #2 registrado (datos iniciales)", pedidoId = 2, clienteCorreo = clientes[1].correo, fecha = ahora)
        publicar()
    }

    // ---------------------------------------------------------------- lecturas

    /** Copia de los pedidos, del más reciente al más antiguo. Apta para llamarse desde cualquier hilo. */
    fun instantaneaPedidos(): List<Pedido> = synchronized(candado) { pedidos.sortedByDescending { it.id } }

    fun buscarPedido(id: Int): Pedido? = synchronized(candado) { pedidos.firstOrNull { it.id == id } }

    /** Pedidos de un cliente (es lo único que ve el portal del cliente). */
    fun pedidosDeCliente(correo: String): List<Pedido> =
        instantaneaPedidos().filter { it.cliente.correo.equals(correo, ignoreCase = true) }

    fun resumen(): Resumen = datos.value.resumen()

    // ---------------------------------------------------------------- clientes (CRUD)

    /** Registra un cliente. Falla si los datos son inválidos o si el correo ya existe (sin distinguir mayúsculas). */
    suspend fun registrarCliente(cliente: Cliente): Result<Unit> {
        simularCarga()
        val normalizado = validarCliente(cliente).getOrElse { return Result.failure(it) }
        return escribir {
            if (clientes.any { it.correo.equals(normalizado.correo, ignoreCase = true) }) {
                return@escribir Result.failure(IllegalStateException("Ya existe un cliente con ese correo"))
            }
            clientes += normalizado
            registrar(TipoEvento.CLIENTE, "Cliente registrado: ${normalizado.nombre}", clienteCorreo = normalizado.correo)
            Result.success(Unit)
        }
    }

    /** Actualiza los datos de un cliente (identificado por su correo actual) y los refleja en sus pedidos. */
    suspend fun actualizarCliente(correoActual: String, nuevo: Cliente): Result<Unit> {
        simularCarga()
        val normalizado = validarCliente(nuevo).getOrElse { return Result.failure(it) }
        return escribir {
            val indice = clientes.indexOfFirst { it.correo.equals(correoActual, ignoreCase = true) }
            if (indice < 0) return@escribir Result.failure(NoSuchElementException("Cliente no encontrado"))
            val cambiaCorreo = !clientes[indice].correo.equals(normalizado.correo, ignoreCase = true)
            if (cambiaCorreo && clientes.any { it.correo.equals(normalizado.correo, ignoreCase = true) }) {
                return@escribir Result.failure(IllegalStateException("Ya existe un cliente con ese correo"))
            }
            val anterior = clientes[indice]
            clientes[indice] = normalizado
            for (i in pedidos.indices) {
                if (pedidos[i].cliente.correo == anterior.correo) pedidos[i] = pedidos[i].copy(cliente = normalizado)
            }
            registrar(TipoEvento.CLIENTE, "Cliente actualizado: ${normalizado.nombre}", clienteCorreo = normalizado.correo)
            Result.success(Unit)
        }
    }

    /** Elimina un cliente. No se permite si tiene pedidos activos (se perdería el seguimiento). */
    suspend fun eliminarCliente(correo: String): Result<Unit> {
        simularCarga()
        return escribir {
            val cliente = clientes.firstOrNull { it.correo.equals(correo, ignoreCase = true) }
                ?: return@escribir Result.failure(NoSuchElementException("Cliente no encontrado"))
            val activos = pedidos.count { it.cliente.correo == cliente.correo && !it.estado.esFinal }
            if (activos > 0) {
                return@escribir Result.failure(
                    IllegalStateException("${cliente.nombre} tiene $activos pedido(s) activo(s); termínalos o cancélalos antes")
                )
            }
            clientes.remove(cliente)
            registrar(TipoEvento.CLIENTE, "Cliente eliminado: ${cliente.nombre}", clienteCorreo = cliente.correo)
            Result.success(Unit)
        }
    }

    // ---------------------------------------------------------------- pedidos (CRUD)

    /** Registro simple de un producto (compatibilidad con S3): tamaño mediano, sin extras, entrega en 30 min. */
    suspend fun registrarPedido(correoCliente: String, idProducto: Int, cantidad: Int, direccion: String): Result<Pedido> =
        registrarPedido(SolicitudPedido(correoCliente, idProducto, cantidad, direccion))

    /** Registra un pedido completo: pizza, tamaño, ingredientes extra, dirección y preferencias de entrega. */
    suspend fun registrarPedido(solicitud: SolicitudPedido): Result<Pedido> {
        simularCarga()
        validarDatosPedido(solicitud.cantidad, solicitud.direccion, solicitud.minutosEntrega)?.let {
            return Result.failure(it)
        }
        val resultado = escribir {
            val cliente = clientes.firstOrNull { it.correo == solicitud.correoCliente }
                ?: return@escribir Result.failure<Pedido>(NoSuchElementException("Cliente no encontrado"))
            val items = construirItems(solicitud.idPizza, solicitud.cantidad, solicitud.tamano, solicitud.idsIngredientes)
                .getOrElse { return@escribir Result.failure(it) }
            val ahora = reloj()
            val pedido = Pedido(
                id = siguienteIdPedido++,
                cliente = cliente,
                items = items,
                direccion = solicitud.direccion.trim(),
                preferenciasEntrega = solicitud.preferenciasEntrega.trim(),
                creadoEn = ahora,
                entregaEstimada = ahora + solicitud.minutosEntrega * Pedido.MS_POR_MINUTO
            )
            pedidos += pedido
            registrar(
                TipoEvento.PEDIDO_CREADO,
                "Pedido #${pedido.id} registrado: ${pedido.resumenProductos} (${formatearPesos(pedido.total)})",
                pedidoId = pedido.id, clienteCorreo = cliente.correo
            )
            Result.success(pedido)
        }
        resultado.onSuccess { _cambios.tryEmit(CambioPedido(it, anterior = null)) }
        return resultado
    }

    /** Edita un pedido que aún no terminó (dirección, preferencias, cantidad, tamaño, extras o plazo). */
    suspend fun actualizarPedido(idPedido: Int, edicion: EdicionPedido): Result<Pedido> {
        simularCarga()
        validarDatosPedido(edicion.cantidad, edicion.direccion, edicion.minutosEntrega ?: SolicitudPedido.MINUTOS_ENTREGA_POR_DEFECTO)
            ?.let { return Result.failure(it) }
        return escribir {
            val indice = pedidos.indexOfFirst { it.id == idPedido }
            if (indice < 0) return@escribir Result.failure(NoSuchElementException("Pedido no encontrado"))
            val actual = pedidos[indice]
            if (actual.estado.esFinal) {
                return@escribir Result.failure(
                    IllegalStateException("El pedido #${actual.id} ya está ${actual.estado.etiqueta.lowercase()} y no se puede editar")
                )
            }
            val pizza = actual.items.firstOrNull { it.producto.categoria == CategoriaProducto.PIZZA }
                ?: return@escribir Result.failure(IllegalStateException("El pedido no tiene una pizza que editar"))
            val nuevos = construirItems(pizza.producto.id, edicion.cantidad, edicion.tamano, edicion.idsIngredientes)
                .getOrElse { return@escribir Result.failure(it) }
            // Se conservan las bebidas del pedido original.
            val bebidas = actual.items.filter { it.producto.categoria == CategoriaProducto.BEBIDA }
            val editado = actual.copy(
                items = nuevos + bebidas,
                direccion = edicion.direccion.trim(),
                preferenciasEntrega = edicion.preferenciasEntrega.trim(),
                entregaEstimada = edicion.minutosEntrega?.let { reloj() + it * Pedido.MS_POR_MINUTO } ?: actual.entregaEstimada
            )
            pedidos[indice] = editado
            registrar(
                TipoEvento.PEDIDO_EDITADO, "Pedido #${editado.id} editado: ${editado.resumenProductos}",
                pedidoId = editado.id, clienteCorreo = editado.cliente.correo
            )
            Result.success(editado)
        }
    }

    /**
     * Avanza el pedido al siguiente estado del flujo. Al pasar a `EN_CAMINO` se asigna el primer
     * repartidor disponible si no tenía uno (falla si no hay); al llegar a `ENTREGADO` el repartidor queda libre.
     */
    suspend fun avanzarEstado(idPedido: Int): Result<Pedido> {
        simularCarga()
        return transicion(idPedido) { actual ->
            val siguiente = actual.estado.siguiente()
                ?: return@transicion Result.failure(
                    IllegalStateException("El pedido #${actual.id} ya está ${actual.estado.etiqueta.lowercase()}")
                )
            if (siguiente == EstadoPedido.EN_CAMINO && actual.repartidor == null) {
                val libre = repartidores.firstOrNull { it.disponible }
                    ?: return@transicion Result.failure(IllegalStateException("No hay repartidores disponibles"))
                marcarRepartidor(libre.id, disponible = false)
                Result.success(actual.copy(estado = siguiente, repartidor = libre.copy(disponible = false)))
            } else {
                if (siguiente == EstadoPedido.ENTREGADO) actual.repartidor?.let { marcarRepartidor(it.id, true) }
                Result.success(actual.copy(estado = siguiente))
            }
        }
    }

    /** Cancela un pedido que aún no terminó y libera a su repartidor. */
    suspend fun cancelarPedido(idPedido: Int): Result<Pedido> {
        simularCarga()
        return transicion(idPedido) { actual ->
            if (actual.estado.esFinal) {
                return@transicion Result.failure(
                    IllegalStateException("El pedido #${actual.id} ya está ${actual.estado.etiqueta.lowercase()}")
                )
            }
            actual.repartidor?.let { marcarRepartidor(it.id, true) }
            Result.success(actual.copy(estado = EstadoPedido.CANCELADO))
        }
    }

    /** Elimina definitivamente un pedido (queda constancia en el historial) y libera a su repartidor. */
    suspend fun eliminarPedido(idPedido: Int): Result<Unit> {
        simularCarga()
        return escribir {
            val pedido = pedidos.firstOrNull { it.id == idPedido }
                ?: return@escribir Result.failure(NoSuchElementException("Pedido no encontrado"))
            if (!pedido.estado.esFinal) pedido.repartidor?.let { marcarRepartidor(it.id, true) }
            pedidos.remove(pedido)
            registrar(
                TipoEvento.PEDIDO_ELIMINADO, "Pedido #${pedido.id} eliminado (${pedido.cliente.nombre})",
                pedidoId = pedido.id, clienteCorreo = pedido.cliente.correo
            )
            Result.success(Unit)
        }
    }

    // ---------------------------------------------------------------- repartidores (coordinación de entregas)

    /** Asigna un repartidor disponible a un pedido que aún no terminó (libera al anterior, si había). */
    suspend fun asignarRepartidor(idPedido: Int, idRepartidor: Int): Result<Pedido> {
        simularCarga()
        return escribir {
            val indice = pedidos.indexOfFirst { it.id == idPedido }
            if (indice < 0) return@escribir Result.failure(NoSuchElementException("Pedido no encontrado"))
            val actual = pedidos[indice]
            if (actual.estado.esFinal) {
                return@escribir Result.failure(
                    IllegalStateException("El pedido #${actual.id} ya está ${actual.estado.etiqueta.lowercase()}")
                )
            }
            val repartidor = repartidores.firstOrNull { it.id == idRepartidor }
                ?: return@escribir Result.failure(NoSuchElementException("Repartidor no encontrado"))
            if (actual.repartidor?.id == repartidor.id) {
                return@escribir Result.failure(IllegalStateException("${repartidor.nombre} ya tiene asignado este pedido"))
            }
            if (!repartidor.disponible) {
                return@escribir Result.failure(IllegalStateException("${repartidor.nombre} no está disponible"))
            }
            actual.repartidor?.let { marcarRepartidor(it.id, true) }
            marcarRepartidor(repartidor.id, false)
            val asignado = actual.copy(repartidor = repartidor.copy(disponible = false))
            pedidos[indice] = asignado
            registrar(
                TipoEvento.REPARTIDOR_ASIGNADO, "Pedido #${asignado.id} asignado a ${repartidor.nombre}",
                pedidoId = asignado.id, clienteCorreo = asignado.cliente.correo
            )
            Result.success(asignado)
        }
    }

    /** Cambia la disponibilidad de un repartidor (no se puede dejar disponible a quien lleva un pedido activo). */
    suspend fun cambiarDisponibilidad(idRepartidor: Int, disponible: Boolean): Result<Repartidor> {
        simularCarga()
        return escribir {
            val repartidor = repartidores.firstOrNull { it.id == idRepartidor }
                ?: return@escribir Result.failure(NoSuchElementException("Repartidor no encontrado"))
            if (disponible && pedidos.any { it.repartidor?.id == idRepartidor && !it.estado.esFinal }) {
                return@escribir Result.failure(IllegalStateException("${repartidor.nombre} tiene un pedido activo"))
            }
            marcarRepartidor(idRepartidor, disponible)
            Result.success(repartidores.first { it.id == idRepartidor })
        }
    }

    // ---------------------------------------------------------------- historial (registro de actividades)

    /** Crea una nota del personal sobre un pedido. */
    suspend fun agregarNota(idPedido: Int, texto: String): Result<EventoHistorial> {
        simularCarga()
        val limpio = texto.trim()
        if (limpio.length !in 3..200) {
            return Result.failure(IllegalArgumentException("La nota debe tener entre 3 y 200 caracteres"))
        }
        return escribir {
            val pedido = pedidos.firstOrNull { it.id == idPedido }
                ?: return@escribir Result.failure(NoSuchElementException("Pedido no encontrado"))
            Result.success(registrar(TipoEvento.NOTA, limpio, pedidoId = pedido.id, clienteCorreo = pedido.cliente.correo))
        }
    }

    /** Modifica el texto de una nota (los eventos automáticos no se pueden alterar). */
    suspend fun editarNota(idEvento: Int, texto: String): Result<EventoHistorial> {
        simularCarga()
        val limpio = texto.trim()
        if (limpio.length !in 3..200) {
            return Result.failure(IllegalArgumentException("La nota debe tener entre 3 y 200 caracteres"))
        }
        return escribir {
            val indice = historial.indexOfFirst { it.id == idEvento }
            if (indice < 0) return@escribir Result.failure(NoSuchElementException("Registro no encontrado"))
            if (!historial[indice].editable) {
                return@escribir Result.failure(IllegalStateException("Solo las notas se pueden editar"))
            }
            historial[indice] = historial[indice].copy(descripcion = limpio)
            Result.success(historial[indice])
        }
    }

    suspend fun eliminarNota(idEvento: Int): Result<Unit> {
        simularCarga()
        return escribir {
            val evento = historial.firstOrNull { it.id == idEvento }
                ?: return@escribir Result.failure(NoSuchElementException("Registro no encontrado"))
            if (!evento.editable) {
                return@escribir Result.failure(IllegalStateException("Solo las notas se pueden eliminar"))
            }
            historial.remove(evento)
            Result.success(Unit)
        }
    }

    // ---------------------------------------------------------------- notificaciones automáticas

    /**
     * Evalúa las reglas de [MotorAlertas] y las promociones del día. Cada alerta se emite **una sola vez**;
     * devuelve los avisos nuevos para que el Service los publique como notificaciones del sistema.
     */
    fun evaluarAlertas(): List<Aviso> = synchronized(candado) {
        val ahora = reloj()
        val nuevos = mutableListOf<Aviso>()

        for (alerta in MotorAlertas.evaluar(pedidos.toList(), ahora)) {
            if (alertasEmitidas.add(alerta.clave)) {
                nuevos += crearAviso(alerta.tipo, alerta.titulo, alerta.texto, alerta.destinatario, alerta.pedidoId, ahora)
            }
        }
        val hoy = Instant.ofEpochMilli(ahora).atZone(ZoneId.systemDefault()).toLocalDate()
        for (promo in Promociones.vigentes(hoy)) {
            if (alertasEmitidas.add("promo:${promo.id}:$hoy")) {
                nuevos += crearAviso(TipoAviso.PROMOCION, promo.titulo, promo.detalle, Aviso.DESTINO_TODOS, null, ahora)
            }
        }
        nuevos.forEach {
            registrar(TipoEvento.NOTIFICACION, "${it.titulo}: ${it.texto}", pedidoId = it.pedidoId)
        }
        if (nuevos.isNotEmpty()) publicar()
        nuevos
    }

    /** Promociones vigentes hoy (para mostrarlas en el portal del cliente). */
    fun promocionesDeHoy() = Promociones.vigentes(LocalDate.ofInstant(Instant.ofEpochMilli(reloj()), ZoneId.systemDefault()))

    /**
     * Sincroniza los pedidos con el "servidor" (simulado) y devuelve cuántos siguen activos.
     * La invoca el Broadcast Receiver al detectar una conexión Wi-Fi.
     */
    fun sincronizarPedidos(ahora: java.time.LocalTime = java.time.LocalTime.now()): Int = synchronized(candado) {
        ultimaSincronizacion = ahora.format(FORMATO_HORA)
        publicar()
        pedidos.count { !it.estado.esFinal }
    }

    /** Registra en el historial el inicio de una sesión (auditoría de accesos). */
    fun registrarSesion(descripcion: String) = synchronized(candado) {
        registrar(TipoEvento.SESION, descripcion)
        publicar()
    }

    // ---------------------------------------------------------------- internos

    /** Ejecuta [bloque] bajo el candado y publica la nueva instantánea (también si falla: es barato y consistente). */
    private inline fun <T> escribir(bloque: () -> Result<T>): Result<T> = synchronized(candado) {
        val resultado = bloque()
        if (resultado.isSuccess) publicar()
        resultado
    }

    /** Aplica [cambiar] sobre el pedido bajo el candado y publica el evento si hubo éxito. */
    private inline fun transicion(idPedido: Int, cambiar: (Pedido) -> Result<Pedido>): Result<Pedido> {
        val (resultado, anterior) = synchronized(candado) {
            val indice = pedidos.indexOfFirst { it.id == idPedido }
            if (indice < 0) return Result.failure(NoSuchElementException("Pedido no encontrado"))
            val actual = pedidos[indice]
            val nuevo = cambiar(actual)
            nuevo.onSuccess { cambiado ->
                pedidos[indice] = cambiado
                registrar(
                    TipoEvento.PEDIDO_ESTADO,
                    "Pedido #${cambiado.id}: ${actual.estado.etiqueta} → ${cambiado.estado.etiqueta}",
                    pedidoId = cambiado.id, clienteCorreo = cambiado.cliente.correo
                )
                avisarCliente(cambiado)
                publicar()
            }
            nuevo to actual.estado
        }
        resultado.onSuccess { _cambios.tryEmit(CambioPedido(it, anterior)) }
        return resultado
    }

    /** Aviso automático al cliente cuando su pedido sale a reparto o llega. */
    private fun avisarCliente(pedido: Pedido) {
        val ahora = reloj()
        when (pedido.estado) {
            EstadoPedido.EN_CAMINO -> crearAviso(
                TipoAviso.EN_CAMINO, "Tu pedido #${pedido.id} está en camino",
                "${pedido.repartidor?.nombre ?: "Un repartidor"} va hacia ${pedido.direccion}",
                pedido.cliente.correo, pedido.id, ahora
            )
            EstadoPedido.ENTREGADO -> crearAviso(
                TipoAviso.ENTREGADO, "Tu pedido #${pedido.id} ha llegado", "¡Buen provecho, ${pedido.cliente.nombre}!",
                pedido.cliente.correo, pedido.id, ahora
            )
            else -> Unit
        }
    }

    private fun crearAviso(
        tipo: TipoAviso, titulo: String, texto: String, destinatario: String, pedidoId: Int?, fecha: Long
    ): Aviso = Aviso(siguienteIdAviso++, tipo, titulo, texto, fecha, destinatario, pedidoId).also { avisos += it }

    private fun registrar(
        tipo: TipoEvento,
        descripcion: String,
        pedidoId: Int? = null,
        clienteCorreo: String? = null,
        fecha: Long = reloj()
    ): EventoHistorial =
        EventoHistorial(siguienteIdEvento++, tipo, descripcion, fecha, autor(), pedidoId, clienteCorreo).also { historial += it }

    /** Construye las líneas del pedido: la pizza (con tamaño) y un extra por pizza por cada ingrediente elegido. */
    private fun construirItems(
        idPizza: Int, cantidad: Int, tamano: TamanoPizza, idsIngredientes: List<Int>
    ): Result<List<ItemPedido>> {
        val pizza = productos.firstOrNull { it.id == idPizza }
            ?: return Result.failure(NoSuchElementException("Producto no encontrado"))
        val items = mutableListOf(
            ItemPedido(pizza, cantidad, if (pizza.categoria == CategoriaProducto.PIZZA) tamano else null)
        )
        for (id in idsIngredientes.distinct()) {
            val extra = productos.firstOrNull { it.id == id && it.categoria == CategoriaProducto.INGREDIENTE }
                ?: return Result.failure(NoSuchElementException("Ingrediente no encontrado"))
            items += ItemPedido(extra, cantidad)
        }
        return Result.success(items)
    }

    private fun validarDatosPedido(cantidad: Int, direccion: String, minutos: Int): Throwable? = when {
        !Validaciones.validarCantidad(cantidad) -> IllegalArgumentException("La cantidad debe estar entre 1 y 100")
        !Validaciones.validarDireccion(direccion) -> IllegalArgumentException("Dirección de entrega inválida")
        !Validaciones.validarMinutos(minutos) -> IllegalArgumentException("El plazo de entrega debe estar entre 1 y 180 minutos")
        else -> null
    }

    private fun validarCliente(cliente: Cliente): Result<Cliente> = when {
        !Validaciones.validarNombre(cliente.nombre) -> Result.failure(IllegalArgumentException("Nombre inválido"))
        !Validaciones.validarCorreo(cliente.correo) -> Result.failure(IllegalArgumentException("Correo inválido"))
        !Validaciones.validarTelefono(cliente.telefono) -> Result.failure(IllegalArgumentException("Teléfono inválido"))
        cliente.direccion.isNotBlank() && !Validaciones.validarDireccion(cliente.direccion) ->
            Result.failure(IllegalArgumentException("Dirección inválida"))
        cliente.preferencias.length > 120 -> Result.failure(IllegalArgumentException("Las preferencias admiten hasta 120 caracteres"))
        else -> Result.success(
            cliente.copy(
                nombre = cliente.nombre.trim(),
                correo = cliente.correo.trim(),
                telefono = Validaciones.formatearTelefono(cliente.telefono),
                direccion = cliente.direccion.trim(),
                preferencias = cliente.preferencias.trim()
            )
        )
    }

    private fun marcarRepartidor(id: Int, disponible: Boolean) {
        val i = repartidores.indexOfFirst { it.id == id }
        if (i >= 0) repartidores[i] = repartidores[i].copy(disponible = disponible)
    }

    /** Publica una copia inmutable del estado; la UI se recompone al recibirla. Debe llamarse con el candado tomado. */
    private fun publicar() {
        _datos.value = Instantanea(
            clientes = clientes.toList(),
            productos = productos.toList(),
            repartidores = repartidores.toList(),
            pedidos = pedidos.sortedByDescending { it.id },
            historial = historial.sortedByDescending { it.id },
            avisos = avisos.sortedByDescending { it.id },
            ultimaSincronizacion = ultimaSincronizacion
        )
    }

    private suspend fun simularCarga() {
        if (latenciaMs > 0) delay(latenciaMs)
    }

    private companion object {
        val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
