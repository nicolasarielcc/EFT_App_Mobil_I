package com.nicolasariel.pizzeria

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.modelo.TipoEvento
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

/**
 * Gestión de pedidos (EFT, Pasos 2 y 3): formulario con validación en tiempo real, CRUD completo,
 * estados, filtros avanzados y orden. Pantalla alta para que toda la lista quede compuesta.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h3600dp-port-xhdpi")
class PedidosUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val errorDireccion = "De 5 a 80 caracteres: letras, números y . , # - /"

    @Before
    fun ingresar() = app.ingresarComoPersonal()

    private fun abrirFormulario() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_nuevo_pedido").performClick()
        compose.waitForIdle()
    }

    private fun top(etiqueta: String) = compose.onNodeWithTag(etiqueta).fetchSemanticsNode().boundsInRoot.top

    // ---------------------------------------------------------------- formulario

    @Test
    fun elFormularioEstaOcultoHastaPedirloYSeMuestraConFade() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("formulario_pedido").assertDoesNotExist()
        compose.onNodeWithTag("btn_nuevo_pedido").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("formulario_pedido").assertIsDisplayed()
        compose.onNodeWithText("Ocultar formulario").assertIsDisplayed()
    }

    @Test
    fun elBotonRegistrarSeHabilitaSoloConUnaDireccionValida() {
        abrirFormulario()
        // Se propone la dirección del cliente elegido: vaciarla deja el formulario inválido.
        compose.onNodeWithTag("btn_registrar_pedido").assertIsEnabled()
        compose.onNodeWithTag("campo_direccion").performTextClearance()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()

        compose.onNodeWithTag("campo_direccion").performTextInput("ab")
        compose.onNodeWithText(errorDireccion).assertIsDisplayed()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()

        compose.onNodeWithTag("campo_direccion").performTextReplacement("Av. Siempre Viva 742")
        compose.onNodeWithText(errorDireccion).assertDoesNotExist()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsEnabled()
    }

    @Test
    fun laCantidadYElPlazoSeValidanMientrasSeEscribe() {
        abrirFormulario()
        compose.onNodeWithTag("campo_direccion").performTextReplacement("Av. Siempre Viva 742")
        compose.onNodeWithTag("btn_registrar_pedido").assertIsEnabled()

        compose.onNodeWithTag("campo_cantidad").performTextReplacement("0")
        compose.onNodeWithText("Ingrese un número entre 1 y 100").assertIsDisplayed()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()
        compose.onNodeWithTag("campo_cantidad").performTextClearance()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()
        compose.onNodeWithTag("campo_cantidad").performTextReplacement("100")
        compose.onNodeWithTag("btn_registrar_pedido").assertIsEnabled()

        compose.onNodeWithTag("campo_minutos").performTextReplacement("0")
        compose.onNodeWithText("Ingrese entre 1 y 180 minutos").assertIsDisplayed()
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()
        compose.onNodeWithTag("campo_minutos").performTextReplacement("181")
        compose.onNodeWithTag("btn_registrar_pedido").assertIsNotEnabled()
        compose.onNodeWithTag("campo_minutos").performTextReplacement("20")
        compose.onNodeWithTag("btn_registrar_pedido").assertIsEnabled()
    }

    @Test
    fun soloAceptaDigitosEnCantidadYMinutos() {
        abrirFormulario()
        compose.onNodeWithTag("campo_cantidad").performTextReplacement("1a2b")
        compose.assertCampoEs("campo_cantidad", "12")
        compose.onNodeWithTag("campo_minutos").performTextReplacement("4x5")
        compose.assertCampoEs("campo_minutos", "45")
    }

    @Test
    fun registrarUnPedidoCompletoConTamanoIngredientesPreferenciasYPlazo() {
        abrirFormulario()
        compose.onNodeWithTag("chip_tamano_FAMILIAR").performClick()
        compose.onNodeWithTag("chip_ingrediente_6").performClick()           // Queso extra
        compose.onNodeWithTag("campo_cantidad").performTextReplacement("2")
        compose.onNodeWithTag("campo_direccion").performTextReplacement("Av. Siempre Viva 742")
        compose.onNodeWithTag("campo_preferencias").performTextInput("Dejar en conserjería")
        compose.onNodeWithTag("campo_minutos").performTextReplacement("45")

        // Margarita familiar 8.990 × 1,4 = 12.586 × 2 + Queso extra 1.200 × 2
        compose.onNodeWithTag("total_previo").assertTextEquals("Total estimado: \$27.572")
        compose.onNodeWithTag("btn_registrar_pedido").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #3 registrado").assertIsDisplayed()
        val p = app.repositorio.buscarPedido(3)!!
        assertEquals(27572, p.total)
        assertEquals(TamanoPizza.FAMILIAR, p.tamano)
        assertEquals("Dejar en conserjería", p.preferenciasEntrega)
        assertEquals(45L, ((p.entregaEstimada!! - p.creadoEn) / 60_000L))
        assertTrue(p.items.any { it.producto.nombre == "Queso extra" && it.cantidad == 2 })
        compose.onNodeWithTag("estado_3").assertTextEquals("En preparación")
        compose.onNodeWithTag("formulario_pedido").assertDoesNotExist()   // el formulario se cierra tras registrar
    }

    @Test
    fun alElegirClienteSeProponeSuDireccion() {
        abrirFormulario()
        // Ana (primera de la lista) tiene dirección registrada.
        compose.assertCampoEs("campo_direccion", "Av. Providencia 1234, Santiago")
    }

    // ---------------------------------------------------------------- editar y eliminar

    @Test
    fun editarUnPedidoCambiaSusDatosYReprogramaLaEntrega() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_editar_2").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Editar pedido #2").assertIsDisplayed()
        compose.onNodeWithText("Cliente: Luis Soto").assertIsDisplayed()

        compose.onNodeWithTag("campo_direccion").performTextReplacement("Nueva Calle 456")
        compose.onNodeWithTag("campo_cantidad").performTextReplacement("3")
        compose.onNodeWithTag("chip_tamano_FAMILIAR").performClick()
        compose.onNodeWithTag("campo_minutos").performTextReplacement("10")
        compose.onNodeWithTag("btn_registrar_pedido").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #2 actualizado").assertIsDisplayed()
        val p = app.repositorio.buscarPedido(2)!!
        assertEquals("Nueva Calle 456", p.direccion)
        assertEquals(TamanoPizza.FAMILIAR, p.tamano)
        assertEquals(3, p.items.first().cantidad)
        assertTrue(p.items.any { it.producto.nombre.startsWith("Coca") })   // se conservan las bebidas
        assertTrue(app.repositorio.datos.value.historial.any { it.tipo == TipoEvento.PEDIDO_EDITADO && it.pedidoId == 2 })
    }

    @Test
    fun editarSinTocarElPlazoLoDejaIgualYCancelarLaEdicionNoGuardaNada() {
        lanzar<PedidosActivity>(compose)
        val antes = app.repositorio.buscarPedido(2)!!
        compose.onNodeWithTag("btn_editar_2").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("campo_direccion").performTextReplacement("Otra Calle 99")
        compose.onNodeWithTag("btn_cancelar_edicion").performClick()
        compose.waitForIdle()

        assertEquals(antes, app.repositorio.buscarPedido(2))
        compose.onNodeWithTag("formulario_pedido").assertDoesNotExist()
    }

    @Test
    fun unPedidoTerminadoNoSePuedeEditar() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_editar_1").assertIsNotEnabled()
    }

    @Test
    fun eliminarPideConfirmacionYNoElimina_SiSeDice_No() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_eliminar_2").performClick()
        compose.onNodeWithText("Eliminar pedido #2").assertIsDisplayed()
        compose.onNodeWithText("No").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Eliminar pedido #2").assertDoesNotExist()
        assertNotNull(app.repositorio.buscarPedido(2))
    }

    @Test
    fun eliminarConConfirmacionQuitaElPedidoDeLaListaYDejaConstancia() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_eliminar_2").performClick()
        compose.onNodeWithTag("btn_confirmar_eliminar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #2 eliminado").assertIsDisplayed()
        compose.onNodeWithTag("pedido_2").assertDoesNotExist()
        assertNull(app.repositorio.buscarPedido(2))
        assertTrue(app.repositorio.datos.value.historial.any { it.tipo == TipoEvento.PEDIDO_ELIMINADO && it.pedidoId == 2 })
    }

    // ---------------------------------------------------------------- estados

    @Test
    fun cadaTarjetaMuestraClienteEstadoEntregaTotalYAcciones() {
        lanzar<PedidosActivity>(compose)
        compose.assertTarjetaContiene("pedido_2", "Luis Soto", "Total: \$15.570", "Tocar el timbre dos veces", "Llega en", "1 × Pizza Pepperoni (Mediana)")
        compose.onNodeWithTag("estado_2").assertTextEquals("En preparación")
        compose.onNodeWithTag("btn_actualizar_2").assertIsEnabled()
        compose.onNodeWithText("Pasar a: Listo para despacho").assertIsDisplayed()
    }

    @Test
    fun actualizarAvanzaElPedidoPorTodoElFlujoYAsignaRepartidor() {
        lanzar<PedidosActivity>(compose)
        listOf("Listo para despacho", "En camino", "Entregado").forEach { etiqueta ->
            compose.onNodeWithTag("btn_actualizar_2").performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("estado_2").assertTextEquals(etiqueta)
        }
        assertNotNull(app.repositorio.buscarPedido(2)!!.repartidor)
        compose.onNodeWithTag("btn_actualizar_2").assertIsNotEnabled()
        compose.onNodeWithTag("btn_cancelar_2").assertIsNotEnabled()
        compose.onNodeWithTag("btn_editar_2").assertIsNotEnabled()
    }

    @Test
    fun cancelarPideConfirmacionYNoCancelaSiSeDice_No() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_cancelar_2").performClick()
        compose.onNodeWithText("Cancelar pedido #2").assertIsDisplayed()
        compose.onNodeWithText("No").performClick()
        compose.waitForIdle()
        assertEquals(EstadoPedido.EN_PREPARACION, app.repositorio.buscarPedido(2)!!.estado)
    }

    @Test
    fun cancelarConConfirmacionMarcaElPedidoCancelado() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_cancelar_2").performClick()
        compose.onNodeWithTag("btn_confirmar_cancelar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Pedido #2 cancelado").assertIsDisplayed()
        compose.onNodeWithTag("estado_2").assertTextEquals("Cancelado")
        compose.onNodeWithTag("btn_actualizar_2").assertIsNotEnabled()
    }

    @Test
    fun unPedidoEntregadoNoSePuedeActualizarNiCancelar() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("estado_1").assertTextEquals("Entregado")
        compose.onNodeWithTag("btn_actualizar_1").assertIsNotEnabled()
        compose.onNodeWithTag("btn_cancelar_1").assertIsNotEnabled()
    }

    @Test
    fun despacharSinRepartidoresLibresMuestraElMotivoYNoCambiaElEstado() {
        runBlocking {
            repeat(3) {
                val id = app.repositorio.registrarPedido("ana.perez@duoc.cl", 1, 1, "Av. Siempre Viva 742").getOrThrow().id
                repeat(2) { app.repositorio.avanzarEstado(id).getOrThrow() }
            }
        }
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_actualizar_2").performClick() // LISTO
        compose.waitForIdle()
        compose.onNodeWithTag("btn_actualizar_2").performClick() // sin repartidores
        compose.waitForIdle()

        compose.onNodeWithText("No hay repartidores disponibles").assertIsDisplayed()
        compose.onNodeWithTag("estado_2").assertTextEquals("Listo para despacho")
    }

    // ---------------------------------------------------------------- filtros, categorías y orden

    @Test
    fun lasCategoriasPorEstadoMuestranSuCantidadYFiltran() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithText("Entregado (1)").assertIsDisplayed()
        compose.onNodeWithText("En preparación (1)").assertIsDisplayed()
        compose.onNodeWithText("En camino (0)").assertIsDisplayed()

        compose.onNodeWithTag("chip_estado_ENTREGADO").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("pedido_1").assertIsDisplayed()
        compose.onNodeWithTag("pedido_2").assertDoesNotExist()
        compose.onNodeWithText("Pedidos (1 de 2)").assertIsDisplayed()

        // Se pueden combinar varias categorías.
        compose.onNodeWithTag("chip_estado_EN_PREPARACION").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("pedido_2").assertIsDisplayed()
    }

    @Test
    fun laBusquedaFiltraPorClienteIgnorandoTildesYSePuedeLimpiar() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("campo_busqueda").performTextInput("nunoa")   // dirección "Ñuñoa" del pedido #2
        compose.waitForIdle()
        compose.onNodeWithTag("pedido_2").assertIsDisplayed()
        compose.onNodeWithTag("pedido_1").assertDoesNotExist()

        compose.onNodeWithTag("btn_limpiar_filtros").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("pedido_1").assertIsDisplayed()
        compose.onNodeWithTag("pedido_2").assertIsDisplayed()
    }

    @Test
    fun unaBusquedaSinResultadosLoInformaYOfreceLimpiar() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("campo_busqueda").performTextInput("zzzz")
        compose.waitForIdle()
        compose.onNodeWithTag("sin_resultados").assertIsDisplayed()
        compose.onNodeWithTag("btn_borrar_busqueda").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sin_resultados").assertDoesNotExist()
    }

    @Test
    fun ordenarPorTotalCambiaElOrdenDeLaLista() {
        lanzar<PedidosActivity>(compose)
        // Por defecto: más recientes primero (#2 antes que #1).
        assertTrue(top("pedido_2") < top("pedido_1"))

        compose.onNodeWithTag("selector_orden").performClick()
        compose.onNodeWithText("Mayor total").performClick()
        compose.waitForIdle()
        // Total #1 = 2 familiares (≈ $25.172) > #2 ($15.570).
        assertTrue(top("pedido_1") < top("pedido_2"))

        compose.onNodeWithTag("selector_orden").performClick()
        compose.onNodeWithText("Menor total").performClick()
        compose.waitForIdle()
        assertTrue(top("pedido_2") < top("pedido_1"))
    }

    @Test
    fun filtrarPorRepartidorMuestraSoloSusPedidos() {
        runBlocking {
            app.repositorio.asignarRepartidor(2, 2).getOrThrow()   // Camila Vera
        }
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("selector_filtro_repartidor").performClick()
        compose.onNodeWithText("Camila Vera").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("pedido_2").assertIsDisplayed()
        compose.onNodeWithTag("pedido_1").assertDoesNotExist()
    }

    @Test
    fun laListaSeActualizaEnTiempoRealCuandoOtroComponenteCambiaUnPedido() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("estado_2").assertTextEquals("En preparación")

        // Un cambio hecho fuera de la pantalla (p. ej. el Service o el Receiver) se refleja sin recargar.
        runBlocking { app.repositorio.avanzarEstado(2).getOrThrow() }
        compose.waitForIdle()

        compose.onNodeWithTag("estado_2").assertTextEquals("Listo para despacho")
    }
}
