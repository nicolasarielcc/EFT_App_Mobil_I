package com.nicolasariel.pizzeria.receptor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.core.content.ContextCompat
import com.nicolasariel.pizzeria.PizzeriaApp
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.utilidades.debeSincronizar

/**
 * Broadcast Receiver que responde a un evento del sistema: cuando el dispositivo **se conecta a
 * una red Wi-Fi** sincroniza los pedidos y muestra una alerta.
 *
 * Escucha `CONNECTIVITY_ACTION` mediante un [IntentFilter]. Se registra dinámicamente (en
 * [PizzeriaApp]) porque Android no entrega los cambios de conectividad a receivers declarados
 * solo en el manifest. Requiere el permiso `ACCESS_NETWORK_STATE`.
 */
@Suppress("DEPRECATION") // CONNECTIVITY_ACTION sigue entregándose a receivers registrados en tiempo de ejecución
class ConectividadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ConnectivityManager.CONNECTIVITY_ACTION) return

        val wifiAhora = detectorWifi(context)
        val wifiAntes = wifiAnterior
        wifiAnterior = wifiAhora

        if (debeSincronizar(wifiAntes, wifiAhora)) {
            val activos = (context.applicationContext as PizzeriaApp).repositorio.sincronizarPedidos()
            val publicada = Notificaciones.alertaSincronizacion(context, activos)
            Log.i(TAG, "Wi-Fi conectado: $activos pedidos activos sincronizados (alerta: $publicada)")
        }
    }

    companion object {
        private const val TAG = "ConectividadReceiver"

        /** Estado de Wi-Fi visto en el último evento; permite detectar la *transición* a conectado. */
        @Volatile
        var wifiAnterior: Boolean = false

        /** Indica si hay una red Wi-Fi activa. Reemplazable en pruebas. */
        @Volatile
        var detectorWifi: (Context) -> Boolean = ::estaEnWifi

        /** Filtro con el evento del sistema al que reacciona el receiver. */
        @Suppress("DEPRECATION")
        fun filtro(): IntentFilter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)

        fun registrar(context: Context): ConectividadReceiver {
            val receiver = ConectividadReceiver()
            wifiAnterior = detectorWifi(context)
            ContextCompat.registerReceiver(context, receiver, filtro(), ContextCompat.RECEIVER_NOT_EXPORTED)
            return receiver
        }

        fun estaEnWifi(context: Context): Boolean {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val capacidades = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }
}
