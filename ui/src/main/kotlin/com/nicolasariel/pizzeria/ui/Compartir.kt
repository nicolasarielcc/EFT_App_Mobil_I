package com.nicolasariel.pizzeria.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.PedidosCsv
import com.nicolasariel.pizzeria.datos.modelo.asuntoCompartir
import com.nicolasariel.pizzeria.datos.modelo.textoCompartir
import java.io.File

/** Intents **implícitos** para compartir pedidos con otras aplicaciones (correo, mensajería, etc.). */
object Compartir {

    /** Subcarpeta de `cacheDir` expuesta por el `FileProvider` (ver `res/xml/rutas_exportacion.xml`). */
    const val CARPETA_EXPORTACION = "exportaciones"

    /** Autoridad del `FileProvider` declarada en el manifest de la aplicación. */
    fun autoridadArchivos(context: Context): String = "${context.packageName}.archivos"

    /** Arma el Intent `ACTION_SEND` de texto plano para un pedido (visible para pruebas). */
    fun intentTexto(pedido: Pedido): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, pedido.asuntoCompartir())
        putExtra(Intent.EXTRA_TEXT, pedido.textoCompartir())
    }

    /** Comparte el pedido como texto mediante el selector del sistema. */
    fun pedido(context: Context, pedido: Pedido) {
        lanzar(context, Intent.createChooser(intentTexto(pedido), "Compartir pedido #${pedido.id}"))
    }

    /** Escribe un CSV con los pedidos y lo comparte con permiso temporal de lectura (`FileProvider`). */
    fun csv(context: Context, pedidos: List<Pedido>) {
        val carpeta = File(context.cacheDir, CARPETA_EXPORTACION).apply { mkdirs() }
        val archivo = File.createTempFile("pedidos-", ".csv", carpeta)
        archivo.writeText(PedidosCsv.generar(pedidos))
        val uri = FileProvider.getUriForFile(context, autoridadArchivos(context), archivo)

        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Pedidos de la pizzería")
            clipData = ClipData.newRawUri(archivo.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        lanzar(context, Intent.createChooser(envio, "Exportar pedidos"))
    }

    private fun lanzar(context: Context, intent: Intent) {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una aplicación disponible para compartir", Toast.LENGTH_LONG).show()
        }
    }
}
