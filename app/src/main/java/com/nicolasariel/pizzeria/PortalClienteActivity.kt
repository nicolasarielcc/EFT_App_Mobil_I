package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.ui.PantallaPortalCliente

/**
 * Portal del **cliente**: consulta de sus pedidos, su historial y las promociones. Activa las
 * notificaciones automáticas para recibir los avisos de entrega mientras la aplicación está abierta.
 */
class PortalClienteActivity : BaseActivity() {

    override val rolRequerido = Rol.CLIENTE

    @Composable
    override fun Contenido() {
        val activarServicio = rememberActivadorServicio(this)
        LaunchedEffect(Unit) { activarServicio() }

        // Las promociones dependen de la fecha; se recalculan cuando cambian los avisos.
        val datos by app.repositorio.datos.collectAsState()
        val promociones = remember(datos.avisos) { app.repositorio.promocionesDeHoy() }

        PantallaPortalCliente(
            estado = vm.estado,
            promociones = promociones,
            onVerDetalle = { pedido ->
                abrir(PedidoDetalleActivity::class.java) { putExtra(PedidoDetalleActivity.EXTRA_ID_PEDIDO, pedido.id) }
            },
            onCerrarSesion = ::cerrarSesion,
            onMensajeMostrado = vm::mensajeMostrado
        )
    }
}
