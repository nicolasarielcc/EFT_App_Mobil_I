package com.nicolasariel.pizzeria

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** CRUD de clientes (con búsqueda y orden) y coordinación de entregas con repartidores. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h3600dp-port-xhdpi")
class ClientesRepartidoresUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()

    @Before
    fun ingresar() = app.ingresarComoPersonal()

    private fun top(etiqueta: String) = compose.onNodeWithTag(etiqueta).fetchSemanticsNode().boundsInRoot.top

    // ---------------------------------------------------------------- clientes

    @Test
    fun clientesValidaNombreCorreoYTelefonoEnTiempoReal() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("btn_guardar_cliente").assertIsNotEnabled()

        compose.onNodeWithTag("campo_nombre").performTextInput("Pedro Gil")
        compose.onNodeWithTag("campo_correo_cliente").performTextInput("pedro@")
        compose.onNodeWithText("Usa el formato nombre@dominio.cl").assertIsDisplayed()
        compose.onNodeWithTag("campo_telefono").performTextInput("123")
        compose.onNodeWithText("Entre 10 y 12 dígitos").assertIsDisplayed()
        compose.onNodeWithTag("btn_guardar_cliente").assertIsNotEnabled()

        compose.onNodeWithTag("campo_correo_cliente").performTextReplacement("pedro.gil@duoc.cl")
        compose.onNodeWithTag("campo_telefono").performTextReplacement("9111111111")
        compose.onNodeWithText("Se guardará como +56 (911) 111-1111").assertIsDisplayed()
        compose.onNodeWithTag("btn_guardar_cliente").assertIsEnabled()
    }

    @Test
    fun registrarClienteLoAgregaConTelefonoFormateadoYPreferencias() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("campo_nombre").performTextInput("Pedro Gil")
        compose.onNodeWithTag("campo_correo_cliente").performTextInput("pedro.gil@duoc.cl")
        compose.onNodeWithTag("campo_telefono").performTextInput("9111111111")
        compose.onNodeWithTag("campo_direccion_cliente").performTextInput("Calle Norte 12")
        compose.onNodeWithTag("campo_preferencias_cliente").performTextInput("Sin gluten")
        compose.onNodeWithTag("btn_guardar_cliente").performClick()
        compose.waitForIdle()

        assertTrue(app.repositorio.datos.value.clientes.any { it.correo == "pedro.gil@duoc.cl" })
        compose.assertTarjetaContiene("cliente_pedro.gil@duoc.cl", "Pedro Gil", "+56 (911) 111-1111", "Calle Norte 12", "Preferencias: Sin gluten", "0 pedido(s)")
        compose.assertCampoEs("campo_nombre", "")   // el formulario se limpia
    }

    @Test
    fun registrarUnCorreoRepetidoMuestraElMotivo() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("campo_nombre").performTextInput("Otra Ana")
        compose.onNodeWithTag("campo_correo_cliente").performTextInput("ana.perez@duoc.cl")
        compose.onNodeWithTag("campo_telefono").performTextInput("9111111111")
        compose.onNodeWithTag("btn_guardar_cliente").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Ya existe un cliente con ese correo").assertIsDisplayed()
        assertEquals(3, app.repositorio.datos.value.clientes.size)
        compose.assertCampoEs("campo_nombre", "Otra Ana")   // no se pierde lo escrito
    }

    @Test
    fun editarUnClienteCargaSusDatosYGuardaLosCambios() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("btn_editar_cliente_luis.soto@duoc.cl").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Editar cliente").assertIsDisplayed()
        compose.assertCampoEs("campo_nombre", "Luis Soto")
        compose.assertCampoEs("campo_preferencias_cliente", "Masa delgada")

        compose.onNodeWithTag("campo_preferencias_cliente").performTextReplacement("Masa gruesa")
        compose.onNodeWithTag("campo_nombre").performTextReplacement("Luis Soto Rojas")
        compose.onNodeWithTag("btn_guardar_cliente").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Cliente actualizado").assertIsDisplayed()
        val luis = app.repositorio.datos.value.clientes.first { it.correo == "luis.soto@duoc.cl" }
        assertEquals("Luis Soto Rojas", luis.nombre)
        assertEquals("Masa gruesa", luis.preferencias)
        // El cambio llega también a sus pedidos.
        assertEquals("Luis Soto Rojas", app.repositorio.buscarPedido(2)!!.cliente.nombre)
        compose.onNodeWithText("Nuevo cliente").assertIsDisplayed()
    }

    @Test
    fun noSePuedeEliminarUnClienteConPedidosActivos() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("btn_eliminar_cliente_luis.soto@duoc.cl").performClick()
        compose.onNodeWithText("¿Eliminar a Luis Soto? Esta acción no se puede deshacer.").assertIsDisplayed()
        compose.onNodeWithTag("btn_confirmar_eliminar_cliente").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Luis Soto tiene 1 pedido(s) activo(s); termínalos o cancélalos antes").assertIsDisplayed()
        assertTrue(app.repositorio.datos.value.clientes.any { it.correo == "luis.soto@duoc.cl" })
    }

    @Test
    fun eliminarUnClienteSinPedidosActivosLoQuitaDeLaLista() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("btn_eliminar_cliente_maria.diaz@duoc.cl").performClick()
        compose.onNodeWithTag("btn_confirmar_eliminar_cliente").performClick()
        compose.waitForIdle()

        assertTrue(app.repositorio.datos.value.clientes.none { it.correo == "maria.diaz@duoc.cl" })
        compose.onNodeWithTag("cliente_maria.diaz@duoc.cl").assertDoesNotExist()
    }

    @Test
    fun eliminarPideConfirmacionYRespetaElNo() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("btn_eliminar_cliente_maria.diaz@duoc.cl").performClick()
        compose.onNodeWithText("No").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("cliente_maria.diaz@duoc.cl").assertIsDisplayed()
    }

    @Test
    fun buscarYOrdenarClientes() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("campo_busqueda_clientes").performTextInput("masa delgada")   // preferencia de Luis
        compose.waitForIdle()
        compose.onNodeWithTag("cliente_luis.soto@duoc.cl").assertIsDisplayed()
        compose.onNodeWithTag("cliente_ana.perez@duoc.cl").assertDoesNotExist()
        compose.onNodeWithText("Clientes (1 de 3)").assertIsDisplayed()

        compose.onNodeWithTag("campo_busqueda_clientes").performTextReplacement("zzz")
        compose.waitForIdle()
        compose.onNodeWithTag("clientes_vacio").assertIsDisplayed()

        compose.onNodeWithTag("campo_busqueda_clientes").performTextReplacement("")
        compose.waitForIdle()
        assertTrue(top("cliente_ana.perez@duoc.cl") < top("cliente_maria.diaz@duoc.cl"))   // A-Z
        compose.onNodeWithTag("selector_orden_clientes").performClick()
        compose.onNodeWithText("Nombre (Z-A)").performClick()
        compose.waitForIdle()
        assertTrue(top("cliente_maria.diaz@duoc.cl") < top("cliente_ana.perez@duoc.cl"))
    }

    // ---------------------------------------------------------------- repartidores

    @Test
    fun repartidoresMuestraDisponibilidadYPedidosSinAsignar() {
        lanzar<RepartidoresActivity>(compose)
        compose.assertTarjetaContiene("repartidor_1", "Diego Rojas", "Zona Centro", "Disponible", "Sin pedidos asignados.")
        compose.assertTarjetaContiene("pedidos_sin_repartidor", "Pedidos sin repartidor (1)", "#2 · Luis Soto")
    }

    @Test
    fun asignarUnPedidoPendienteAUnRepartidorDisponible() {
        lanzar<RepartidoresActivity>(compose)
        compose.onNodeWithTag("asignar_2").performClick()
        compose.onNodeWithText("Diego Rojas · Centro").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #2 asignado a Diego Rojas").assertIsDisplayed()
        assertEquals("Diego Rojas", app.repositorio.buscarPedido(2)!!.repartidor!!.nombre)
        compose.onNodeWithTag("disponibilidad_1").assertTextEquals("En reparto")
        compose.assertTarjetaContiene("pedidos_sin_repartidor", "Pedidos sin repartidor (0)")
        compose.assertTarjetaContiene("repartidor_1", "Pedido #2 · Luis Soto")
    }

    @Test
    fun actualizarElEstadoDeUnaEntregaDesdeElRepartidor() {
        runBlocking { app.repositorio.asignarRepartidor(2, 3).getOrThrow() }
        lanzar<RepartidoresActivity>(compose)

        compose.onNodeWithTag("btn_entrega_2").performClick()      // → Listo
        compose.waitForIdle()
        compose.onNodeWithTag("btn_entrega_2").performClick()      // → En camino
        compose.waitForIdle()
        assertEquals(EstadoPedido.EN_CAMINO, app.repositorio.buscarPedido(2)!!.estado)

        compose.onNodeWithTag("btn_entrega_2").performClick()      // → Entregado
        compose.waitForIdle()
        assertEquals(EstadoPedido.ENTREGADO, app.repositorio.buscarPedido(2)!!.estado)
        compose.onNodeWithTag("disponibilidad_3").assertTextEquals("Disponible")   // quedó libre
        compose.assertTarjetaContiene("repartidor_3", "Sin pedidos asignados.")
    }

    @Test
    fun unRepartidorSePuedeMarcarNoDisponibleYYaNoSeOfrece() {
        lanzar<RepartidoresActivity>(compose)
        compose.onNodeWithTag("switch_disponible_1").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Diego Rojas ahora está no disponible").assertIsDisplayed()
        compose.onNodeWithTag("disponibilidad_1").assertTextEquals("No disponible")
        assertEquals(2, app.repositorio.resumen().repartidoresDisponibles)

        compose.onNodeWithTag("asignar_2").performClick()
        compose.onNodeWithText("Diego Rojas · Centro").assertDoesNotExist()
        compose.onNodeWithText("Camila Vera · Norte").assertIsDisplayed()
    }

    @Test
    fun noSePuedeDejarDisponibleAQuienTieneUnPedidoActivo() {
        runBlocking { app.repositorio.asignarRepartidor(2, 1).getOrThrow() }
        lanzar<RepartidoresActivity>(compose)
        // Está "en reparto" (no disponible); marcarlo disponible debe rechazarse.
        compose.onNodeWithTag("switch_disponible_1").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Diego Rojas tiene un pedido activo").assertIsDisplayed()
        assertNotNull(app.repositorio.buscarPedido(2)!!.repartidor)
        assertTrue(!app.repositorio.datos.value.repartidores.first { it.id == 1 }.disponible)
    }
}
