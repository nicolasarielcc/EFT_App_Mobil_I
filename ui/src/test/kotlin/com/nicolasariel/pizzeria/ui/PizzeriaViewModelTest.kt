package com.nicolasariel.pizzeria.ui

import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import com.nicolasariel.pizzeria.datos.repositorio.EdicionPedido
import com.nicolasariel.pizzeria.datos.repositorio.PizzeriaRepositorio
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** El ViewModel de gestión: estado en tiempo real, resultados traducidos a mensajes y autorización por rol. */
@OptIn(ExperimentalCoroutinesApi::class)
class PizzeriaViewModelTest {

    private val personal = Usuario("admin@pizzeria.cl", "Administrador", Rol.PERSONAL)
    private val ana = Usuario("ana.perez@duoc.cl", "Ana Pérez", Rol.CLIENTE)
    private val luis = Usuario("luis.soto@duoc.cl", "Luis Soto", Rol.CLIENTE)

    private lateinit var repo: PizzeriaRepositorio
    private lateinit var sesion: Sesion

    private fun vmDe(usuario: Usuario?): PizzeriaViewModel {
        usuario?.let(sesion::iniciar)
        return PizzeriaViewModel(repo, sesion)
    }

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = PizzeriaRepositorio(latenciaMs = 0)
        sesion = Sesion()
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun solicitud(cantidad: Int = 2, direccion: String = "Av. Siempre Viva 742") =
        SolicitudPedido("ana.perez@duoc.cl", 1, cantidad, direccion)

    // ---------------------------------------------------------------- estado

    @Test
    fun elEstadoInicialYaTraeLosDatosDelRepositorio() {
        val e = vmDe(personal).estado
        assertFalse(e.cargando)
        assertEquals(3, e.clientes.size)
        assertEquals(2, e.pedidos.size)
        assertEquals(3, e.repartidores.size)
        assertEquals(1, e.resumen.pedidosActivos)
        assertEquals(personal, e.usuario)
    }

    @Test
    fun elEstadoSigueLosCambiosDelRepositorioSinRecargar() {
        val vm = vmDe(personal)
        // Un cambio hecho por otro componente (Service, Receiver, otra pantalla) llega solo.
        kotlinx.coroutines.runBlocking { repo.avanzarEstado(2).getOrThrow() }
        assertEquals(EstadoPedido.LISTO, vm.estado.pedidos.first { it.id == 2 }.estado)
    }

    @Test
    fun alCerrarSesionElEstadoSeQuedaSinUsuarioYSinDatosVisibles() {
        val vm = vmDe(personal)
        vm.cerrarSesion()
        assertNull(vm.estado.usuario)
        assertTrue(vm.estado.pedidosVisibles.isEmpty())
        assertTrue(vm.estado.historialVisible.isEmpty())
        assertTrue(vm.estado.avisosVisibles.isEmpty())
    }

    // ---------------------------------------------------------------- pedidos

    @Test
    fun registrarPedidoValidoActualizaLaListaYAvisa() {
        val vm = vmDe(personal)
        var resultado: Result<Pedido>? = null
        vm.registrarPedido(solicitud()) { resultado = it }

        assertTrue(resultado!!.isSuccess)
        assertEquals(3, vm.estado.pedidos.size)
        assertEquals("Pedido #3 registrado", vm.estado.mensaje)
        assertFalse(vm.estado.cargando)
    }

    @Test
    fun registrarPedidoInvalidoInformaElErrorYNoAgrega() {
        val vm = vmDe(personal)
        var resultado: Result<Pedido>? = null
        vm.registrarPedido(solicitud(cantidad = 0)) { resultado = it }

        assertTrue(resultado!!.isFailure)
        assertEquals(2, vm.estado.pedidos.size)
        assertEquals(resultado!!.exceptionOrNull()!!.message, vm.estado.mensaje)
        assertFalse(vm.estado.cargando)
    }

    @Test
    fun actualizarPedidoCambiaSusDatos() {
        val vm = vmDe(personal)
        var resultado: Result<Pedido>? = null
        vm.actualizarPedido(2, EdicionPedido("Nueva Calle 456", "", 3, TamanoPizza.FAMILIAR, emptyList())) { resultado = it }

        assertTrue(resultado!!.isSuccess)
        assertEquals("Nueva Calle 456", vm.estado.pedidos.first { it.id == 2 }.direccion)
        assertEquals("Pedido #2 actualizado", vm.estado.mensaje)
    }

    @Test
    fun avanzarPedidoPasaPorTodoElFlujoYAsignaRepartidor() {
        val vm = vmDe(personal)
        repeat(3) { vm.avanzarPedido(2) }

        val p = vm.estado.pedidos.first { it.id == 2 }
        assertEquals(EstadoPedido.ENTREGADO, p.estado)
        assertNotNull(p.repartidor)
    }

    @Test
    fun cancelarYEliminarPedido() {
        val vm = vmDe(personal)
        vm.cancelarPedido(2)
        assertEquals(EstadoPedido.CANCELADO, vm.estado.pedidos.first { it.id == 2 }.estado)

        var resultado: Result<Unit>? = null
        vm.eliminarPedido(2) { resultado = it }
        assertTrue(resultado!!.isSuccess)
        assertTrue(vm.estado.pedidos.none { it.id == 2 })
        assertEquals("Pedido #2 eliminado", vm.estado.mensaje)
    }

    @Test
    fun noSePuedeEliminarUnPedidoInexistente() {
        val vm = vmDe(personal)
        var resultado: Result<Unit>? = null
        vm.eliminarPedido(999) { resultado = it }
        assertTrue(resultado!!.isFailure)
        assertNotNull(vm.estado.mensaje)
    }

    @Test
    fun elMensajeSeLimpiaAlMostrarse() {
        val vm = vmDe(personal)
        vm.registrarPedido(solicitud())
        assertNotNull(vm.estado.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.estado.mensaje)
    }

    // ---------------------------------------------------------------- clientes, repartidores y notas

    @Test
    fun registrarClienteDuplicadoInformaElMotivo() {
        val vm = vmDe(personal)
        val existente = vm.estado.clientes.first()
        var resultado: Result<Unit>? = null
        vm.registrarCliente(existente) { resultado = it }

        assertTrue(resultado!!.isFailure)
        assertEquals(3, vm.estado.clientes.size)
        assertEquals("Ya existe un cliente con ese correo", vm.estado.mensaje)
    }

    @Test
    fun cambiarDisponibilidadActualizaAlRepartidor() {
        val vm = vmDe(personal)
        val diego = vm.estado.repartidores.first { it.id == 1 }
        vm.cambiarDisponibilidad(diego, false)
        assertFalse(vm.estado.repartidores.first { it.id == 1 }.disponible)
    }

    @Test
    fun asignarRepartidorAUnPedido() {
        val vm = vmDe(personal)
        vm.asignarRepartidor(2, vm.estado.repartidores.first { it.id == 2 })
        assertEquals("Camila Vera", vm.estado.pedidos.first { it.id == 2 }.repartidor!!.nombre)
    }

    @Test
    fun lasNotasSePuedenCrearEditarYEliminar() {
        val vm = vmDe(personal)
        var nota: Result<com.nicolasariel.pizzeria.datos.modelo.EventoHistorial>? = null
        vm.agregarNota(2, "Llamar antes de salir") { nota = it }
        val id = nota!!.getOrThrow().id
        assertTrue(vm.estado.historial.any { it.id == id })

        vm.editarNota(id, "Llamar al llegar")
        assertEquals("Llamar al llegar", vm.estado.historial.first { it.id == id }.descripcion)

        vm.eliminarNota(id)
        assertTrue(vm.estado.historial.none { it.id == id })
    }

    // ---------------------------------------------------------------- autorización por rol

    @Test
    fun unClienteNoPuedeEjecutarAccionesDelPersonal() {
        val vm = vmDe(ana)
        var resultado: Result<Pedido>? = null
        vm.registrarPedido(solicitud()) { resultado = it }
        vm.cancelarPedido(1)
        vm.avanzarPedido(2)

        assertTrue(resultado!!.isFailure)
        assertTrue(resultado!!.exceptionOrNull() is SecurityException)
        assertEquals("No tienes permiso para realizar esta acción", vm.estado.mensaje)
        assertEquals(2, repo.datos.value.pedidos.size)
        assertEquals(EstadoPedido.EN_PREPARACION, repo.buscarPedido(2)!!.estado)
    }

    @Test
    fun sinSesionNingunaAccionSeEjecuta() {
        val vm = vmDe(null)
        vm.registrarPedido(solicitud())
        assertEquals(2, repo.datos.value.pedidos.size)
    }

    @Test
    fun unClienteSoloVeSusPedidosSuHistorialYSusAvisos() {
        kotlinx.coroutines.runBlocking { repeat(2) { repo.avanzarEstado(2).getOrThrow() } }   // aviso de Luis
        val vmAna = vmDe(ana)
        assertEquals(listOf(1), vmAna.estado.pedidosVisibles.map { it.id })
        assertTrue(vmAna.estado.historialVisible.all { it.clienteCorreo.equals(ana.correo, ignoreCase = true) })
        assertTrue(vmAna.estado.avisosVisibles.none { it.destinatario.equals(luis.correo, ignoreCase = true) })

        sesion.iniciar(luis)
        assertEquals(listOf(2), vmAna.estado.pedidosVisibles.map { it.id })
        assertTrue(vmAna.estado.avisosVisibles.any { it.destinatario.equals(luis.correo, ignoreCase = true) })
    }

    @Test
    fun elPersonalVeTodoYLasAlertasInternas() {
        val vm = vmDe(personal)
        assertEquals(2, vm.estado.pedidosVisibles.size)
        assertEquals(vm.estado.historial, vm.estado.historialVisible)
        assertTrue(vm.estado.avisosVisibles.all { it.destinatario == com.nicolasariel.pizzeria.datos.modelo.Aviso.DESTINO_PERSONAL })
    }
}
