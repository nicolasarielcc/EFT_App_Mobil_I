package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.ui.AccionesRepartidores
import com.nicolasariel.pizzeria.ui.PantallaRepartidores

/** Coordinación de entregas: asignación de pedidos, disponibilidad y estado de cada entrega. */
class RepartidoresActivity : BaseActivity() {

    override val rolRequerido = Rol.PERSONAL

    @Composable
    override fun Contenido() {
        PantallaRepartidores(
            estado = vm.estado,
            acciones = AccionesRepartidores(
                onAvanzar = { vm.avanzarPedido(it.id) },
                onAsignar = { pedido, repartidor -> vm.asignarRepartidor(pedido.id, repartidor) },
                onDisponibilidad = { repartidor, disponible -> vm.cambiarDisponibilidad(repartidor, disponible) }
            ),
            onVolver = ::volver,
            onMensajeMostrado = vm::mensajeMostrado
        )
    }
}
