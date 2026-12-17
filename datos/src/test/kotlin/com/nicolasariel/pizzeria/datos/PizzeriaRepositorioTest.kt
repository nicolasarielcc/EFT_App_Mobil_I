package com.nicolasariel.pizzeria.datos

import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.modelo.TipoAviso
import com.nicolasariel.pizzeria.datos.modelo.TipoEvento
import com.nicolasariel.pizzeria.datos.repositorio.EdicionPedido
import com.nicolasariel.pizzeria.datos.repositorio.PizzeriaRepositorio
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PizzeriaRepositorioTest {

    private var ahora = 1_700_000_000_000L
    private val repo = PizzeriaRepositorio(latenciaMs = 0, reloj = { ahora }, autor = { "Tester" })
    private val ana = "ana.perez@duoc.cl"

    private fun mensaje(r: Result<*>): String = r.exceptionOrNull()?.message.orEmpty()

    // ------------------------------------------------------------ estado inicial y tiempo real

    @Test
    fun `los datos iniciales estan cargados y publicados en el StateFlow`() {
        val d = repo.datos.value
        assertEquals(3, d.clientes.size)
        assertEquals(8, d.productos.size)
        assertEquals(3, d.repartidores.size)
        assertEquals(listOf(2, 1), d.pedidos.map { it.id })
        assertTrue(d.historial.isNotEmpty())
    }

    @Test
    fun `cada escritura actualiza el flujo de datos sin recargar`() = runBlocking<Unit> {
        val antes = repo.datos.value.pedidos.size
        repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        assertEquals(antes + 1, repo.datos.value.pedidos.size)
    }

    // ------------------------------------------------------------ clientes

    @Test
    fun `registrar cliente normaliza el telefono y guarda direccion y preferencias`() = runBlocking<Unit> {
        repo.registrarCliente(Cliente("Pedro Núñez", "pedro@duoc.cl", "9123456781", "Calle Sur 55", "Sin gluten")).getOrThrow()
        val c = repo.datos.value.clientes.last()
        assertEquals("+56 (912) 345-6781", c.telefono)
        assertEquals("Sin gluten", c.preferencias)
    }

    @Test
    fun `registrar cliente valida nombre, correo, telefono y duplicados`() = runBlocking<Unit> {
        assertEquals("Nombre inválido", mensaje(repo.registrarCliente(Cliente("A", "a@b.cl", "9123456781"))))
        assertEquals("Correo inválido", mensaje(repo.registrarCliente(Cliente("Pedro Núñez", "malo", "9123456781"))))
        assertEquals("Teléfono inválido", mensaje(repo.registrarCliente(Cliente("Pedro Núñez", "p@b.cl", "123"))))
        assertEquals("Ya existe un cliente con ese correo", mensaje(repo.registrarCliente(Cliente("Otra Ana", "ANA.PEREZ@duoc.cl", "9123456781"))))
    }

    @Test
    fun `actualizar cliente cambia sus datos y los de sus pedidos`() = runBlocking<Unit> {
        repo.actualizarCliente(ana, Cliente("Ana María Pérez", ana, "9123456781", "Nueva 123", "Sin aceitunas")).getOrThrow()
        assertEquals("Ana María Pérez", repo.datos.value.clientes.first { it.correo == ana }.nombre)
        assertTrue(repo.datos.value.pedidos.filter { it.cliente.correo == ana }.all { it.cliente.nombre == "Ana María Pérez" })
    }

    @Test
    fun `actualizar el correo propaga el cambio y evita colisiones`() = runBlocking<Unit> {
        assertEquals(
            "Ya existe un cliente con ese correo",
            mensaje(repo.actualizarCliente(ana, Cliente("Ana Pérez", "luis.soto@duoc.cl", "9123456781")))
        )
        repo.actualizarCliente(ana, Cliente("Ana Pérez", "ana.nueva@duoc.cl", "9123456781")).getOrThrow()
        assertTrue(repo.datos.value.pedidos.filter { it.id == 1 }.all { it.cliente.correo == "ana.nueva@duoc.cl" })
        assertEquals("Cliente no encontrado", mensaje(repo.actualizarCliente("fantasma@x.cl", Cliente("Ana Pérez", "z@duoc.cl", "9123456781"))))
    }

    @Test
    fun `eliminar cliente se bloquea si tiene pedidos activos`() = runBlocking<Unit> {
        // Luis tiene el pedido #2 en preparación.
        assertTrue(mensaje(repo.eliminarCliente("luis.soto@duoc.cl")).contains("pedido(s) activo(s)"))
        // Ana solo tiene un pedido entregado: se puede eliminar.
        repo.eliminarCliente(ana).getOrThrow()
        assertTrue(repo.datos.value.clientes.none { it.correo == ana })
        assertEquals("Cliente no encontrado", mensaje(repo.eliminarCliente(ana)))
    }

    // ------------------------------------------------------------ pedidos

    @Test
    fun `registrar pedido calcula total con tamano e ingredientes y fija la hora de entrega`() = runBlocking<Unit> {
        val p = repo.registrarPedido(
            SolicitudPedido(ana, idPizza = 2, cantidad = 2, direccion = "Calle Falsa 123", tamano = TamanoPizza.FAMILIAR,
                idsIngredientes = listOf(6, 7), preferenciasEntrega = "  Dejar en conserjería ", minutosEntrega = 40)
        ).getOrThrow()
        // Pepperoni familiar: 10.990 × 1,4 = 15.386 → ×2 = 30.772; extras: (1.200 + 900) × 2 = 4.200
        assertEquals(30772 + 4200, p.total)
        assertEquals(TamanoPizza.FAMILIAR, p.tamano)
        assertEquals("Dejar en conserjería", p.preferenciasEntrega)
        assertEquals(ahora + 40 * Pedido.MS_POR_MINUTO, p.entregaEstimada)
        assertEquals(EstadoPedido.EN_PREPARACION, p.estado)
    }

    @Test
    fun `registrar pedido valida cantidad, direccion, plazo, cliente y productos`() = runBlocking<Unit> {
        fun solicitud(cantidad: Int = 1, direccion: String = "Calle Falsa 123", min: Int = 30, correo: String = ana, pizza: Int = 1, extra: List<Int> = emptyList()) =
            SolicitudPedido(correo, pizza, cantidad, direccion, minutosEntrega = min, idsIngredientes = extra)
        assertEquals("La cantidad debe estar entre 1 y 100", mensaje(repo.registrarPedido(solicitud(cantidad = 0))))
        assertEquals("La cantidad debe estar entre 1 y 100", mensaje(repo.registrarPedido(solicitud(cantidad = 101))))
        assertEquals("Dirección de entrega inválida", mensaje(repo.registrarPedido(solicitud(direccion = "x"))))
        assertEquals("El plazo de entrega debe estar entre 1 y 180 minutos", mensaje(repo.registrarPedido(solicitud(min = 0))))
        assertEquals("Cliente no encontrado", mensaje(repo.registrarPedido(solicitud(correo = "no@existe.cl"))))
        assertEquals("Producto no encontrado", mensaje(repo.registrarPedido(solicitud(pizza = 99))))
        assertEquals("Ingrediente no encontrado", mensaje(repo.registrarPedido(solicitud(extra = listOf(4)))))  // 4 es bebida
        assertEquals(2, repo.datos.value.pedidos.size)  // ninguno se registró
    }

    @Test
    fun `el registro simple de S3 sigue funcionando`() = runBlocking<Unit> {
        val p = repo.registrarPedido(ana, 1, 3, "Calle Falsa 123").getOrThrow()
        assertEquals(3 * 8990, p.total)
    }

    @Test
    fun `actualizar pedido cambia datos, recalcula y reprograma la entrega`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        ahora += 5 * Pedido.MS_POR_MINUTO
        val e = repo.actualizarPedido(
            p.id, EdicionPedido("Otra Calle 456", "Tocar timbre", cantidad = 2, tamano = TamanoPizza.PERSONAL, idsIngredientes = listOf(8), minutosEntrega = 20)
        ).getOrThrow()
        assertEquals("Otra Calle 456", e.direccion)
        assertEquals(2, e.items.first().cantidad)
        assertEquals(2 * 7192 + 2 * 800, e.total)
        assertEquals(ahora + 20 * Pedido.MS_POR_MINUTO, e.entregaEstimada)
        assertTrue(repo.datos.value.historial.any { it.tipo == TipoEvento.PEDIDO_EDITADO && it.pedidoId == p.id })
    }

    @Test
    fun `editar conserva las bebidas del pedido`() = runBlocking<Unit> {
        // El pedido #2 inicial incluye 2 Coca-Cola.
        val e = repo.actualizarPedido(2, EdicionPedido("Los Aromos 45, Ñuñoa", "", 1, TamanoPizza.FAMILIAR, emptyList())).getOrThrow()
        assertTrue(e.items.any { it.producto.nombre.startsWith("Coca") && it.cantidad == 2 })
    }

    @Test
    fun `no se puede editar un pedido terminado ni inexistente`() = runBlocking<Unit> {
        val edicion = EdicionPedido("Calle Falsa 123", "", 1, TamanoPizza.MEDIANA, emptyList())
        assertTrue(mensaje(repo.actualizarPedido(1, edicion)).contains("no se puede editar"))
        assertEquals("Pedido no encontrado", mensaje(repo.actualizarPedido(99, edicion)))
        assertEquals("Dirección de entrega inválida", mensaje(repo.actualizarPedido(2, edicion.copy(direccion = "!"))))
    }

    @Test
    fun `el pedido recorre todo el flujo y el repartidor se ocupa y se libera`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        assertEquals(EstadoPedido.LISTO, repo.avanzarEstado(p.id).getOrThrow().estado)
        val enCamino = repo.avanzarEstado(p.id).getOrThrow()
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
        assertNotNull(enCamino.repartidor)
        assertFalse(repo.datos.value.repartidores.first { it.id == enCamino.repartidor!!.id }.disponible)
        assertEquals(EstadoPedido.ENTREGADO, repo.avanzarEstado(p.id).getOrThrow().estado)
        assertTrue(repo.datos.value.repartidores.first { it.id == enCamino.repartidor!!.id }.disponible)
        assertTrue(mensaje(repo.avanzarEstado(p.id)).contains("ya está entregado"))
    }

    @Test
    fun `sin repartidores disponibles el pedido no sale`() = runBlocking<Unit> {
        repeat(3) {
            val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
            repo.avanzarEstado(p.id); repo.avanzarEstado(p.id)
        }
        val extra = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.avanzarEstado(extra.id).getOrThrow()
        assertEquals("No hay repartidores disponibles", mensaje(repo.avanzarEstado(extra.id)))
        assertEquals(EstadoPedido.LISTO, repo.buscarPedido(extra.id)!!.estado)
    }

    @Test
    fun `cancelar libera al repartidor y no se puede cancelar dos veces`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.avanzarEstado(p.id); repo.avanzarEstado(p.id)
        assertEquals(2, repo.datos.value.repartidores.count { it.disponible })
        assertEquals(EstadoPedido.CANCELADO, repo.cancelarPedido(p.id).getOrThrow().estado)
        assertEquals(3, repo.datos.value.repartidores.count { it.disponible })
        assertTrue(mensaje(repo.cancelarPedido(p.id)).contains("ya está cancelado"))
    }

    @Test
    fun `eliminar pedido lo quita, libera al repartidor y deja constancia en el historial`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.avanzarEstado(p.id); repo.avanzarEstado(p.id)
        repo.eliminarPedido(p.id).getOrThrow()
        assertNull(repo.buscarPedido(p.id))
        assertEquals(3, repo.datos.value.repartidores.count { it.disponible })
        assertTrue(repo.datos.value.historial.any { it.tipo == TipoEvento.PEDIDO_ELIMINADO && it.pedidoId == p.id })
        assertEquals("Pedido no encontrado", mensaje(repo.eliminarPedido(p.id)))
    }

    // ------------------------------------------------------------ repartidores

    @Test
    fun `asignar repartidor manualmente y reasignar libera al anterior`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        assertEquals("Camila Vera", repo.asignarRepartidor(p.id, 2).getOrThrow().repartidor!!.nombre)
        assertFalse(repo.datos.value.repartidores.first { it.id == 2 }.disponible)
        repo.asignarRepartidor(p.id, 3).getOrThrow()
        assertTrue(repo.datos.value.repartidores.first { it.id == 2 }.disponible)
        assertFalse(repo.datos.value.repartidores.first { it.id == 3 }.disponible)
    }

    @Test
    fun `la asignacion valida disponibilidad, repetidos y pedidos terminados`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.asignarRepartidor(p.id, 1).getOrThrow()
        assertTrue(mensaje(repo.asignarRepartidor(p.id, 1)).contains("ya tiene asignado"))
        val otro = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        assertTrue(mensaje(repo.asignarRepartidor(otro.id, 1)).contains("no está disponible"))
        assertEquals("Repartidor no encontrado", mensaje(repo.asignarRepartidor(otro.id, 9)))
        assertTrue(mensaje(repo.asignarRepartidor(1, 2)).contains("ya está entregado"))
    }

    @Test
    fun `un pedido con repartidor pre-asignado conserva ese repartidor al salir`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.asignarRepartidor(p.id, 3).getOrThrow()
        repo.avanzarEstado(p.id)
        assertEquals("Tomás Lagos", repo.avanzarEstado(p.id).getOrThrow().repartidor!!.nombre)
    }

    @Test
    fun `cambiar disponibilidad de un repartidor`() = runBlocking<Unit> {
        assertFalse(repo.cambiarDisponibilidad(1, false).getOrThrow().disponible)
        assertTrue(repo.cambiarDisponibilidad(1, true).getOrThrow().disponible)
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.asignarRepartidor(p.id, 2)
        assertTrue(mensaje(repo.cambiarDisponibilidad(2, true)).contains("tiene un pedido activo"))
    }

    // ------------------------------------------------------------ historial y notas

    @Test
    fun `las acciones quedan registradas con su autor`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.avanzarEstado(p.id)
        val eventos = repo.datos.value.historial.filter { it.pedidoId == p.id }
        assertEquals(setOf(TipoEvento.PEDIDO_CREADO, TipoEvento.PEDIDO_ESTADO), eventos.map { it.tipo }.toSet())
        assertTrue(eventos.all { it.autor == "Tester" })
        assertTrue(eventos.first { it.tipo == TipoEvento.PEDIDO_ESTADO }.descripcion.contains("En preparación → Listo para despacho"))
    }

    @Test
    fun `las notas se crean, editan y eliminan pero los eventos automaticos no`() = runBlocking<Unit> {
        val nota = repo.agregarNota(2, "Cliente pide más servilletas").getOrThrow()
        assertTrue(nota.editable)
        assertEquals("Servilletas incluidas", repo.editarNota(nota.id, " Servilletas incluidas ").getOrThrow().descripcion)
        repo.eliminarNota(nota.id).getOrThrow()
        assertTrue(repo.datos.value.historial.none { it.id == nota.id })

        val automatico = repo.datos.value.historial.first { it.tipo == TipoEvento.PEDIDO_CREADO }
        assertEquals("Solo las notas se pueden editar", mensaje(repo.editarNota(automatico.id, "hack")))
        assertEquals("Solo las notas se pueden eliminar", mensaje(repo.eliminarNota(automatico.id)))
    }

    @Test
    fun `las notas validan largo y existencia`() = runBlocking<Unit> {
        assertEquals("La nota debe tener entre 3 y 200 caracteres", mensaje(repo.agregarNota(2, "ab")))
        assertEquals("La nota debe tener entre 3 y 200 caracteres", mensaje(repo.agregarNota(2, "x".repeat(201))))
        assertEquals("Pedido no encontrado", mensaje(repo.agregarNota(99, "texto válido")))
        assertEquals("Registro no encontrado", mensaje(repo.editarNota(9999, "texto válido")))
        assertEquals("Registro no encontrado", mensaje(repo.eliminarNota(9999)))
    }

    // ------------------------------------------------------------ avisos y alertas

    @Test
    fun `al salir a reparto y al entregar se avisa automaticamente al cliente`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repeat(3) { repo.avanzarEstado(p.id) }
        val avisos = repo.datos.value.avisos.filter { it.pedidoId == p.id }
        assertEquals(setOf(TipoAviso.EN_CAMINO, TipoAviso.ENTREGADO), avisos.map { it.tipo }.toSet())
        assertTrue(avisos.all { it.destinatario == ana })
    }

    @Test
    fun `evaluar alertas emite cada aviso una sola vez`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123", minutosEntrega = 2)).getOrThrow()
        repo.avanzarEstado(p.id); repo.avanzarEstado(p.id)   // en camino
        val primeraPasada = repo.evaluarAlertas()
        assertTrue(primeraPasada.none { it.tipo == TipoAviso.PROXIMA_ENTREGA })

        ahora += 61_000   // queda ~1 min de 2
        val segunda = repo.evaluarAlertas().filter { it.tipo == TipoAviso.PROXIMA_ENTREGA }
        assertEquals(1, segunda.size)
        assertEquals(ana, segunda.single().destinatario)
        assertTrue(repo.evaluarAlertas().none { it.tipo == TipoAviso.PROXIMA_ENTREGA })  // no se repite
    }

    @Test
    fun `un pedido que supera su hora genera un solo aviso de atraso para el personal`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123", minutosEntrega = 1)).getOrThrow()
        ahora += 2 * Pedido.MS_POR_MINUTO
        val atrasos = repo.evaluarAlertas().filter { it.tipo == TipoAviso.ATRASO && it.pedidoId == p.id }
        assertEquals(1, atrasos.size)
        assertEquals(Aviso.DESTINO_PERSONAL, atrasos.single().destinatario)
        assertTrue(repo.evaluarAlertas().none { it.tipo == TipoAviso.ATRASO && it.pedidoId == p.id })
        assertTrue(repo.datos.value.historial.any { it.tipo == TipoEvento.NOTIFICACION })
    }

    @Test
    fun `las promociones del dia se avisan una vez a todos los clientes`() = runBlocking<Unit> {
        // Un martes cualquiera (en la zona horaria del equipo) para que rija "martes-2x1".
        ahora = java.time.ZonedDateTime.of(2026, 12, 15, 12, 0, 0, 0, java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val primera = repo.evaluarAlertas().filter { it.tipo == TipoAviso.PROMOCION }
        assertTrue(primera.any { it.titulo == "Martes 2x1" })
        assertTrue(primera.all { it.destinatario == Aviso.DESTINO_TODOS })
        assertTrue(repo.evaluarAlertas().none { it.tipo == TipoAviso.PROMOCION })
    }

    // ------------------------------------------------------------ consultas, eventos y sincronización

    @Test
    fun `un cliente solo ve sus propios pedidos`() = runBlocking<Unit> {
        assertEquals(listOf(1), repo.pedidosDeCliente(ana).map { it.id })
        assertEquals(listOf(2), repo.pedidosDeCliente("LUIS.SOTO@duoc.cl").map { it.id })
        assertTrue(repo.pedidosDeCliente("maria.diaz@duoc.cl").isEmpty())
    }

    @Test
    fun `altas y cambios de estado se publican en el flujo de cambios`() = runBlocking<Unit> {
        val recibidos = mutableListOf<Pair<Int, EstadoPedido?>>()
        val job = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            repo.cambios.collect { recibidos += it.pedido.id to it.anterior }
        }
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.avanzarEstado(p.id)
        job.cancel()
        assertEquals(listOf(p.id to null, p.id to EstadoPedido.EN_PREPARACION), recibidos)
    }

    @Test
    fun `el resumen cuenta activos, entregados e ingresos sin cancelados`() = runBlocking<Unit> {
        val p = repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")).getOrThrow()
        repo.cancelarPedido(p.id)
        val r = repo.resumen()
        assertEquals(1, r.pedidosActivos)
        assertEquals(1, r.pedidosEntregados)
        assertEquals(1, r.pedidosCancelados)
        assertEquals(repo.datos.value.pedidos.filter { it.estado != EstadoPedido.CANCELADO }.sumOf { it.total }, r.ingresos)
    }

    @Test
    fun `sincronizar pedidos registra la hora y devuelve los activos`() {
        assertNull(repo.datos.value.ultimaSincronizacion)
        assertEquals(1, repo.sincronizarPedidos(java.time.LocalTime.of(10, 30, 15)))
        assertEquals("10:30:15", repo.datos.value.ultimaSincronizacion)
    }

    @Test
    fun `la concurrencia no pierde pedidos`() = runBlocking<Unit> {
        val trabajos = (1..20).map { launch(kotlinx.coroutines.Dispatchers.Default) { repo.registrarPedido(SolicitudPedido(ana, 1, 1, "Calle Falsa 123")) } }
        trabajos.forEach { it.join() }
        assertEquals(22, repo.datos.value.pedidos.size)
        assertEquals(22, repo.datos.value.pedidos.map { it.id }.toSet().size)
    }
}
