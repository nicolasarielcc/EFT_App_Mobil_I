package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.ui.AccionesClientes
import com.nicolasariel.pizzeria.ui.PantallaClientes

/** Alta, edición, eliminación y búsqueda de clientes. */
class ClientesActivity : BaseActivity() {

    override val rolRequerido = Rol.PERSONAL

    @Composable
    override fun Contenido() {
        PantallaClientes(
            estado = vm.estado,
            acciones = AccionesClientes(
                onRegistrar = { cliente, alTerminar -> vm.registrarCliente(cliente, alTerminar) },
                onActualizar = { correo, cliente, alTerminar -> vm.actualizarCliente(correo, cliente, alTerminar) },
                onEliminar = { vm.eliminarCliente(it.correo) }
            ),
            onVolver = ::volver,
            onMensajeMostrado = vm::mensajeMostrado
        )
    }
}
