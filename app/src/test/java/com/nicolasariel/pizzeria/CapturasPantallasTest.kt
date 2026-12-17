package com.nicolasariel.pizzeria

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Genera las capturas de pantalla de `docs/evidencias/` renderizando la UI real con los gráficos nativos de
 * Robolectric (no hay emulador en el entorno de desarrollo). Solo corre si se define `CAPTURAS_DIR`:
 *
 *     CAPTURAS_DIR=docs/evidencias ./gradlew :app:testDebugUnitTest --tests '*CapturasPantallasTest*'
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-port-xxhdpi")
class CapturasPantallasTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val carpeta: File? = System.getenv("CAPTURAS_DIR")?.let(::File)

    private fun requerirCarpeta() {
        assumeTrue("Defina CAPTURAS_DIR para generar capturas", carpeta != null)
        carpeta!!.mkdirs()
    }

    private fun capturar(escenario: ActivityScenario<out Activity>, nombre: String) {
        compose.waitForIdle()
        escenario.onActivity { actividad ->
            val vista = actividad.window.decorView
            val mapa = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
            vista.draw(Canvas(mapa))
            File(carpeta, "$nombre.png").outputStream().use { mapa.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun detalle(id: Int) = lanzar<PedidoDetalleActivity>(
        compose, Intent(app, PedidoDetalleActivity::class.java).putExtra(PedidoDetalleActivity.EXTRA_ID_PEDIDO, id)
    )

    // ---------------------------------------------------------------- acceso

    @Test
    fun acceso() {
        requerirCarpeta()
        val e = lanzar<LoginActivity>(compose)
        capturar(e, "01_acceso")
        compose.onNodeWithTag("btn_cuentas_prueba").performClick()
        capturar(e, "02_acceso_cuentas_de_prueba")
        // Con un campo enfocado el cursor parpadea sin fin y el reloj nunca queda "inactivo": se avanza a mano.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("campo_correo").performTextInput("admin@pizzeria.cl")
        compose.onNodeWithTag("campo_clave").performTextInput("incorrecta")
        compose.onNodeWithTag("btn_ingresar").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("error_acceso")).fetchSemanticsNodes().isNotEmpty() }
        capturar(e, "03_acceso_error_generico")
    }

    @Test
    fun recuperacion() {
        requerirCarpeta()
        val e = lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("admin@pizzeria.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        capturar(e, "04_recuperacion_codigo")
        compose.onNodeWithTag("campo_clave_nueva").performTextInput("abc")
        capturar(e, "05_recuperacion_requisitos_clave")
    }

    // ---------------------------------------------------------------- personal

    @Test
    fun inicioDelPersonal() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        capturar(lanzar<MainActivity>(compose), "06_inicio_personal")
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-port-xxhdpi")
    fun pedidos() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        val e = lanzar<PedidosActivity>(compose)
        capturar(e, "07_pedidos_lista_y_filtros")
        compose.onNodeWithTag("btn_nuevo_pedido").performClick()
        compose.onNodeWithTag("campo_direccion").performTextReplacement("ab")
        capturar(e, "08_pedidos_formulario_validacion")
    }

    @Test
    @Config(qualifiers = "w393dp-h1500dp-port-xxhdpi")
    fun detalle() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        runBlocking { app.repositorio.agregarNota(2, "Cliente pide más servilletas").getOrThrow() }
        capturar(detalle(2), "09_detalle_pedido_historial_y_notas")
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-port-xxhdpi")
    fun clientes() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        capturar(lanzar<ClientesActivity>(compose), "10_clientes")
    }

    @Test
    @Config(qualifiers = "w393dp-h1300dp-port-xxhdpi")
    fun repartidores() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        capturar(lanzar<RepartidoresActivity>(compose), "11_repartidores")
    }

    @Test
    @Config(qualifiers = "w393dp-h1000dp-port-xxhdpi")
    fun historial() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        runBlocking { repeat(2) { app.repositorio.avanzarEstado(2).getOrThrow() } }
        capturar(lanzar<HistorialActivity>(compose), "12_historial_global")
    }

    // ---------------------------------------------------------------- cliente

    @Test
    fun portalDelCliente() {
        requerirCarpeta()
        app.ingresarComoCliente("luis.soto@duoc.cl", "Luis Soto")
        runBlocking { repeat(2) { app.repositorio.avanzarEstado(2).getOrThrow() } }
        val e = lanzar<PortalClienteActivity>(compose)
        capturar(e, "13_portal_cliente_pedidos")
        compose.onNodeWithTag("pestana_1").performClick()
        capturar(e, "14_portal_cliente_historial")
        compose.onNodeWithTag("pestana_2").performClick()
        capturar(e, "15_portal_cliente_avisos_y_promociones")
    }

    // ---------------------------------------------------------------- adaptabilidad

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
    fun tablet() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        capturar(lanzar<PedidosActivity>(compose), "16_tablet_pedidos_dos_columnas")
    }

    @Test
    @Config(qualifiers = "w393dp-h851dp-port-night-xxhdpi")
    fun temaOscuro() {
        requerirCarpeta()
        app.ingresarComoPersonal()
        capturar(lanzar<MainActivity>(compose), "17_tema_oscuro")
    }
}
