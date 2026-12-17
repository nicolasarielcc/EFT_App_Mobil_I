package com.nicolasariel.pizzeria

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.receptor.ConectividadReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Integración Broadcast Receiver ↔ repositorio ↔ notificación de alerta. */
@Suppress("DEPRECATION")
@RunWith(AndroidJUnit4::class)
class ConectividadReceiverTest {

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val notificaciones get() = shadowOf(app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
    private fun limpiarNotificaciones() =
        (app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()

    private val receiver = ConectividadReceiver()
    private val evento = Intent(ConnectivityManager.CONNECTIVITY_ACTION)
    private val detectorOriginal = ConectividadReceiver.detectorWifi

    @Before
    fun preparar() {
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        ConectividadReceiver.wifiAnterior = false
    }

    @After
    fun restaurar() {
        ConectividadReceiver.detectorWifi = detectorOriginal
    }

    private fun ultimaSincronizacion() = app.repositorio.resumen().ultimaSincronizacion

    @Test
    fun alConectarseAWifiSincronizaPedidosYMuestraLaAlerta() {
        ConectividadReceiver.detectorWifi = { true }
        assertNull(ultimaSincronizacion())

        receiver.onReceive(app, evento)

        assertNotNull("Debe registrar la hora de sincronización", ultimaSincronizacion())
        val alerta = notificaciones.getNotification(Notificaciones.ID_WIFI)
        assertEquals("Wi-Fi conectado: pedidos sincronizados", alerta.extras.getString("android.title"))
        assertEquals("1 pedido activo sincronizado", alerta.extras.getCharSequence("android.text").toString())
    }

    @Test
    fun noRepiteLaAlertaMientrasSigueEnWifi() {
        ConectividadReceiver.detectorWifi = { true }
        receiver.onReceive(app, evento)
        limpiarNotificaciones()

        receiver.onReceive(app, evento)

        assertEquals(0, notificaciones.size())
    }

    @Test
    fun noHaceNadaSiLaRedNoEsWifi() {
        ConectividadReceiver.detectorWifi = { false }
        receiver.onReceive(app, evento)

        assertEquals(0, notificaciones.size())
        assertNull(ultimaSincronizacion())
    }

    @Test
    fun alertaDeNuevoTrasPerderYRecuperarElWifi() {
        ConectividadReceiver.detectorWifi = { true }
        receiver.onReceive(app, evento)
        ConectividadReceiver.detectorWifi = { false }
        receiver.onReceive(app, evento)
        limpiarNotificaciones()
        ConectividadReceiver.detectorWifi = { true }
        receiver.onReceive(app, evento)

        assertEquals(1, notificaciones.size())
    }

    @Test
    fun ignoraBroadcastsDeOtrasAcciones() {
        ConectividadReceiver.detectorWifi = { true }
        receiver.onReceive(app, Intent(Intent.ACTION_BATTERY_LOW))
        assertEquals(0, notificaciones.size())
    }

    @Test
    fun filtroEscuchaSoloElEventoDeConectividad() {
        val filtro = ConectividadReceiver.filtro()
        assertEquals(1, filtro.countActions())
        assertTrue(filtro.hasAction(ConnectivityManager.CONNECTIVITY_ACTION))
    }

    @Test
    fun recibeElBroadcastDelSistemaATravesDelRegistroDinamicoDeLaApp() {
        ConectividadReceiver.detectorWifi = { true }
        app.sendBroadcast(Intent(ConnectivityManager.CONNECTIVITY_ACTION))
        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull(notificaciones.getNotification(Notificaciones.ID_WIFI))
        assertNotNull(ultimaSincronizacion())
    }
}
