package com.nicolasariel.pizzeria

import android.content.ContentUris
import android.content.ContentValues
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nicolasariel.pizzeria.proveedor.PedidosContract
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** Integración Content Provider ↔ repositorio compartido, consultado como lo haría otra app (ContentResolver). */
@RunWith(AndroidJUnit4::class)
class PedidosProviderTest {

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()
    private val resolver = app.contentResolver
    private val lista: Uri = PedidosContract.uriLista(app)

    @Test
    fun listaTodosLosPedidosDelRepositorioDelMasNuevoAlMasAntiguo() {
        resolver.query(lista, null, null, null, null)!!.use { c ->
            assertEquals(PedidosContract.COLUMNAS.toList(), c.columnNames.toList())
            assertEquals(2, c.count)
            c.moveToFirst()
            assertEquals(2, c.getInt(c.getColumnIndexOrThrow(PedidosContract.ID)))
            assertEquals("Luis Soto", c.getString(c.getColumnIndexOrThrow(PedidosContract.CLIENTE)))
            assertEquals("EN_PREPARACION", c.getString(c.getColumnIndexOrThrow(PedidosContract.ESTADO)))
            assertEquals("1x Pizza Pepperoni + 2x Coca-Cola 1.5L", c.getString(c.getColumnIndexOrThrow(PedidosContract.PRODUCTOS)))
            assertEquals(10990 + 2 * 2290, c.getInt(c.getColumnIndexOrThrow(PedidosContract.TOTAL)))
            assertTrue(c.isNull(c.getColumnIndexOrThrow(PedidosContract.REPARTIDOR)))
            c.moveToNext()
            assertEquals("Diego Rojas", c.getString(c.getColumnIndexOrThrow(PedidosContract.REPARTIDOR)))
        }
    }

    @Test
    fun consultaUnPedidoPorSuUri() {
        resolver.query(ContentUris.withAppendedId(lista, 1), null, null, null, null)!!.use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("Ana Pérez", c.getString(c.getColumnIndexOrThrow(PedidosContract.CLIENTE)))
            assertEquals("ENTREGADO", c.getString(c.getColumnIndexOrThrow(PedidosContract.ESTADO)))
        }
    }

    @Test
    fun pedidoInexistenteDevuelveCursorVacio() {
        resolver.query(ContentUris.withAppendedId(lista, 999), null, null, null, null)!!.use {
            assertEquals(0, it.count)
        }
    }

    @Test
    fun respetaLaProyeccionSolicitada() {
        resolver.query(lista, arrayOf(PedidosContract.CLIENTE, PedidosContract.TOTAL), null, null, null)!!.use { c ->
            assertEquals(listOf("cliente", "total"), c.columnNames.toList())
        }
    }

    @Test
    fun rechazaColumnasYUrisDesconocidas() {
        try {
            resolver.query(lista, arrayOf("password"), null, null, null)
            fail("Debió rechazar la columna")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("password"))
        }
        try {
            resolver.query(Uri.parse("content://${PedidosContract.autoridad(app)}/clientes"), null, null, null, null)
            fail("Debió rechazar la URI")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun entregaElTipoMimeSegunLaUri() {
        assertEquals(PedidosContract.TIPO_LISTA, resolver.getType(lista))
        assertEquals(PedidosContract.TIPO_ITEM, resolver.getType(ContentUris.withAppendedId(lista, 1)))
    }

    @Test
    fun esDeSoloLecturaNoPermiteEscribir() {
        listOf<() -> Unit>(
            { resolver.insert(lista, ContentValues()) },
            { resolver.update(lista, ContentValues(), null, null) },
            { resolver.delete(ContentUris.withAppendedId(lista, 1), null, null) }
        ).forEach {
            try {
                it()
                fail("Debió rechazar la escritura")
            } catch (_: UnsupportedOperationException) {
            }
        }
        assertEquals(2, app.repositorio.instantaneaPedidos().size)
    }

    @Test
    fun reflejaLosCambiosHechosPorOtrosComponentes() = runBlocking<Unit> {
        val repo = app.repositorio
        val nuevo = repo.registrarPedido("ana.perez@duoc.cl", 1, 1, "Av. Siempre Viva 742").getOrThrow()
        repo.avanzarEstado(nuevo.id).getOrThrow()

        resolver.query(ContentUris.withAppendedId(lista, nuevo.id.toLong()), null, null, null, null)!!.use { c ->
            c.moveToFirst()
            assertEquals("LISTO", c.getString(c.getColumnIndexOrThrow(PedidosContract.ESTADO)))
            assertEquals("Av. Siempre Viva 742", c.getString(c.getColumnIndexOrThrow(PedidosContract.DIRECCION)))
        }
    }

    @Test
    fun notificaAlosObservadoresCuandoCambiaUnPedido() = runBlocking<Unit> {
        var avisos = 0
        val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { avisos++ }
        }
        resolver.registerContentObserver(lista, true, observador)

        app.repositorio.avanzarEstado(2).getOrThrow()
        // El colector de PizzeriaApp corre en Default: se espera brevemente su notificación.
        val limite = System.currentTimeMillis() + 3000
        while (avisos == 0 && System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        resolver.unregisterContentObserver(observador)
        assertTrue("Debió notificar el cambio (avisos=$avisos)", avisos >= 1)
    }
}
