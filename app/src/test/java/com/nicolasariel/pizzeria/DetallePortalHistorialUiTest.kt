package com.nicolasariel.pizzeria

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.TipoEvento
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Detalle con historial (notas CRUD), historial global y portal del cliente (solo lectura y aislado). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h3600dp-port-xhdpi")
class DetallePortalHistorialUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()

    private fun detalle(id: Int) = lanzar<PedidoDetalleActivity>(
        compose,
        Intent(app, PedidoDetalleActivity::class.java).putExtra(PedidoDetalleActivity.EXTRA_ID_PEDIDO, id)
    )

    // ---------------------------------------------------------------- detalle (personal)

    @Test
    fun elDetalleMuestraDatosEntregaYElHistorialDelPedido() {
        app.ingresarComoPersonal()
        detalle(2)
        compose.onNodeWithTag("detalle_pedido").assertIsDisplayed()
        compose.assertTarjetaContiene("detalle_pedido", "Luis Soto", "Los Aromos 45, Ñuñoa", "Tocar el timbre dos veces", "Sin asignar", "Total")
        compose.onNodeWithTag("detalle_estado").assertTextEquals("En preparación")
        compose.assertTarjetaContiene("historial_pedido", "Historial de actividades (1)", "Pedido creado")
    }

    @Test
    fun avanzarElEstadoDesdeElDetalleActualizaPantallaHistorialYAvisaAlCliente() {
        app.ingresarComoPersonal()
        detalle(2)
        compose.onNodeWithTag("btn_detalle_actualizar").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("detalle_estado").assertTextEquals("Listo para despacho")
        compose.assertTarjetaContiene("historial_pedido", "En preparación → Listo para despacho", "por Administrador")
    }

    @Test
    fun asignarRepartidorDesdeElDetalle() {
        app.ingresarComoPersonal()
        detalle(2)
        compose.onNodeWithTag("selector_repartidor").performClick()
        compose.onNodeWithText("Camila Vera · Norte").performClick()
        compose.waitForIdle()

        // El texto aparece dos veces: en el Snackbar y como nueva línea del historial.
        assertEquals(2, compose.onAllNodesWithText("Pedido #2 asignado a Camila Vera").fetchSemanticsNodes().size)
        compose.assertTarjetaContiene("detalle_pedido", "Camila Vera")
        assertEquals("Camila Vera", app.repositorio.buscarPedido(2)!!.repartidor!!.nombre)
    }

    @Test
    fun crearEditarYEliminarUnaNotaDelHistorial() {
        app.ingresarComoPersonal()
        detalle(2)
        compose.onNodeWithTag("btn_guardar_nota").assertIsNotEnabled()

        // Crear
        compose.onNodeWithTag("campo_nota").performTextInput("Cliente pide más servilletas")
        compose.onNodeWithTag("btn_guardar_nota").assertIsEnabled()
        compose.onNodeWithTag("btn_guardar_nota").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Nota registrada").assertIsDisplayed()
        val nota = app.repositorio.datos.value.historial.first { it.tipo == TipoEvento.NOTA }
        compose.onNodeWithText("Cliente pide más servilletas").assertIsDisplayed()
        compose.assertCampoEs("campo_nota", "")

        // Editar
        compose.onNodeWithTag("btn_editar_nota_${nota.id}").performClick()
        compose.assertCampoEs("campo_nota", "Cliente pide más servilletas")
        compose.onNodeWithTag("campo_nota").performTextReplacement("Servilletas incluidas")
        compose.onNodeWithTag("btn_guardar_nota").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Nota actualizada").assertIsDisplayed()
        compose.onNodeWithText("Servilletas incluidas").assertIsDisplayed()
        assertEquals("Servilletas incluidas", app.repositorio.datos.value.historial.first { it.id == nota.id }.descripcion)

        // Eliminar (con confirmación)
        compose.onNodeWithTag("btn_eliminar_nota_${nota.id}").performClick()
        compose.onNodeWithTag("btn_confirmar_eliminar_nota").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Nota eliminada").assertIsDisplayed()
        compose.onNodeWithText("Servilletas incluidas").assertDoesNotExist()
    }

    @Test
    fun losEventosAutomaticosNoTienenBotonesDeEdicion() {
        app.ingresarComoPersonal()
        detalle(2)
        val evento = app.repositorio.datos.value.historial.first { it.pedidoId == 2 && it.tipo == TipoEvento.PEDIDO_CREADO }
        compose.onNodeWithTag("evento_${evento.id}").assertIsDisplayed()
        compose.onNodeWithTag("btn_editar_nota_${evento.id}").assertDoesNotExist()
        compose.onNodeWithTag("btn_eliminar_nota_${evento.id}").assertDoesNotExist()
    }

    @Test
    fun unaNotaMuyCortaNoSePuedeGuardar() {
        app.ingresarComoPersonal()
        detalle(2)
        compose.onNodeWithTag("campo_nota").performTextInput("ab")
        compose.onNodeWithText("Entre 3 y 200 caracteres").assertIsDisplayed()
        compose.onNodeWithTag("btn_guardar_nota").assertIsNotEnabled()
    }

    @Test
    fun unPedidoInexistenteInformaQueNoEstaDisponible() {
        app.ingresarComoPersonal()
        detalle(999)
        compose.onNodeWithTag("pedido_no_disponible").assertIsDisplayed()
    }

    @Test
    fun enlaceExternoAbreElDetalleCuandoHaySesion() {
        app.ingresarComoPersonal()
        val enlace = Intent(Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/2")).addCategory(Intent.CATEGORY_BROWSABLE)
            .setClassName(app, PedidoDetalleActivity::class.java.name)
        lanzar<PedidoDetalleActivity>(compose, enlace)
        compose.onNodeWithText("Pedido #2").assertIsDisplayed()
        compose.onNodeWithText("Luis Soto").assertIsDisplayed()
    }

    // ---------------------------------------------------------------- portal del cliente

    @Test
    fun elClienteSoloVeSusPropiosPedidos() {
        app.ingresarComoCliente()   // Ana: dueña del pedido #1
        lanzar<PortalClienteActivity>(compose)

        compose.onNodeWithTag("portal_pedido_1").assertIsDisplayed()
        compose.onNodeWithTag("portal_pedido_2").assertDoesNotExist()   // de Luis
        compose.onNodeWithTag("portal_estado_1").assertTextEquals("Entregado")
        compose.onNodeWithText("Hola, Ana Pérez").assertIsDisplayed()
    }

    @Test
    fun elPortalSeActualizaEnTiempoRealCuandoElPersonalCambiaElEstado() {
        app.ingresarComoCliente("luis.soto@duoc.cl", "Luis Soto")
        lanzar<PortalClienteActivity>(compose)
        compose.onNodeWithTag("portal_estado_2").assertTextEquals("En preparación")
        compose.onNodeWithTag("portal_entrega_2").assertIsDisplayed()

        runBlocking { repeat(2) { app.repositorio.avanzarEstado(2).getOrThrow() } }   // listo → en camino
        compose.waitForIdle()

        compose.onNodeWithTag("portal_estado_2").assertTextEquals("En camino")
        compose.assertTarjetaContiene("portal_pedido_2", "Repartidor:")
    }

    @Test
    fun unClienteSinPedidosVeUnMensajeVacio() {
        app.ingresarComoCliente("maria.diaz@duoc.cl", "María Díaz")
        lanzar<PortalClienteActivity>(compose)
        compose.onNodeWithTag("portal_sin_pedidos").assertIsDisplayed()
    }

    @Test
    fun elHistorialDelClienteNoIncluyeActividadesDeOtros() {
        app.ingresarComoCliente()   // Ana
        runBlocking { app.repositorio.agregarNota(2, "Nota interna sobre Luis").getOrThrow() }
        lanzar<PortalClienteActivity>(compose)
        compose.onNodeWithTag("pestana_1").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #1 registrado (datos iniciales)").assertIsDisplayed()
        compose.onNodeWithText("Nota interna sobre Luis").assertDoesNotExist()
        compose.onNodeWithText("Pedido #2 registrado (datos iniciales)").assertDoesNotExist()
    }

    @Test
    fun laPestanaDeAvisosMuestraPromocionesYLosAvisosDelCliente() {
        app.ingresarComoCliente("luis.soto@duoc.cl", "Luis Soto")
        runBlocking { repeat(2) { app.repositorio.avanzarEstado(2).getOrThrow() } }   // en camino → aviso para Luis
        lanzar<PortalClienteActivity>(compose)
        compose.onNodeWithTag("pestana_2").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("portal_promociones").assertIsDisplayed()
        compose.onNodeWithText("Tu pedido #2 está en camino").assertIsDisplayed()
    }

    @Test
    fun elClienteNoVeAvisosDeOtrosClientes() {
        app.ingresarComoCliente()   // Ana
        runBlocking { repeat(2) { app.repositorio.avanzarEstado(2).getOrThrow() } }   // aviso de Luis
        lanzar<PortalClienteActivity>(compose)
        compose.onNodeWithTag("pestana_2").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Tu pedido #2 está en camino").assertDoesNotExist()
    }

    @Test
    fun elClienteVeElDetalleDeSuPedidoPeroSinControlesDeGestion() {
        app.ingresarComoCliente()
        detalle(1)
        compose.onNodeWithTag("detalle_pedido").assertIsDisplayed()
        compose.onNodeWithTag("btn_detalle_actualizar").assertDoesNotExist()
        compose.onNodeWithTag("selector_repartidor").assertDoesNotExist()
        compose.onNodeWithTag("campo_nota").assertDoesNotExist()
        compose.onNodeWithTag("btn_detalle_compartir").assertIsDisplayed()
    }

    @Test
    fun elClienteNoPuedeVerElPedidoDeOtroPorEnlaceNiPorExtra() {
        app.ingresarComoCliente()   // Ana intenta abrir el pedido #2 (de Luis)
        detalle(2)
        compose.onNodeWithTag("pedido_no_disponible").assertIsDisplayed()
        compose.onNodeWithText("Luis Soto").assertDoesNotExist()
    }

    @Test
    fun unClienteNoPuedeEjecutarAccionesDelPersonalAunqueLlegueAlViewModel() {
        app.ingresarComoCliente()
        val vm = com.nicolasariel.pizzeria.ui.PizzeriaViewModel(app.repositorio, app.sesion)
        var resultado: Result<com.nicolasariel.pizzeria.datos.modelo.Pedido>? = null
        vm.registrarPedido(SolicitudPedido("ana.perez@duoc.cl", 1, 1, "Calle Falsa 123")) { resultado = it }

        assertTrue(resultado!!.isFailure)
        assertEquals("No tienes permiso para realizar esta acción", vm.estado.mensaje)
        assertEquals(2, app.repositorio.datos.value.pedidos.size)
    }
}
