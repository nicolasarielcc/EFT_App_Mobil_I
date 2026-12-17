package com.nicolasariel.pizzeria

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService

/**
 * Devuelve una función que activa las notificaciones automáticas: pide el permiso `POST_NOTIFICATIONS`
 * (Android 13+) si hace falta y arranca el servicio en primer plano (con o sin permiso concedido).
 */
@Composable
fun rememberActivadorServicio(actividad: ComponentActivity): () -> Unit {
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        SeguimientoPedidosService.iniciar(actividad)
    }
    return remember(actividad) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notificaciones.puedeNotificar(actividad)) {
                pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SeguimientoPedidosService.iniciar(actividad)
            }
        }
    }
}
