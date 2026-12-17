package com.nicolasariel.pizzeria

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/** Notificaciones automáticas (EFT, Paso 4): Service ↔ repositorio ↔ notificaciones del sistema, por rol. */
@RunWith(AndroidJUnit4::class)
class SeguimientoPedidosServiceTest {

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val notificaciones get() = shadowOf(app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
    private val intervaloOriginal = SeguimientoPedidosService.intervaloMs

    @Before
    fun permitir() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun restaurar() {
        SeguimientoPedidosService.intervaloMs = intervaloOriginal
    }

    private fun iniciarServicio() = Robolectric
        .buildService(SeguimientoPedidosService::class.java, Intent(app, SeguimientoPedidosService::class.java))
        .create()
        .startCommand(0, 1)

    private fun titulos(): List<String> = notificaciones.allNotifications.mapNotNull { it.extras.getString(Notification.EXTRA_TITLE) }

    private fun nuevoPedidoDeAna(minutos: Int = 30) = runBlocking {
        app.repositorio.registrarPedido(SolicitudPedido("ana.perez@duoc.cl", 1, 1, "Av. Siempre Viva 742", minutosEntrega = minutos)).getOrThrow()
    }

    private fun avanzar(id: Int, veces: Int) = runBlocking { repeat(veces) { app.repositorio.avanzarEstado(id).getOrThrow() } }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 5_000
        while (!condicion() && System.currentTimeMillis() < limite) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
    }

    @Test
    fun arrancaEnPrimerPlanoConSuNotificacionPermanenteYTipoDataSync() {
        val controlador = iniciarServicio()
        val sombra = shadowOf(controlador.get())

        assertEquals(Notificaciones.ID_SERVICIO, sombra.lastForegroundNotificationId)
        assertEquals(Notificaciones.CANAL_SEGUIMIENTO, sombra.lastForegroundNotification.channelId)
        assertTrue(SeguimientoPedidosService.activo.value)
        controlador.destroy()
    }

    @Test
    fun elClienteRecibeAvisoCuandoSuPedidoVaEnCaminoYCuandoLlega() {
        app.ingresarComoCliente()   // Ana
        val controlador = iniciarServicio()
        val pedido = nuevoPedidoDeAna()

        avanzar(pedido.id, 1)   // LISTO: sin aviso
        assertTrue("LISTO no debe notificar", titulos().none { it.contains("#${pedido.id}") })

        avanzar(pedido.id, 1)   // EN_CAMINO
        assertTrue(titulos().contains("Tu pedido #${pedido.id} está en camino"))
        val enCamino = notificaciones.allNotifications.first { it.extras.getString(Notification.EXTRA_TITLE)!!.contains("en camino") }
        assertEquals(Notificaciones.CANAL_ALERTAS, enCamino.channelId)
        assertTrue(enCamino.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("Diego Rojas"))

        avanzar(pedido.id, 1)   // ENTREGADO
        assertTrue(titulos().contains("Tu pedido #${pedido.id} ha llegado"))
        controlador.destroy()
    }

    @Test
    fun elClienteNoRecibeAvisosDePedidosAjenos() {
        app.ingresarComoCliente()   // Ana; el pedido #2 es de Luis
        val controlador = iniciarServicio()
        avanzar(2, 2)

        assertTrue(titulos().none { it.contains("#2") })
        controlador.destroy()
    }

    @Test
    fun elPersonalRecibeLosAvisosDeTodosLosPedidos() {
        app.ingresarComoPersonal()
        val controlador = iniciarServicio()
        avanzar(2, 2)   // pedido de Luis

        assertTrue(titulos().contains("Tu pedido #2 está en camino"))
        controlador.destroy()
    }

    @Test
    fun sinSesionNoSeNotificaNada() {
        val controlador = iniciarServicio()
        avanzar(2, 2)

        assertTrue(titulos().none { it.contains("#2") })
        assertTrue(SeguimientoPedidosService.activo.value)
        controlador.destroy()
    }

    @Test
    fun alTocarLaNotificacionAbreElDetalleConElEnlaceDelPedido() {
        app.ingresarComoCliente()
        val controlador = iniciarServicio()
        val pedido = nuevoPedidoDeAna()
        avanzar(pedido.id, 2)

        val notificacion = notificaciones.allNotifications.first { it.extras.getString(Notification.EXTRA_TITLE)!!.contains("en camino") }
        val intent = shadowOf(notificacion.contentIntent).savedIntent
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(Uri.parse("pizzeria://pedido/${pedido.id}"), intent.data)
        assertEquals(PedidoDetalleActivity::class.java.name, intent.component!!.className)
        controlador.destroy()
    }

    @Test
    fun sinPermisoDeNotificacionesNoPublicaPeroNoFalla() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.ingresarComoCliente()
        val controlador = iniciarServicio()
        val pedido = nuevoPedidoDeAna()
        avanzar(pedido.id, 2)

        assertTrue(titulos().none { it.contains("#${pedido.id}") })
        assertTrue("El servicio debe seguir activo", SeguimientoPedidosService.activo.value)
        controlador.destroy()
    }

    @Test
    fun iniciarDosVecesNoDuplicaLosAvisos() {
        app.ingresarComoCliente()
        val controlador = iniciarServicio()
        controlador.startCommand(0, 2)
        val pedido = nuevoPedidoDeAna()
        avanzar(pedido.id, 2)

        assertEquals(1, titulos().count { it.contains("#${pedido.id} está en camino") })
        controlador.destroy()
    }

    @Test
    fun alDetenerseDejaDeNotificarYSeMarcaInactivo() {
        app.ingresarComoCliente()
        val controlador = iniciarServicio()
        controlador.destroy()
        assertFalse(SeguimientoPedidosService.activo.value)

        val pedido = nuevoPedidoDeAna()
        avanzar(pedido.id, 2)
        assertTrue(titulos().none { it.contains("#${pedido.id}") })
    }

    @Test
    fun laEvaluacionPeriodicaAvisaQueLaEntregaEstaProximaUnaSolaVez() {
        SeguimientoPedidosService.intervaloMs = 50
        app.ingresarComoCliente()
        val pedido = nuevoPedidoDeAna(minutos = 1)   // plazo mínimo: queda "próximo a entregar" al ir en camino
        avanzar(pedido.id, 2)
        val controlador = iniciarServicio()

        esperar { titulos().any { it == "Tu pedido #${pedido.id} está por llegar" } }
        assertTrue(titulos().contains("Tu pedido #${pedido.id} está por llegar"))

        Thread.sleep(300)   // varias evaluaciones más: no debe repetirse
        assertEquals(1, titulos().count { it == "Tu pedido #${pedido.id} está por llegar" })
        controlador.destroy()
    }

    @Test
    fun lasPromocionesDelDiaLlegaAlClienteComoNotificacion() {
        SeguimientoPedidosService.intervaloMs = 50
        app.ingresarComoCliente()
        val promos = app.repositorio.promocionesDeHoy()
        val controlador = iniciarServicio()
        esperar { promos.isEmpty() || titulos().any { t -> promos.any { it.titulo == t } } }

        promos.forEach { assertTrue("Falta la promoción '${it.titulo}'", titulos().contains(it.titulo)) }
        assertNotNull(controlador)
        controlador.destroy()
    }
}
