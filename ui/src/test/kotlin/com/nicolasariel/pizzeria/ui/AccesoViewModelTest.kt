package com.nicolasariel.pizzeria.ui

import com.nicolasariel.pizzeria.datos.autenticacion.CodigoRecuperacion
import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorioLocal
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.Usuario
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

/** Flujo de acceso: ingreso, bloqueo, recuperación de contraseña y mensajes genéricos. */
@OptIn(ExperimentalCoroutinesApi::class)
class AccesoViewModelTest {

    private var ahora = 1_000_000L
    private lateinit var usuarios: UsuarioRepositorioLocal
    private lateinit var sesion: Sesion
    private val codigosEntregados = mutableListOf<CodigoRecuperacion>()
    private val ingresos = mutableListOf<Usuario>()
    private var sePudoEntregar = true
    private lateinit var vm: AccesoViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        usuarios = UsuarioRepositorioLocal(
            reloj = { ahora }, latenciaMs = 0, iteraciones = 1000, despachador = Dispatchers.Unconfined
        )
        sesion = Sesion()
        vm = AccesoViewModel(
            usuarios, sesion,
            entregarCodigo = { codigosEntregados += it; sePudoEntregar },
            alIniciarSesion = { ingresos += it }
        )
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun ingresoCorrectoIniciaSesionYAvisa() {
        vm.ingresar("admin@pizzeria.cl", "Pizza2026!")
        val u = vm.estado.usuario
        assertNotNull(u)
        assertEquals(Rol.PERSONAL, u!!.rol)
        assertEquals(u, sesion.actual)
        assertEquals(listOf(u), ingresos)
        assertFalse(vm.estado.validando)
        assertNull(vm.estado.error)
    }

    @Test
    fun unClienteIngresaConSuRolDeCliente() {
        vm.ingresar("ana.perez@duoc.cl", "Cliente2026")
        assertEquals(Rol.CLIENTE, vm.estado.usuario!!.rol)
    }

    @Test
    fun elCorreoNoDistingueMayusculasNiEspacios() {
        vm.ingresar("  ADMIN@Pizzeria.cl ", "Pizza2026!")
        assertNotNull(vm.estado.usuario)
    }

    @Test
    fun claveIncorrectaMuestraUnMensajeGenericoYNoInicia() {
        vm.ingresar("admin@pizzeria.cl", "incorrecta")
        assertNull(vm.estado.usuario)
        assertNull(sesion.actual)
        assertEquals("Correo o contraseña incorrectos", vm.estado.error)
    }

    @Test
    fun uncorreoInexistenteDaElMismoMensajeQueUnaClaveIncorrecta() {
        vm.ingresar("admin@pizzeria.cl", "incorrecta")
        val conocido = vm.estado.error
        vm.limpiarError()
        vm.ingresar("nadie@pizzeria.cl", "incorrecta")
        assertEquals(conocido, vm.estado.error)   // no permite averiguar qué correos existen
    }

    @Test
    fun tresIntentosFallidosBloqueanYLuegoSeLibera() {
        repeat(3) { vm.ingresar("admin@pizzeria.cl", "mala"); vm.limpiarError() }
        vm.ingresar("admin@pizzeria.cl", "Pizza2026!")   // aun con la clave correcta
        assertNull(vm.estado.usuario)
        assertTrue(vm.estado.error!!.startsWith("Demasiados intentos fallidos"))

        ahora += 31_000   // pasa el bloqueo de 30 s
        vm.ingresar("admin@pizzeria.cl", "Pizza2026!")
        assertNotNull(vm.estado.usuario)
    }

    @Test
    fun limpiarErrorQuitaSoloElError() {
        vm.ingresar("admin@pizzeria.cl", "mala")
        assertNotNull(vm.estado.error)
        vm.limpiarError()
        assertNull(vm.estado.error)
    }

    @Test
    fun recuperacionDeExtremoAExtremo() {
        vm.irA(PasoAcceso.SOLICITAR_CODIGO)
        vm.solicitarCodigo("admin@pizzeria.cl")
        assertEquals(PasoAcceso.RESTABLECER, vm.estado.paso)
        assertEquals(1, codigosEntregados.size)
        assertNull(vm.estado.codigoDemo)   // se entregó por notificación

        vm.restablecer(codigosEntregados.single().codigo, "NuevaClave2026")
        assertEquals(PasoAcceso.INGRESO, vm.estado.paso)
        assertEquals("Contraseña actualizada. Ya puedes iniciar sesión.", vm.estado.info)

        vm.ingresar("admin@pizzeria.cl", "Pizza2026!")
        assertNull(vm.estado.usuario)   // la clave antigua ya no sirve
        vm.ingresar("admin@pizzeria.cl", "NuevaClave2026")
        assertNotNull(vm.estado.usuario)
    }

    @Test
    fun siNoSePuedeEntregarElCodigoSeMuestraEnPantallaModoDemo() {
        sePudoEntregar = false
        vm.solicitarCodigo("admin@pizzeria.cl")
        assertEquals(codigosEntregados.single().codigo, vm.estado.codigoDemo)
    }

    @Test
    fun solicitarCodigoParaUnCorreoInexistenteRespondeIgualYNoEntregaNada() {
        vm.solicitarCodigo("nadie@pizzeria.cl")
        assertEquals(PasoAcceso.RESTABLECER, vm.estado.paso)
        assertTrue(codigosEntregados.isEmpty())
        assertNull(vm.estado.codigoDemo)
        assertNotNull(vm.estado.info)
    }

    @Test
    fun uncodigoIncorrectoOUnaClaveDebilNoRestablecen() {
        vm.solicitarCodigo("admin@pizzeria.cl")
        val codigo = codigosEntregados.single().codigo
        val incorrecto = if (codigo == "000000") "111111" else "000000"

        vm.restablecer(incorrecto, "NuevaClave2026")
        assertNotNull(vm.estado.error)
        assertEquals(PasoAcceso.RESTABLECER, vm.estado.paso)

        vm.limpiarError()
        vm.restablecer(codigo, "corta")
        assertNotNull(vm.estado.error)
        assertEquals(PasoAcceso.RESTABLECER, vm.estado.paso)
    }

    @Test
    fun elCodigoVenceAlPasarDiezMinutosYNoSePuedeReutilizar() {
        vm.solicitarCodigo("admin@pizzeria.cl")
        val codigo = codigosEntregados.single().codigo
        ahora += 11 * 60_000L
        vm.restablecer(codigo, "NuevaClave2026")
        assertNotNull(vm.estado.error)
        assertEquals("El código expiró. Solicita uno nuevo", vm.estado.error)
    }

    @Test
    fun elCodigoSoloSirveUnaVez() {
        vm.solicitarCodigo("admin@pizzeria.cl")
        val codigo = codigosEntregados.single().codigo
        vm.restablecer(codigo, "NuevaClave2026")
        vm.irA(PasoAcceso.RESTABLECER)
        vm.restablecer(codigo, "OtraClave2026")
        assertNotNull(vm.estado.error)
    }

    @Test
    fun irAYReiniciarVuelvenAlEstadoLimpio() {
        vm.ingresar("admin@pizzeria.cl", "mala")
        vm.irA(PasoAcceso.SOLICITAR_CODIGO)
        assertEquals(PasoAcceso.SOLICITAR_CODIGO, vm.estado.paso)
        assertNull(vm.estado.error)
        vm.reiniciar()
        assertEquals(EstadoAcceso(), vm.estado)
    }
}
