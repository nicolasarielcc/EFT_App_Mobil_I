package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService
import com.nicolasariel.pizzeria.ui.AccionesInicio
import com.nicolasariel.pizzeria.ui.PantallaInicio

/** Pantalla principal del **personal**: resumen en vivo y navegación (intents explícitos). */
class MainActivity : BaseActivity() {

    override val rolRequerido = Rol.PERSONAL

    @Composable
    override fun Contenido() {
        val servicioActivo by SeguimientoPedidosService.activo.collectAsState()
        var seguimientoAutomatico by rememberSaveable { mutableStateOf(false) }
        val activarServicio = rememberActivadorServicio(this)

        // Las notificaciones automáticas se activan solas la primera vez que el personal entra.
        LaunchedEffect(Unit) {
            if (!seguimientoAutomatico) {
                seguimientoAutomatico = true
                activarServicio()
            }
        }

        PantallaInicio(
            estado = vm.estado,
            servicioActivo = servicioActivo,
            onCambiarServicio = { activar -> if (activar) activarServicio() else SeguimientoPedidosService.detener(this) },
            acciones = AccionesInicio(
                onIrPedidos = { abrir(PedidosActivity::class.java) },
                onIrClientes = { abrir(ClientesActivity::class.java) },
                onIrRepartidores = { abrir(RepartidoresActivity::class.java) },
                onIrHistorial = { abrir(HistorialActivity::class.java) },
                onCerrarSesion = ::cerrarSesion
            ),
            onMensajeMostrado = vm::mensajeMostrado
        )
    }
}
