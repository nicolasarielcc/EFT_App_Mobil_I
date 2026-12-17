package com.nicolasariel.pizzeria

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nicolasariel.pizzeria.datos.modelo.EnlacePedido
import com.nicolasariel.pizzeria.ui.AccionesDetalle
import com.nicolasariel.pizzeria.ui.Compartir
import com.nicolasariel.pizzeria.ui.PantallaDetallePedido

/**
 * Detalle/confirmación de un pedido con su historial. Se abre con un intent explícito (extra [EXTRA_ID_PEDIDO]),
 * desde una notificación o desde un enlace externo `pizzeria://pedido/{id}` (Intent Filter). Requiere sesión:
 * el personal ve cualquier pedido; un cliente solo los suyos.
 */
class PedidoDetalleActivity : BaseActivity() {

    private var idPedido by mutableStateOf<Int?>(null)

    @Composable
    override fun Contenido() {
        if (idPedido == null) idPedido = leerId(intent)
        PantallaDetallePedido(
            idPedido = idPedido,
            estado = vm.estado,
            acciones = AccionesDetalle(
                onCompartir = { Compartir.pedido(this, it) },
                onAvanzar = { vm.avanzarPedido(it.id) },
                onAsignar = { pedido, repartidor -> vm.asignarRepartidor(pedido.id, repartidor) },
                onAgregarNota = { id, texto, alTerminar -> vm.agregarNota(id, texto, alTerminar) },
                onEditarNota = { id, texto, alTerminar -> vm.editarNota(id, texto, alTerminar) },
                onEliminarNota = { vm.eliminarNota(it) }
            ),
            onVolver = ::volver,
            onMensajeMostrado = vm::mensajeMostrado
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        idPedido = leerId(intent)
    }

    /** El id viene del enlace de datos (`pizzeria://pedido/7`) o del extra del intent explícito. */
    private fun leerId(intent: Intent): Int? =
        EnlacePedido.extraerId(intent.dataString)
            ?: intent.getIntExtra(EXTRA_ID_PEDIDO, -1).takeIf { it > 0 }

    companion object {
        const val EXTRA_ID_PEDIDO = "com.nicolasariel.pizzeria.extra.ID_PEDIDO"
    }
}
