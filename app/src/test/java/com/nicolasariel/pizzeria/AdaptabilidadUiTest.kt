package com.nicolasariel.pizzeria

import android.Manifest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * La UI se adapta al tamaño de pantalla: una columna en teléfonos y dos columnas / botones en fila
 * en pantallas anchas (≥ 720 dp), sin desbordes. Cada prueba fija un tamaño distinto con `@Config`.
 */
@RunWith(AndroidJUnit4::class)
class AdaptabilidadUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Before
    fun permitirNotificacionesEIngresar() {
        val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.ingresarComoPersonal()
    }

    private fun limites(etiqueta: String): DpRect = compose.onNodeWithTag(etiqueta).getBoundsInRoot()

    private fun raiz(): DpRect = compose.onRoot().getBoundsInRoot()

    private fun SemanticsNodeInteraction.visible() = performScrollTo().assertIsDisplayed()

    /** Ningún elemento puede salirse del ancho de la pantalla. */
    private fun assertSinDesborde(vararg etiquetas: String) {
        val ancho = raiz().right
        etiquetas.forEach {
            val b = limites(it)
            assertTrue("$it se sale por la izquierda (${b.left})", b.left >= 0.dp)
            assertTrue("$it se sale por la derecha (${b.right} > $ancho)", b.right <= ancho)
        }
    }

    // ---------------------------------------------------------------- pantalla principal

    private val tagsInicio = arrayOf("logo", "resumen_texto", "switch_servicio", "btn_pedidos", "btn_clientes", "btn_repartidores")

    private fun inicioApilado() {
        lanzar<MainActivity>(compose)
        tagsInicio.forEach { compose.onNodeWithTag(it).performScrollTo() }
        val p = limites("btn_pedidos"); val c = limites("btn_clientes"); val r = limites("btn_repartidores")
        assertTrue("Clientes debe ir bajo Pedidos", c.top >= p.bottom)
        assertTrue("Repartidores debe ir bajo Clientes", r.top >= c.bottom)
        assertEquals("Mismo borde izquierdo", p.left, c.left)
        assertSinDesborde(*tagsInicio)
    }

    private fun inicioEnFila() {
        lanzar<MainActivity>(compose)
        tagsInicio.forEach { compose.onNodeWithTag(it).performScrollTo() }
        val p = limites("btn_pedidos"); val c = limites("btn_clientes"); val r = limites("btn_repartidores")
        assertEquals("Misma fila", p.top, c.top)
        assertEquals("Misma fila", c.top, r.top)
        assertTrue(p.right <= c.left && c.right <= r.left)
        assertSinDesborde(*tagsInicio)
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-port-mdpi")
    fun inicioEnTelefonoPequenoApilaBotonesYSeAlcanzanConScroll() = inicioApilado()

    @Test
    @Config(qualifiers = "w393dp-h851dp-port-xxhdpi")
    fun inicioEnTelefonoApilaLosBotones() = inicioApilado()

    @Test
    @Config(qualifiers = "w851dp-h393dp-land-xxhdpi")
    fun inicioEnTelefonoHorizontalAmplioPoneLosBotonesEnFila() = inicioEnFila()

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun inicioEnTabletVerticalPoneLosBotonesEnFila() = inicioEnFila()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun inicioEnTabletHorizontalPoneLosBotonesEnFila() = inicioEnFila()

    // ---------------------------------------------------------------- pedidos

    private fun pedidosUnaColumna() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("btn_nuevo_pedido").performClick()   // en una columna el formulario se abre a pedido
        compose.waitForIdle()
        compose.onNodeWithTag("campo_direccion").visible()
        val lista = limites("lista_pedidos")
        val campo = limites("campo_direccion")
        assertTrue("El formulario va dentro de la lista (una sola columna)", campo.left >= lista.left && campo.right <= lista.right)
        assertSinDesborde("campo_direccion", "btn_registrar_pedido", "selector_cliente")
    }

    private fun pedidosDosColumnas() {
        lanzar<PedidosActivity>(compose)
        compose.onNodeWithTag("campo_direccion").visible()   // el formulario tiene su propio scroll
        compose.irA("lista_pedidos", "pedido_2")
        compose.onNodeWithTag("pedido_2").assertIsDisplayed() // formulario y listado visibles a la vez
        val formulario = limites("campo_direccion")
        val lista = limites("lista_pedidos")
        assertTrue("Formulario a la izquierda y lista a la derecha", formulario.right <= lista.left)
        assertSinDesborde("campo_direccion", "btn_registrar_pedido", "pedido_2", "btn_actualizar_2", "btn_cancelar_2")
    }

    @Test
    @Config(qualifiers = "w320dp-h470dp-port-mdpi")
    fun pedidosEnTelefonoPequenoUsaUnaColumnaSinDesbordes() = pedidosUnaColumna()

    @Test
    @Config(qualifiers = "w393dp-h851dp-port-xxhdpi")
    fun pedidosEnTelefonoUsaUnaColumnaSinDesbordes() = pedidosUnaColumna()

    @Test
    @Config(qualifiers = "w851dp-h393dp-land-xxhdpi")
    fun pedidosEnTelefonoHorizontalAmploUsaDosColumnas() = pedidosDosColumnas()

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun pedidosEnTabletVerticalUsaDosColumnas() = pedidosDosColumnas()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun pedidosEnTabletHorizontalUsaDosColumnas() = pedidosDosColumnas()

    @Test
    @Config(qualifiers = "w320dp-h470dp-port-mdpi")
    fun lasAccionesDeCadaPedidoCabenEnUnTelefonoPequeno() {
        lanzar<PedidosActivity>(compose)
        compose.irA("lista_pedidos", "btn_actualizar_2")
        assertSinDesborde("btn_actualizar_2", "btn_cancelar_2", "btn_detalle_2", "btn_compartir_2")
        val a = limites("btn_actualizar_2"); val c = limites("btn_cancelar_2")
        assertTrue("Los botones no se superponen", a.right <= c.left)
    }

    // ---------------------------------------------------------------- repartidores y clientes

    @Test
    @Config(qualifiers = "w393dp-h851dp-port-xxhdpi")
    fun repartidoresEnTelefonoSeMuestranEnUnaColumna() {
        lanzar<RepartidoresActivity>(compose)
        val a = limites("repartidor_1"); val b = limites("repartidor_2")
        assertEquals(a.left, b.left)
        assertTrue(b.top >= a.bottom)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun repartidoresEnTabletSeMuestranEnDosColumnas() {
        lanzar<RepartidoresActivity>(compose)
        val a = limites("repartidor_1"); val b = limites("repartidor_2")
        assertEquals("Misma fila", a.top, b.top)
        assertTrue(a.right <= b.left)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun clientesEnTabletMuestraFormularioYListaJuntos() {
        lanzar<ClientesActivity>(compose)
        compose.onNodeWithTag("campo_nombre").assertIsDisplayed()
        compose.onNodeWithTag("cliente_ana.perez@duoc.cl").assertIsDisplayed()
        assertTrue(limites("campo_nombre").right <= limites("lista_clientes").left)
    }

    @Test
    @Config(qualifiers = "w393dp-h851dp-port-night-xxhdpi")
    fun conTemaOscuroDelSistemaLaPantallaSigueMostrandoSusElementos() {
        lanzar<MainActivity>(compose)
        compose.onNodeWithTag("logo").assertIsDisplayed()
        compose.onNodeWithTag("btn_pedidos").assertIsDisplayed()
    }
}
