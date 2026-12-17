package com.nicolasariel.pizzeria.notificaciones

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nicolasariel.pizzeria.PedidoDetalleActivity
import com.nicolasariel.pizzeria.R
import com.nicolasariel.pizzeria.datos.autenticacion.CodigoRecuperacion
import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.EnlacePedido
import com.nicolasariel.pizzeria.datos.modelo.TipoAviso

/** Canales y notificaciones de la aplicación (servicio en primer plano, avisos automáticos, código de recuperación y Wi-Fi). */
object Notificaciones {

    const val CANAL_SEGUIMIENTO = "seguimiento_pedidos"
    const val CANAL_ALERTAS = "alertas_pedidos"

    const val ID_SERVICIO = 1
    const val ID_WIFI = 2
    const val ID_CODIGO = 3
    private const val BASE_ID_AVISO = 1000

    fun crearCanales(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_SEGUIMIENTO,
                context.getString(R.string.canal_seguimiento_nombre),
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = context.getString(R.string.canal_seguimiento_descripcion) }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CANAL_ALERTAS,
                context.getString(R.string.canal_alertas_nombre),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = context.getString(R.string.canal_alertas_descripcion) }
        )
    }

    /** Notificación permanente que exige Android mientras el servicio corre en primer plano. */
    fun construirServicio(context: Context): Notification =
        NotificationCompat.Builder(context, CANAL_SEGUIMIENTO)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Seguimiento de pedidos activo")
            .setContentText("Te avisaremos cuando un pedido vaya en camino o llegue")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    /**
     * Publica un [Aviso] generado por las reglas automáticas (pedido en camino o entregado, entrega próxima,
     * atraso, recordatorio, promoción). Si el aviso es de un pedido, al tocarlo abre su detalle mediante
     * el enlace `pizzeria://pedido/{id}`; si no, abre la aplicación. Devuelve `true` si se publicó.
     */
    fun notificarAviso(context: Context, aviso: Aviso): Boolean {
        val alTocar = aviso.pedidoId?.let { abrirPedido(context, it) } ?: abrirAplicacion(context)
        return publicar(context, BASE_ID_AVISO + aviso.id, aviso.titulo, aviso.texto, alTocar, importante = aviso.tipo != TipoAviso.PROMOCION)
    }

    /**
     * "Envía" el código de recuperación al usuario. Sin servidor de correo, la app simula el mensaje con una
     * notificación privada (el texto solo se ve con el teléfono desbloqueado). `false` si no se pudo mostrar.
     */
    fun enviarCodigoRecuperacion(context: Context, codigo: CodigoRecuperacion): Boolean {
        if (!puedeNotificar(context)) return false
        val notificacion = NotificationCompat.Builder(context, CANAL_ALERTAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Código de recuperación")
            .setContentText("Tu código es ${codigo.codigo}. Vence en 10 minutos.")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(context, CANAL_ALERTAS)
                    .setSmallIcon(R.drawable.ic_notificacion)
                    .setContentTitle("Código de recuperación recibido")
                    .build()
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // verificado en puedeNotificar()
        NotificationManagerCompat.from(context).notify(ID_CODIGO, notificacion)
        return true
    }

    /** Alerta que muestra el Broadcast Receiver al conectarse a Wi-Fi y sincronizar pedidos. */
    fun alertaSincronizacion(context: Context, pedidosActivos: Int): Boolean = publicar(
        context,
        ID_WIFI,
        "Wi-Fi conectado: pedidos sincronizados",
        "$pedidosActivos ${if (pedidosActivos == 1) "pedido activo sincronizado" else "pedidos activos sincronizados"}",
        null
    )

    /** Intent explícito con enlace de datos, igual al que dispara un enlace externo. */
    fun abrirPedido(context: Context, idPedido: Int): PendingIntent {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(EnlacePedido.construir(idPedido)),
            context,
            PedidoDetalleActivity::class.java
        )
        return PendingIntent.getActivity(
            context,
            idPedido,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /** Abre la aplicación (pantalla de acceso o la última tarea) al tocar un aviso que no es de un pedido. */
    fun abrirAplicacion(context: Context): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun puedeNotificar(context: Context): Boolean {
        val permiso = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permiso && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun publicar(
        context: Context,
        id: Int,
        titulo: String,
        texto: String,
        alTocar: PendingIntent?,
        importante: Boolean = true
    ): Boolean {
        if (!puedeNotificar(context)) return false
        val notificacion = NotificationCompat.Builder(context, CANAL_ALERTAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(if (importante) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { alTocar?.let { setContentIntent(it) } }
            .build()
        @Suppress("MissingPermission") // verificado en puedeNotificar()
        NotificationManagerCompat.from(context).notify(id, notificacion)
        return true
    }
}
