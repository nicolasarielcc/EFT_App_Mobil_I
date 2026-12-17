package com.nicolasariel.pizzeria

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Autenticación (EFT, Paso 1): inicio de sesión, fallos, bloqueo, recuperación y guardia de acceso. */
@RunWith(AndroidJUnit4::class)
class AccesoUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val notificaciones get() = shadowOf(app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)

    private fun ingresar(correo: String, clave: String) {
        compose.onNodeWithTag("campo_correo").performTextReplacement(correo)
        compose.onNodeWithTag("campo_clave").performTextReplacement(clave)
        compose.onNodeWithTag("btn_ingresar").performClick()
    }

    private fun esperar(condicion: () -> Boolean) {
        compose.waitUntil(timeoutMillis = 10_000) { condicion() }
        compose.waitForIdle()
    }

    // ---------------------------------------------------------------- inicio de sesión

    @Test
    fun elPersonalIngresaYVaALaPantallaPrincipal() {
        val escenario = lanzar<LoginActivity>(compose)
        ingresar("admin@pizzeria.cl", "Pizza2026!")
        esperar { app.sesion.actual != null }

        assertEquals("Administrador", app.sesion.actual!!.nombre)
        assertEquals(MainActivity::class.java.name, escenario.siguienteIntent()!!.component!!.className)
        assertTrue(app.repositorio.datos.value.historial.any { it.descripcion.startsWith("Inicio de sesión: Administrador") })
    }

    @Test
    fun unClienteIngresaYVaAlPortal() {
        val escenario = lanzar<LoginActivity>(compose)
        ingresar("ana.perez@duoc.cl", "Cliente2026")
        esperar { app.sesion.actual != null }

        assertEquals(PortalClienteActivity::class.java.name, escenario.siguienteIntent()!!.component!!.className)
    }

    @Test
    fun elBotonIngresarSeHabilitaSoloConCorreoValidoYClave() {
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_ingresar").assertIsNotEnabled()

        compose.onNodeWithTag("campo_correo").performTextInput("admin@")
        compose.onNodeWithText("Usa el formato nombre@dominio.cl").assertIsDisplayed()
        compose.onNodeWithTag("campo_clave").performTextInput("x")
        compose.onNodeWithTag("btn_ingresar").assertIsNotEnabled()

        compose.onNodeWithTag("campo_correo").performTextReplacement("admin@pizzeria.cl")
        compose.onNodeWithTag("btn_ingresar").assertIsEnabled()
    }

    @Test
    fun credencialesIncorrectasMuestranUnMensajeGenericoYNoNavegan() {
        val escenario = lanzar<LoginActivity>(compose)
        ingresar("admin@pizzeria.cl", "ClaveMala1")
        esperar { runCatching { compose.onNodeWithTag("error_acceso").assertIsDisplayed() }.isSuccess }

        compose.onNodeWithText("Correo o contraseña incorrectos").assertIsDisplayed()
        assertNull(app.sesion.actual)
        // Solo pudo lanzarse el diálogo de permisos del sistema; ninguna pantalla protegida.
        val protegidas = setOf(MainActivity::class.java.name, PortalClienteActivity::class.java.name)
        assertTrue(generateSequence { escenario.siguienteIntent() }.none { it.component?.className in protegidas })
    }

    @Test
    fun unCorreoInexistenteDaElMismoMensajeQueUnaClaveErronea() {
        lanzar<LoginActivity>(compose)
        ingresar("nadie@pizzeria.cl", "ClaveMala1")
        esperar { runCatching { compose.onNodeWithTag("error_acceso").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Correo o contraseña incorrectos").assertIsDisplayed()
    }

    @Test
    fun tresIntentosFallidosBloqueanLaCuentaTemporalmente() {
        lanzar<LoginActivity>(compose)
        repeat(3) {
            ingresar("admin@pizzeria.cl", "ClaveMala$it")
            compose.waitForIdle()
        }
        compose.onNodeWithText("Demasiados intentos fallidos", substring = true).assertIsDisplayed()

        // Aun con la clave correcta, la cuenta sigue bloqueada.
        ingresar("admin@pizzeria.cl", "Pizza2026!")
        esperar { runCatching { compose.onNodeWithTag("btn_ingresar").assertIsEnabled() }.isSuccess }
        assertNull(app.sesion.actual)
    }

    @Test
    fun laClaveSePuedeMostrarYOcultar() {
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("campo_clave_ver").assertIsDisplayed()
        compose.onNodeWithText("Mostrar").assertIsDisplayed()
        compose.onNodeWithTag("campo_clave_ver").performClick()
        compose.onNodeWithText("Ocultar").assertIsDisplayed()
    }

    @Test
    fun lasCuentasDePruebaSeMuestranBajoDemanda() {
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("cuentas_prueba").assertDoesNotExist()
        compose.onNodeWithTag("btn_cuentas_prueba").performClick()
        compose.onNodeWithText("Personal: admin@pizzeria.cl · Pizza2026!").assertIsDisplayed()
    }

    // ---------------------------------------------------------------- recuperación de contraseña

    private fun codigoNotificado(): String {
        val texto = notificaciones.getNotification(Notificaciones.ID_CODIGO)!!.extras.getString("android.text")!!
        return Regex("\\d{6}").find(texto)!!.value
    }

    @Test
    fun recuperarContrasenaDeExtremoAExtremo() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        lanzar<LoginActivity>(compose)

        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("ana.perez@duoc.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        esperar { runCatching { compose.onNodeWithTag("campo_codigo").assertIsDisplayed() }.isSuccess }

        // El código llegó como notificación y la pantalla no lo revela.
        assertNotNull(notificaciones.getNotification(Notificaciones.ID_CODIGO))
        compose.onNodeWithTag("codigo_demo").assertDoesNotExist()
        val codigo = codigoNotificado()

        compose.onNodeWithTag("campo_codigo").performTextInput(codigo)
        compose.onNodeWithTag("campo_clave_nueva").performTextInput("Nueva2026x")
        compose.onNodeWithTag("campo_clave_repetida").performTextInput("Nueva2026x")
        compose.onNodeWithTag("btn_cambiar_clave").assertIsEnabled()
        compose.onNodeWithTag("btn_cambiar_clave").performClick()
        esperar { runCatching { compose.onNodeWithTag("info_acceso").assertIsDisplayed() }.isSuccess }

        compose.onNodeWithText("Contraseña actualizada. Ya puedes iniciar sesión.").assertIsDisplayed()
        runBlocking {
            assertTrue(app.usuarios.autenticar("ana.perez@duoc.cl", "Nueva2026x").isSuccess)
            assertTrue(app.usuarios.autenticar("ana.perez@duoc.cl", "Cliente2026").isFailure)
        }
    }

    @Test
    fun sinPermisoDeNotificacionesElCodigoSeMuestraEnPantallaModoDemostracion() {
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("ana.perez@duoc.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        esperar { runCatching { compose.onNodeWithTag("codigo_demo").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Modo demostración (sin servidor de correo)").assertIsDisplayed()
    }

    @Test
    fun unCorreoInexistenteRecibeLaMismaRespuestaQueUnoReal() {
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("nadie@pizzeria.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        esperar { runCatching { compose.onNodeWithTag("campo_codigo").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithTag("info_recuperacion").assertIsDisplayed()
        compose.onNodeWithTag("codigo_demo").assertDoesNotExist()
        assertNull(notificaciones.getNotification(Notificaciones.ID_CODIGO))
    }

    @Test
    fun elFormularioMuestraEnVivoQueRequisitosDeLaClaveFaltan() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("ana.perez@duoc.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        esperar { runCatching { compose.onNodeWithTag("campo_codigo").assertIsDisplayed() }.isSuccess }

        compose.onNodeWithTag("campo_codigo").performTextInput(codigoNotificado())
        compose.onNodeWithTag("campo_clave_nueva").performTextInput("corta")
        compose.onNodeWithTag("campo_clave_repetida").performTextInput("corta")
        compose.onNodeWithTag("btn_cambiar_clave").assertIsNotEnabled()
        compose.onNodeWithTag("requisitos_clave").assertIsDisplayed()

        compose.onNodeWithTag("campo_clave_nueva").performTextReplacement("Segura2026")
        compose.onNodeWithTag("btn_cambiar_clave").assertIsNotEnabled() // aún no coinciden
        compose.onNodeWithTag("campo_clave_repetida").performTextReplacement("Segura2026")
        compose.onNodeWithTag("btn_cambiar_clave").assertIsEnabled()
    }

    @Test
    fun unCodigoIncorrectoMuestraLosIntentosRestantes() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        lanzar<LoginActivity>(compose)
        compose.onNodeWithTag("btn_olvide_clave").performClick()
        compose.onNodeWithTag("campo_correo_recuperacion").performTextInput("ana.perez@duoc.cl")
        compose.onNodeWithTag("btn_enviar_codigo").performClick()
        esperar { runCatching { compose.onNodeWithTag("campo_codigo").assertIsDisplayed() }.isSuccess }

        val real = codigoNotificado()
        val falso = if (real == "000000") "111111" else "000000"
        compose.onNodeWithTag("campo_codigo").performTextInput(falso)
        compose.onNodeWithTag("campo_clave_nueva").performTextInput("Segura2026")
        compose.onNodeWithTag("campo_clave_repetida").performTextInput("Segura2026")
        compose.onNodeWithTag("btn_cambiar_clave").performClick()
        esperar { runCatching { compose.onNodeWithTag("error_acceso").assertIsDisplayed() }.isSuccess }
        compose.onNodeWithText("Código incorrecto. Intentos restantes: 2").assertIsDisplayed()
    }

    // ---------------------------------------------------------------- guardia de acceso

    @Test
    fun sinSesionCualquierPantallaProtegidaLlevaAlAcceso() {
        listOf(
            intentQueLanzaAlCrear<MainActivity>(),
            intentQueLanzaAlCrear<PedidosActivity>(),
            intentQueLanzaAlCrear<ClientesActivity>(),
            intentQueLanzaAlCrear<RepartidoresActivity>(),
            intentQueLanzaAlCrear<HistorialActivity>(),
            intentQueLanzaAlCrear<PortalClienteActivity>()
        ).forEach { assertEquals(LoginActivity::class.java.name, it!!.component!!.className) }
    }

    @Test
    fun unClienteNoPuedeAbrirPantallasDelPersonal() {
        app.ingresarComoCliente()
        listOf(
            intentQueLanzaAlCrear<MainActivity>(),
            intentQueLanzaAlCrear<PedidosActivity>(),
            intentQueLanzaAlCrear<ClientesActivity>(),
            intentQueLanzaAlCrear<RepartidoresActivity>(),
            intentQueLanzaAlCrear<HistorialActivity>()
        ).forEach { assertEquals(PortalClienteActivity::class.java.name, it!!.component!!.className) }
    }

    @Test
    fun elPersonalNoUsaElPortalDelCliente() {
        app.ingresarComoPersonal()
        assertEquals(MainActivity::class.java.name, intentQueLanzaAlCrear<PortalClienteActivity>()!!.component!!.className)
    }

    @Test
    fun cerrarSesionVuelveAlAccesoYQuedaEnElHistorial() {
        app.ingresarComoPersonal()
        val escenario = lanzar<MainActivity>(compose)
        compose.onNodeWithTag("btn_cerrar_sesion").performClick()
        compose.waitForIdle()

        assertNull(app.sesion.actual)
        val intents = generateSequence { escenario.siguienteIntent() }.toList()
        assertTrue(intents.any { it.component?.className == LoginActivity::class.java.name })
        assertTrue(app.repositorio.datos.value.historial.any { it.descripcion.startsWith("Cierre de sesión") })
    }

    @Test
    fun unEnlaceExternoSinSesionSeConservaParaDespuesDelAcceso() {
        val enlace = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("pizzeria://pedido/2"))
            .setClassName(app, PedidoDetalleActivity::class.java.name)
        val login = intentQueLanzaAlCrear<PedidoDetalleActivity>(enlace)!!

        assertEquals(LoginActivity::class.java.name, login.component!!.className)
        val posterior = login.getParcelableExtra(LoginActivity.EXTRA_DESTINO_POSTERIOR, android.content.Intent::class.java)
        assertEquals("pizzeria://pedido/2", posterior!!.dataString)
    }
}
