package com.nicolasariel.pizzeria

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.proveedor.PedidosContract
import com.nicolasariel.pizzeria.receptor.ConectividadReceiver
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Verifica que cada componente esté declarado y configurado en el manifest. */
@RunWith(AndroidJUnit4::class)
class ComponentesManifestTest {

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val pm: PackageManager = app.packageManager

    private fun actividad(clase: Class<*>) =
        pm.getActivityInfo(ComponentName(app, clase), PackageManager.GET_META_DATA)

    @Test
    fun todasLasActivitiesEstanDeclaradas() {
        listOf(
            MainActivity::class.java,
            PedidosActivity::class.java,
            ClientesActivity::class.java,
            RepartidoresActivity::class.java,
            HistorialActivity::class.java,
            PortalClienteActivity::class.java,
            LoginActivity::class.java,
            PedidoDetalleActivity::class.java
        ).forEach { assertNotNull(it.simpleName, actividad(it)) }
    }

    @Test
    fun soloAccesoYDetalleEstanExpuestasAOtrasApps() {
        assertTrue(actividad(LoginActivity::class.java).exported)
        assertTrue(actividad(PedidoDetalleActivity::class.java).exported)
        listOf(
            MainActivity::class.java, PedidosActivity::class.java, ClientesActivity::class.java,
            RepartidoresActivity::class.java, HistorialActivity::class.java, PortalClienteActivity::class.java
        ).forEach { assertFalse("${it.simpleName} no debe exportarse", actividad(it).exported) }
    }

    @Test
    fun elAccesoEsLaUnicaPantallaQueSeLanzaDesdeElLauncher() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        val destinos = pm.queryIntentActivities(launcher, 0).map { it.activityInfo.name }
        assertEquals(listOf(LoginActivity::class.java.name), destinos)
    }

    @Test
    fun serviceEsDeSegundoPlanoTipoDataSyncYNoExportado() {
        val info = pm.getServiceInfo(ComponentName(app, SeguimientoPedidosService::class.java), 0)
        assertFalse(info.exported)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, info.foregroundServiceType)
    }

    @Test
    fun contentProviderExigePermisoDeLecturaYEstaExportado() {
        val info = pm.resolveContentProvider(PedidosContract.autoridad(app), 0)!!
        assertTrue(info.exported)
        assertEquals(PedidosContract.PERMISO_LEER, info.readPermission)
        assertEquals(null, info.writePermission)
    }

    @Test
    fun permisoPropioDelProviderEsPeligrosoParaPedirConsentimiento() {
        val permiso = pm.getPermissionInfo(PedidosContract.PERMISO_LEER, 0)
        assertEquals(android.content.pm.PermissionInfo.PROTECTION_DANGEROUS, permiso.protectionLevel and 0xF)
    }

    @Test
    fun fileProviderNoEstaExportadoYConcedePermisosTemporales() {
        val info = pm.resolveContentProvider("${app.packageName}.archivos", 0)!!
        assertFalse(info.exported)
        assertTrue(info.grantUriPermissions)
    }

    @Test
    fun declaraLosPermisosDeServiceNotificacionesYRed() {
        val pedidos = pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions!!.toSet()
        listOf(
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
            "android.permission.POST_NOTIFICATIONS"
        ).forEach { assertTrue("Falta $it", it in pedidos) }
    }

    @Test
    fun enlaceExternoPizzeriaPedidoSeResuelveAlDetalle() {
        val enlace = Intent(Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/2"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val destinos = pm.queryIntentActivities(enlace, 0).map { it.activityInfo.name }
        assertEquals(listOf(PedidoDetalleActivity::class.java.name), destinos)
    }

    @Test
    fun enlacesAjenosNoAbrenLaApp() {
        listOf("pizzeria://cliente/2", "https://pedido/2", "otra://pedido/2").forEach {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(it)).addCategory(Intent.CATEGORY_BROWSABLE)
            assertTrue(it, pm.queryIntentActivities(intent, 0).isEmpty())
        }
    }

    @Test
    fun receiverDeConectividadEstaRegistradoConSuIntentFilter() {
        val registrados = shadowOf(app).registeredReceivers
        val propio = registrados.firstOrNull { it.broadcastReceiver is ConectividadReceiver }
        assertNotNull("El receiver debe registrarse al iniciar la app", propio)
        @Suppress("DEPRECATION")
        assertTrue(propio!!.intentFilter.hasAction(android.net.ConnectivityManager.CONNECTIVITY_ACTION))
    }
}
