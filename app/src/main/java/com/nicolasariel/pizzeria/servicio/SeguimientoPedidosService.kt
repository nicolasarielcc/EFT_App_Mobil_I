package com.nicolasariel.pizzeria.servicio

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.nicolasariel.pizzeria.PizzeriaApp
import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Service en primer plano que genera y entrega las **notificaciones automáticas** (EFT, Paso 4):
 *
 * 1. Cada [intervaloMs] evalúa las reglas del `MotorAlertas` (entrega próxima, pedido atrasado,
 *    recordatorio de preparación) y las promociones del día; cada aviso se emite una sola vez.
 * 2. Cada aviso nuevo del repositorio —también los de "en camino" y "entregado" que crea un cambio de
 *    estado— se publica como notificación del sistema.
 *
 * Como en esta versión no hay servidor de mensajería, el servicio entrega en este dispositivo las
 * notificaciones dirigidas a clientes (simula su teléfono); si quien ingresó es un cliente, solo ve las suyas.
 * Al ser un foreground service (tipo `dataSync`, con su notificación permanente) sigue funcionando
 * cuando la app está en segundo plano. Los errores de una notificación no detienen el servicio.
 */
class SeguimientoPedidosService : Service() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var motor: Job? = null
    private var escucha: Job? = null

    // La constante es de API 29; en 26–28 ServiceCompat ignora el tipo, por lo que es seguro usarla.
    @SuppressLint("InlinedApi")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this,
            Notificaciones.ID_SERVICIO,
            Notificaciones.construirServicio(this),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        if (escucha?.isActive != true) {
            val app = application as PizzeriaApp
            val repositorio = app.repositorio
            // Solo se notifican los avisos creados desde que el servicio arrancó.
            var ultimoNotificado = repositorio.datos.value.avisos.maxOfOrNull { it.id } ?: 0

            // Unconfined: la suscripción queda activa de inmediato, sin ventana en la que se pierdan avisos.
            escucha = alcance.launch(Dispatchers.Unconfined) {
                repositorio.datos.collect { datos ->
                    val nuevos = datos.avisos.filter { it.id > ultimoNotificado }.sortedBy { it.id }
                    if (nuevos.isNotEmpty()) ultimoNotificado = nuevos.last().id
                    nuevos.filter { corresponde(app, it) }.forEach { aviso ->
                        try {
                            val publicada = Notificaciones.notificarAviso(this@SeguimientoPedidosService, aviso)
                            Log.i(TAG, "Aviso #${aviso.id} (${aviso.tipo}) para ${aviso.destinatario} (notificación: $publicada)")
                        } catch (e: RuntimeException) {
                            Log.e(TAG, "No se pudo notificar el aviso #${aviso.id}", e)
                        }
                    }
                }
            }
            motor = alcance.launch {
                while (isActive) {
                    try {
                        val nuevos = repositorio.evaluarAlertas()
                        if (nuevos.isNotEmpty()) Log.i(TAG, "Alertas automáticas generadas: ${nuevos.size}")
                    } catch (e: RuntimeException) {
                        Log.e(TAG, "Falló la evaluación de alertas", e)
                    }
                    delay(intervaloMs)
                }
            }
        }
        _activo.value = true
        return START_NOT_STICKY
    }

    /** El personal ve todo; un cliente solo sus avisos y las promociones; sin sesión no se notifica. */
    private fun corresponde(app: PizzeriaApp, aviso: Aviso): Boolean {
        val usuario = app.sesion.actual ?: return false
        return when (usuario.rol) {
            Rol.PERSONAL -> true
            Rol.CLIENTE -> aviso.destinatario == Aviso.DESTINO_TODOS || aviso.destinatario.equals(usuario.correo, ignoreCase = true)
        }
    }

    /** Android 15 limita los servicios `dataSync`; al agotarse el tiempo se detiene limpiamente. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf(startId)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _activo.value = false
        alcance.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SeguimientoPedidos"

        /** Cada cuánto se evalúan las alertas. Visible para que las pruebas lo acorten. */
        @Volatile
        var intervaloMs: Long = 10_000L

        private val _activo = MutableStateFlow(false)

        /** `true` mientras el servicio está en ejecución (lo observa la pantalla principal). */
        val activo: StateFlow<Boolean> = _activo.asStateFlow()

        fun iniciar(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, SeguimientoPedidosService::class.java))
        }

        fun detener(context: Context) {
            context.stopService(Intent(context, SeguimientoPedidosService::class.java))
        }
    }
}
