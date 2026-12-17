package com.nicolasariel.pizzeria.datos

import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.CategoriaProducto
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.ItemPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Producto
import com.nicolasariel.pizzeria.datos.modelo.Repartidor
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.modelo.TipoAviso
import com.nicolasariel.pizzeria.datos.reglas.FiltroPedidos
import com.nicolasariel.pizzeria.datos.reglas.MotorAlertas
import com.nicolasariel.pizzeria.datos.reglas.OrdenClientes
import com.nicolasariel.pizzeria.datos.reglas.OrdenPedidos
import com.nicolasariel.pizzeria.datos.reglas.Promociones
import com.nicolasariel.pizzeria.datos.reglas.contarPorEstado
import com.nicolasariel.pizzeria.datos.reglas.filtrarYOrdenar
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltrosYAlertasTest {

    private val min = Pedido.MS_POR_MINUTO
    private val pizza = Producto(1, "Pizza Margarita", CategoriaProducto.PIZZA, 10000)
    private val bebida = Producto(2, "Coca-Cola", CategoriaProducto.BEBIDA, 2000)
    private val ana = Cliente("Ana Pérez", "ana@duoc.cl", "+56 (912) 345-6781")
    private val nuno = Cliente("Ñuño Soto", "nuno@duoc.cl", "+56 (923) 456-7892")
    private val diego = Repartidor(1, "Diego Rojas", "+56 (941) 111-2223", "Centro")

    private fun pedido(
        id: Int, cliente: Cliente = ana, estado: EstadoPedido = EstadoPedido.EN_PREPARACION,
        items: List<ItemPedido> = listOf(ItemPedido(pizza, 1, TamanoPizza.MEDIANA)),
        creado: Long = 0, entrega: Long? = null, repartidor: Repartidor? = null, direccion: String = "Calle Falsa 123"
    ) = Pedido(id, cliente, items, direccion, estado, repartidor, creadoEn = creado, entregaEstimada = entrega)

    private val ahora = 1_000 * min

    private val pedidos = listOf(
        pedido(1, ana, EstadoPedido.ENTREGADO, listOf(ItemPedido(pizza, 2, TamanoPizza.FAMILIAR))),
        pedido(2, nuno, EstadoPedido.EN_PREPARACION, direccion = "Los Aromos 45, Ñuñoa"),
        pedido(3, ana, EstadoPedido.EN_CAMINO, listOf(ItemPedido(pizza, 1, TamanoPizza.PERSONAL), ItemPedido(bebida, 2)),
            entrega = ahora - 5 * min, repartidor = diego)
    )

    // ------------------------------------------------------------ precios y modelo

    @Test
    fun `el tamano modifica el precio de la pizza`() {
        assertEquals(8000, ItemPedido(pizza, 1, TamanoPizza.PERSONAL).subtotal)
        assertEquals(10000, ItemPedido(pizza, 1, TamanoPizza.MEDIANA).subtotal)
        assertEquals(28000, ItemPedido(pizza, 2, TamanoPizza.FAMILIAR).subtotal)
        assertEquals(4000, ItemPedido(bebida, 2).subtotal)
    }

    @Test
    fun `minutos restantes y atraso dependen de la hora comprometida`() {
        val p = pedido(9, entrega = ahora + 10 * min)
        assertEquals(10L, p.minutosRestantes(ahora))
        assertTrue(!p.atrasado(ahora))
        assertTrue(p.atrasado(ahora + 11 * min))
        assertTrue(!pedido(9, estado = EstadoPedido.ENTREGADO, entrega = ahora - min).atrasado(ahora))
    }

    // ------------------------------------------------------------ filtros y orden

    @Test
    fun `filtrar por estado`() {
        val r = pedidos.filtrarYOrdenar(FiltroPedidos(estados = setOf(EstadoPedido.EN_CAMINO)), OrdenPedidos.MAS_RECIENTES, ahora)
        assertEquals(listOf(3), r.map { it.id })
    }

    @Test
    fun `la busqueda ignora tildes y mayusculas y mira cliente, direccion y producto`() {
        fun ids(t: String) = pedidos.filtrarYOrdenar(FiltroPedidos(texto = t), OrdenPedidos.MAS_ANTIGUOS, ahora).map { it.id }
        assertEquals(listOf(2), ids("nunoa"))
        assertEquals(listOf(2), ids("ÑUÑO"))
        assertEquals(listOf(1, 3), ids("ana"))
        assertEquals(listOf(3), ids("coca"))
        assertEquals(listOf(3), ids("#3"))
        assertEquals(listOf(3), ids("diego"))
    }

    @Test
    fun `los filtros se combinan con AND y se pueden limpiar`() {
        val f = FiltroPedidos(texto = "ana", estados = setOf(EstadoPedido.ENTREGADO))
        assertEquals(listOf(1), pedidos.filtrarYOrdenar(f, OrdenPedidos.MAS_RECIENTES, ahora).map { it.id })
        assertTrue(f.activo)
        assertTrue(!FiltroPedidos().activo)
        assertEquals(3, pedidos.filtrarYOrdenar(FiltroPedidos(), OrdenPedidos.MAS_RECIENTES, ahora).size)
    }

    @Test
    fun `filtrar por repartidor, atrasados y rango de total`() {
        assertEquals(listOf(3), pedidos.filtrarYOrdenar(FiltroPedidos(idRepartidor = 1), OrdenPedidos.MAS_RECIENTES, ahora).map { it.id })
        assertEquals(listOf(3), pedidos.filtrarYOrdenar(FiltroPedidos(soloAtrasados = true), OrdenPedidos.MAS_RECIENTES, ahora).map { it.id })
        // totales: #1 = 28.000, #2 = 10.000, #3 = 8.000 + 4.000 = 12.000
        assertEquals(listOf(3, 2), pedidos.filtrarYOrdenar(FiltroPedidos(totalMaximo = 15000), OrdenPedidos.MAS_RECIENTES, ahora).map { it.id })
        assertEquals(listOf(3), pedidos.filtrarYOrdenar(FiltroPedidos(totalMinimo = 11000, totalMaximo = 15000), OrdenPedidos.MAS_RECIENTES, ahora).map { it.id })
    }

    @Test
    fun `ordenar por distintos criterios`() {
        fun ids(o: OrdenPedidos) = pedidos.filtrarYOrdenar(FiltroPedidos(), o, ahora).map { it.id }
        assertEquals(listOf(3, 2, 1), ids(OrdenPedidos.MAS_RECIENTES))
        assertEquals(listOf(1, 2, 3), ids(OrdenPedidos.MAS_ANTIGUOS))
        assertEquals(listOf(1, 3, 2), ids(OrdenPedidos.TOTAL_MAYOR))
        assertEquals(listOf(2, 3, 1), ids(OrdenPedidos.TOTAL_MENOR))
        assertEquals(listOf(1, 3, 2), ids(OrdenPedidos.CLIENTE_AZ))  // orden estable: Ana #1, Ana #3, Ñuño #2
        assertEquals(listOf(2, 3, 1), ids(OrdenPedidos.ESTADO))
    }

    @Test
    fun `las categorias por estado cuentan los pedidos`() {
        val c = pedidos.contarPorEstado()
        assertEquals(1, c[EstadoPedido.ENTREGADO])
        assertEquals(1, c[EstadoPedido.EN_CAMINO])
        assertEquals(0, c[EstadoPedido.CANCELADO])
    }

    @Test
    fun `filtrar y ordenar clientes`() {
        val clientes = listOf(nuno, ana, Cliente("Bruno Lara", "bruno@duoc.cl", "+56 (934) 567-8903", "Calle Sur 1", "sin cebolla"))
        assertEquals(listOf("Ana Pérez", "Bruno Lara", "Ñuño Soto"), clientes.filtrarYOrdenar("", OrdenClientes.NOMBRE_AZ).map { it.nombre })
        assertEquals("Ñuño Soto", clientes.filtrarYOrdenar("", OrdenClientes.NOMBRE_ZA).first().nombre)
        assertEquals(listOf("Bruno Lara"), clientes.filtrarYOrdenar("CEBOLLA", OrdenClientes.CORREO).map { it.nombre })
        assertEquals(listOf("Ñuño Soto"), clientes.filtrarYOrdenar("nuno", OrdenClientes.CORREO).map { it.nombre })
    }

    // ------------------------------------------------------------ alertas

    @Test
    fun `aviso de entrega proxima solo para pedidos en camino a punto de llegar`() {
        val enCamino = pedido(1, estado = EstadoPedido.EN_CAMINO, creado = ahora - 25 * min, entrega = ahora + 4 * min)
        val lejano = pedido(2, estado = EstadoPedido.EN_CAMINO, creado = ahora - 5 * min, entrega = ahora + 25 * min)
        val enPreparacion = pedido(3, estado = EstadoPedido.EN_PREPARACION, creado = ahora - min, entrega = ahora + 3 * min)

        val alertas = MotorAlertas.evaluar(listOf(enCamino, lejano, enPreparacion), ahora)
        val proximas = alertas.filter { it.tipo == TipoAviso.PROXIMA_ENTREGA }
        assertEquals(listOf(1), proximas.map { it.pedidoId })
        assertEquals("ana@duoc.cl", proximas.single().destinatario)
        assertEquals("proxima:1", proximas.single().clave)
    }

    @Test
    fun `con un plazo corto de demo avisa al pasar la mitad del tiempo`() {
        val demo = pedido(1, estado = EstadoPedido.EN_CAMINO, creado = ahora, entrega = ahora + 2 * min)
        assertEquals(0, MotorAlertas.evaluar(listOf(demo), ahora).count { it.tipo == TipoAviso.PROXIMA_ENTREGA })
        assertEquals(1, MotorAlertas.evaluar(listOf(demo), ahora + min).count { it.tipo == TipoAviso.PROXIMA_ENTREGA })
    }

    @Test
    fun `un pedido atrasado avisa al personal`() {
        val atrasado = pedido(1, estado = EstadoPedido.EN_CAMINO, creado = ahora - 40 * min, entrega = ahora - min)
        val a = MotorAlertas.evaluar(listOf(atrasado), ahora).single { it.tipo == TipoAviso.ATRASO }
        assertEquals(Aviso.DESTINO_PERSONAL, a.destinatario)
    }

    @Test
    fun `recordatorio por preparacion demorada`() {
        val lento = pedido(1, creado = ahora - 20 * min, entrega = ahora + 10 * min)
        val reciente = pedido(2, creado = ahora - 5 * min, entrega = ahora + 25 * min)
        val r = MotorAlertas.evaluar(listOf(lento, reciente), ahora).filter { it.tipo == TipoAviso.RECORDATORIO }
        assertEquals(listOf(1), r.map { it.pedidoId })
    }

    @Test
    fun `los pedidos terminados nunca generan alertas`() {
        val entregado = pedido(1, estado = EstadoPedido.ENTREGADO, creado = ahora - 90 * min, entrega = ahora - 60 * min)
        val cancelado = pedido(2, estado = EstadoPedido.CANCELADO, creado = ahora - 90 * min, entrega = ahora - 60 * min)
        assertTrue(MotorAlertas.evaluar(listOf(entregado, cancelado), ahora).isEmpty())
    }

    // ------------------------------------------------------------ promociones (rangos de S1)

    @Test
    fun `las promociones dependen del dia y del rango de fechas`() {
        // 2026-12-15 es martes y cae en el rango de verano.
        assertEquals(setOf("martes-2x1", "verano"), Promociones.vigentes(LocalDate.of(2026, 12, 15)).map { it.id }.toSet())
        // 2026-12-18 es viernes.
        assertEquals(setOf("viernes-bebida", "verano"), Promociones.vigentes(LocalDate.of(2026, 12, 18)).map { it.id }.toSet())
        // 2026-12-17 es jueves: solo verano.
        assertEquals(listOf("verano"), Promociones.vigentes(LocalDate.of(2026, 12, 17)).map { it.id })
        // Fuera de verano y entre semana: sin promociones.
        assertTrue(Promociones.vigentes(LocalDate.of(2026, 6, 10)).isEmpty())
        // Bordes del rango de verano (2026-12-01 .. 2027-02-28).
        assertTrue("verano" in Promociones.vigentes(LocalDate.of(2026, 12, 1)).map { it.id })
        assertTrue("verano" in Promociones.vigentes(LocalDate.of(2027, 2, 28)).map { it.id })
        assertTrue(Promociones.vigentes(LocalDate.of(2026, 11, 30)).isEmpty())   // lunes previo
        assertTrue(Promociones.vigentes(LocalDate.of(2027, 3, 1)).isEmpty())     // lunes posterior
    }
}
