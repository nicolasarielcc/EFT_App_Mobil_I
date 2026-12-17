package com.nicolasariel.pizzeria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EventoHistorial
import com.nicolasariel.pizzeria.datos.modelo.Instantanea
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Repartidor
import com.nicolasariel.pizzeria.datos.modelo.Resumen
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import com.nicolasariel.pizzeria.datos.modelo.resumen
import com.nicolasariel.pizzeria.datos.repositorio.EdicionPedido
import com.nicolasariel.pizzeria.datos.repositorio.PizzeriaRepositorio
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Estado observable de la aplicación. Compose se recompone al cambiar cualquiera de sus campos. */
data class EstadoPizzeria(
    val cargando: Boolean = false,
    val mensajeCarga: String = "",
    /** Mensaje de una sola vez (se muestra en un Snackbar y luego se limpia). */
    val mensaje: String? = null,
    val usuario: Usuario? = null,
    val datos: Instantanea = Instantanea()
) {
    val clientes get() = datos.clientes
    val productos get() = datos.productos
    val pedidos get() = datos.pedidos
    val repartidores get() = datos.repartidores
    val historial get() = datos.historial
    val resumen: Resumen get() = datos.resumen()
    val esPersonal: Boolean get() = usuario?.rol == Rol.PERSONAL

    /** Pedidos que ve el usuario actual: todos para el personal; solo los propios para un cliente. */
    val pedidosVisibles: List<Pedido>
        get() = when (usuario?.rol) {
            Rol.PERSONAL -> pedidos
            Rol.CLIENTE -> pedidos.filter { it.cliente.correo.equals(usuario.correo, ignoreCase = true) }
            null -> emptyList()
        }

    /** Historial que ve el usuario actual (el cliente solo ve lo de sus pedidos). */
    val historialVisible: List<EventoHistorial>
        get() = when (usuario?.rol) {
            Rol.PERSONAL -> historial
            Rol.CLIENTE -> historial.filter { it.clienteCorreo.equals(usuario.correo, ignoreCase = true) }
            null -> emptyList()
        }

    /** Avisos para el usuario actual: los suyos, las promociones (clientes) o las alertas internas (personal). */
    val avisosVisibles: List<Aviso>
        get() = when (usuario?.rol) {
            Rol.PERSONAL -> datos.avisos.filter { it.destinatario == Aviso.DESTINO_PERSONAL }
            Rol.CLIENTE -> datos.avisos.filter {
                it.destinatario == Aviso.DESTINO_TODOS || it.destinatario.equals(usuario.correo, ignoreCase = true)
            }
            null -> emptyList()
        }
}

/**
 * ViewModel de la capa de presentación (MVVM). Expone [estado] a la UI, delega las reglas de negocio
 * al [PizzeriaRepositorio] compartido y **autoriza** cada acción según el rol de la [Sesion].
 *
 * Los datos llegan por el flujo [PizzeriaRepositorio.datos], de modo que la UI se actualiza en tiempo
 * real sin recargas manuales (ni siquiera cuando el cambio lo hace el Service o el Receiver).
 */
class PizzeriaViewModel(
    private val repositorio: PizzeriaRepositorio,
    private val sesion: Sesion = Sesion()
) : ViewModel() {

    var estado by mutableStateOf(
        EstadoPizzeria(usuario = sesion.actual, datos = repositorio.datos.value)
    )
        private set

    private var operacionesEnCurso = 0

    init {
        repositorio.datos.onEach { estado = estado.copy(datos = it) }.launchIn(viewModelScope)
        sesion.usuario.onEach { estado = estado.copy(usuario = it) }.launchIn(viewModelScope)
    }

    // ---------------------------------------------------------------- clientes

    fun registrarCliente(cliente: Cliente, alTerminar: (Result<Unit>) -> Unit = {}) =
        ejecutar("Guardando cliente...", { "Cliente registrado correctamente" }, alTerminar) {
            repositorio.registrarCliente(cliente)
        }

    fun actualizarCliente(correoActual: String, cliente: Cliente, alTerminar: (Result<Unit>) -> Unit = {}) =
        ejecutar("Actualizando cliente...", { "Cliente actualizado" }, alTerminar) {
            repositorio.actualizarCliente(correoActual, cliente)
        }

    fun eliminarCliente(correo: String) =
        ejecutar<Unit>("Eliminando cliente...", { "Cliente eliminado" }) { repositorio.eliminarCliente(correo) }

    // ---------------------------------------------------------------- pedidos

    fun registrarPedido(solicitud: SolicitudPedido, alTerminar: (Result<Pedido>) -> Unit = {}) =
        ejecutar("Registrando pedido...", { "Pedido #${it.id} registrado" }, alTerminar) {
            repositorio.registrarPedido(solicitud)
        }

    fun actualizarPedido(idPedido: Int, edicion: EdicionPedido, alTerminar: (Result<Pedido>) -> Unit = {}) =
        ejecutar("Guardando cambios...", { "Pedido #${it.id} actualizado" }, alTerminar) {
            repositorio.actualizarPedido(idPedido, edicion)
        }

    /** Lleva el pedido al siguiente estado (el repositorio valida y asigna repartidor). */
    fun avanzarPedido(idPedido: Int) =
        ejecutar<Pedido>("Actualizando pedido...", { "Pedido #${it.id}: ${it.estado.etiqueta}" }) {
            repositorio.avanzarEstado(idPedido)
        }

    fun cancelarPedido(idPedido: Int) =
        ejecutar<Pedido>("Cancelando pedido...", { "Pedido #${it.id} cancelado" }) {
            repositorio.cancelarPedido(idPedido)
        }

    fun eliminarPedido(idPedido: Int, alTerminar: (Result<Unit>) -> Unit = {}) =
        ejecutar("Eliminando pedido...", { "Pedido #$idPedido eliminado" }, alTerminar) {
            repositorio.eliminarPedido(idPedido)
        }

    // ---------------------------------------------------------------- repartidores

    fun asignarRepartidor(idPedido: Int, repartidor: Repartidor) =
        ejecutar<Pedido>("Asignando repartidor...", { "Pedido #${it.id} asignado a ${repartidor.nombre}" }) {
            repositorio.asignarRepartidor(idPedido, repartidor.id)
        }

    fun cambiarDisponibilidad(repartidor: Repartidor, disponible: Boolean) =
        ejecutar<Repartidor>("Actualizando repartidor...", {
            "${it.nombre} ahora está ${if (it.disponible) "disponible" else "no disponible"}"
        }) { repositorio.cambiarDisponibilidad(repartidor.id, disponible) }

    // ---------------------------------------------------------------- historial

    fun agregarNota(idPedido: Int, texto: String, alTerminar: (Result<EventoHistorial>) -> Unit = {}) =
        ejecutar("Guardando nota...", { "Nota registrada" }, alTerminar) { repositorio.agregarNota(idPedido, texto) }

    fun editarNota(idEvento: Int, texto: String, alTerminar: (Result<EventoHistorial>) -> Unit = {}) =
        ejecutar("Guardando nota...", { "Nota actualizada" }, alTerminar) { repositorio.editarNota(idEvento, texto) }

    fun eliminarNota(idEvento: Int) =
        ejecutar<Unit>("Eliminando nota...", { "Nota eliminada" }) { repositorio.eliminarNota(idEvento) }

    fun mensajeMostrado() {
        estado = estado.copy(mensaje = null)
    }

    /** Cierra la sesión; las Activities observan [Sesion.usuario] y vuelven al inicio de sesión. */
    fun cerrarSesion() = sesion.cerrar()

    // ---------------------------------------------------------------- internos

    /**
     * Ejecuta una operación del repositorio: exige rol de personal, muestra el indicador de progreso,
     * traduce el resultado en un mensaje para el usuario y **captura cualquier excepción inesperada**
     * para que la aplicación nunca se cierre por un error (EFT, Paso 7).
     */
    private fun <T> ejecutar(
        mensajeCarga: String,
        textoExito: (T) -> String,
        alTerminar: (Result<T>) -> Unit = {},
        operacion: suspend () -> Result<T>
    ) {
        if (!estado.esPersonal) {
            estado = estado.copy(mensaje = "No tienes permiso para realizar esta acción")
            alTerminar(Result.failure(SecurityException("Acción reservada al personal")))
            return
        }
        operacionesEnCurso++
        estado = estado.copy(cargando = true, mensajeCarga = mensajeCarga)
        viewModelScope.launch {
            try {
                val resultado = try {
                    operacion()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
                estado = estado.copy(
                    mensaje = resultado.fold(
                        onSuccess = textoExito,
                        onFailure = { it.message?.takeIf(String::isNotBlank) ?: "Ocurrió un error inesperado. Inténtalo de nuevo" }
                    )
                )
                alTerminar(resultado)
            } finally {
                // Las operaciones no se cancelan entre sí; el indicador se apaga al terminar la última.
                operacionesEnCurso--
                if (operacionesEnCurso == 0) estado = estado.copy(cargando = false)
            }
        }
    }
}

/** Fábrica para crear el ViewModel con el repositorio y la sesión compartidos de la aplicación. */
fun fabricaPizzeriaViewModel(repositorio: PizzeriaRepositorio, sesion: Sesion): ViewModelProvider.Factory =
    viewModelFactory { initializer { PizzeriaViewModel(repositorio, sesion) } }
