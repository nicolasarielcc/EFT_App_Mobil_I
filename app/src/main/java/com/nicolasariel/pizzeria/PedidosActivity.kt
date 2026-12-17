package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.ui.AccionesPedidos
import com.nicolasariel.pizzeria.ui.Compartir
import com.nicolasariel.pizzeria.ui.PantallaPedidos

/** Gestión de pedidos: alta, edición, eliminación, filtros, estados, compartir y exportar. */
class PedidosActivity : BaseActivity() {

    override val rolRequerido = Rol.PERSONAL

    @Composable
    override fun Contenido() {
        PantallaPedidos(
            estado = vm.estado,
            acciones = AccionesPedidos(
                onRegistrar = { solicitud, alTerminar -> vm.registrarPedido(solicitud, alTerminar) },
                onEditar = { id, edicion, alTerminar -> vm.actualizarPedido(id, edicion, alTerminar) },
                onAvanzar = { vm.avanzarPedido(it.id) },
                onCancelar = { vm.cancelarPedido(it.id) },
                onEliminar = { vm.eliminarPedido(it.id) },
                onCompartir = { Compartir.pedido(this, it) },
                onVerDetalle = { pedido ->
                    abrir(PedidoDetalleActivity::class.java) {
                        putExtra(PedidoDetalleActivity.EXTRA_ID_PEDIDO, pedido.id)
                    }
                },
                onExportarCsv = { Compartir.csv(this, vm.estado.pedidos) }
            ),
            onVolver = ::volver,
            onMensajeMostrado = vm::mensajeMostrado
        )
    }
}
