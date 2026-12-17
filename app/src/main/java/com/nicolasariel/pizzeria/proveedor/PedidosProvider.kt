package com.nicolasariel.pizzeria.proveedor

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns
import com.nicolasariel.pizzeria.PizzeriaApp
import com.nicolasariel.pizzeria.datos.modelo.Pedido

/** Contrato público del Content Provider: URIs, columnas y tipos MIME. */
object PedidosContract {
    const val PERMISO_LEER = "com.nicolasariel.pizzeria.permission.LEER_PEDIDOS"
    const val RUTA = "pedidos"

    const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.com.nicolasariel.pizzeria.pedido"
    const val TIPO_ITEM = "vnd.android.cursor.item/vnd.com.nicolasariel.pizzeria.pedido"

    const val ID = BaseColumns._ID
    const val CLIENTE = "cliente"
    const val CORREO = "correo"
    const val PRODUCTOS = "productos"
    const val ESTADO = "estado"
    const val TOTAL = "total"
    const val DIRECCION = "direccion"
    const val REPARTIDOR = "repartidor"

    val COLUMNAS = arrayOf(ID, CLIENTE, CORREO, PRODUCTOS, ESTADO, TOTAL, DIRECCION, REPARTIDOR)

    fun autoridad(context: Context): String = "${context.packageName}.pedidos"

    /** `content://<paquete>.pedidos/pedidos` */
    fun uriLista(context: Context): Uri = Uri.parse("content://${autoridad(context)}/$RUTA")
}

/**
 * Content Provider de **solo lectura** que comparte la lista de pedidos con otras aplicaciones
 * (por ejemplo, para exportarla a una herramienta de gestión externa).
 *
 * - `content://…pedidos/pedidos` → todos los pedidos.
 * - `content://…pedidos/pedidos/{id}` → un pedido.
 *
 * El acceso exige el permiso `LEER_PEDIDOS` (`android:readPermission` en el manifest). Las
 * operaciones de escritura no están soportadas.
 */
class PedidosProvider : ContentProvider() {

    private lateinit var coincidencias: UriMatcher

    override fun onCreate(): Boolean {
        val autoridad = PedidosContract.autoridad(context ?: return false)
        coincidencias = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(autoridad, PedidosContract.RUTA, LISTA)
            addURI(autoridad, "${PedidosContract.RUTA}/#", ITEM)
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val contexto = context ?: return null
        val repositorio = (contexto.applicationContext as PizzeriaApp).repositorio

        val pedidos: List<Pedido> = when (coincidencias.match(uri)) {
            LISTA -> repositorio.instantaneaPedidos()
            ITEM -> listOfNotNull(repositorio.buscarPedido(uri.lastPathSegment?.toIntOrNull() ?: -1))
            else -> throw IllegalArgumentException("URI desconocida: $uri")
        }

        val columnas = projection?.map { it }?.toTypedArray() ?: PedidosContract.COLUMNAS
        columnas.forEach {
            require(it in PedidosContract.COLUMNAS) { "Columna desconocida: $it" }
        }

        val cursor = MatrixCursor(columnas, pedidos.size)
        pedidos.forEach { pedido ->
            cursor.addRow(columnas.map { valor(pedido, it) })
        }
        cursor.setNotificationUri(contexto.contentResolver, uri)
        return cursor
    }

    override fun getType(uri: Uri): String = when (coincidencias.match(uri)) {
        LISTA -> PedidosContract.TIPO_LISTA
        ITEM -> PedidosContract.TIPO_ITEM
        else -> throw IllegalArgumentException("URI desconocida: $uri")
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = soloLectura()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()

    private fun soloLectura(): Nothing =
        throw UnsupportedOperationException("El proveedor de pedidos es de solo lectura")

    private fun valor(pedido: Pedido, columna: String): Any? = when (columna) {
        PedidosContract.ID -> pedido.id
        PedidosContract.CLIENTE -> pedido.cliente.nombre
        PedidosContract.CORREO -> pedido.cliente.correo
        PedidosContract.PRODUCTOS -> pedido.items.joinToString(" + ") { "${it.cantidad}x ${it.producto.nombre}" }
        PedidosContract.ESTADO -> pedido.estado.name
        PedidosContract.TOTAL -> pedido.total
        PedidosContract.DIRECCION -> pedido.direccion
        PedidosContract.REPARTIDOR -> pedido.repartidor?.nombre
        else -> null
    }

    private companion object {
        const val LISTA = 1
        const val ITEM = 2
    }
}
