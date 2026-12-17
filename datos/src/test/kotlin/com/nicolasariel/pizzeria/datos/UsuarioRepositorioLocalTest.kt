package com.nicolasariel.pizzeria.datos

import com.nicolasariel.pizzeria.datos.autenticacion.ErrorAuth
import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorioLocal
import com.nicolasariel.pizzeria.datos.modelo.Rol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuarioRepositorioLocalTest {

    private var ahora = 1_000_000L
    private val repo = UsuarioRepositorioLocal(reloj = { ahora }, latenciaMs = 0, iteraciones = 1000)

    private inline fun <reified E : Throwable> Result<*>.errorEs(): E {
        assertTrue("se esperaba un fallo pero fue ${this}", isFailure)
        val e = exceptionOrNull()
        assertTrue("error inesperado: $e", e is E)
        return e as E
    }

    @Test
    fun `inicio de sesion exitoso devuelve el usuario con su rol`() = runBlocking<Unit> {
        val admin = repo.autenticar("admin@pizzeria.cl", "Pizza2026!").getOrThrow()
        assertEquals(Rol.PERSONAL, admin.rol)
        val cliente = repo.autenticar("  ANA.PEREZ@duoc.cl ", "Cliente2026").getOrThrow()
        assertEquals(Rol.CLIENTE, cliente.rol)
        assertEquals("Ana Pérez", cliente.nombre)
    }

    @Test
    fun `clave incorrecta y correo inexistente dan el mismo mensaje generico`() = runBlocking<Unit> {
        val clave = repo.autenticar("admin@pizzeria.cl", "incorrecta1").errorEs<ErrorAuth.CredencialesInvalidas>()
        val correo = repo.autenticar("nadie@pizzeria.cl", "incorrecta1").errorEs<ErrorAuth.CredencialesInvalidas>()
        assertEquals(clave.message, correo.message)
    }

    @Test
    fun `campos vacios o con formato invalido se rechazan antes de consultar`() = runBlocking<Unit> {
        repo.autenticar("", "").errorEs<ErrorAuth.DatosInvalidos>()
        repo.autenticar("sin-arroba", "x").errorEs<ErrorAuth.DatosInvalidos>()
    }

    @Test
    fun `tres intentos fallidos bloquean la cuenta incluso con la clave correcta hasta que pasa el tiempo`() = runBlocking<Unit> {
        repeat(2) { repo.autenticar("admin@pizzeria.cl", "mala1234").errorEs<ErrorAuth.CredencialesInvalidas>() }
        val bloqueo = repo.autenticar("admin@pizzeria.cl", "mala1234").errorEs<ErrorAuth.CuentaBloqueada>()
        assertEquals(30L, bloqueo.segundos)

        // Con la clave correcta sigue bloqueada.
        repo.autenticar("admin@pizzeria.cl", "Pizza2026!").errorEs<ErrorAuth.CuentaBloqueada>()

        ahora += UsuarioRepositorioLocal.BLOQUEO_MS + 1
        assertTrue(repo.autenticar("admin@pizzeria.cl", "Pizza2026!").isSuccess)
    }

    @Test
    fun `un inicio exitoso reinicia el contador de fallos`() = runBlocking<Unit> {
        repeat(2) { repo.autenticar("admin@pizzeria.cl", "mala1234") }
        assertTrue(repo.autenticar("admin@pizzeria.cl", "Pizza2026!").isSuccess)
        repeat(2) { repo.autenticar("admin@pizzeria.cl", "mala1234").errorEs<ErrorAuth.CredencialesInvalidas>() }
        assertTrue(repo.autenticar("admin@pizzeria.cl", "Pizza2026!").isSuccess)
    }

    @Test
    fun `recuperacion completa cambia la clave y la anterior deja de servir`() = runBlocking<Unit> {
        val codigo = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()
        assertNotNull(codigo)
        assertEquals(6, codigo!!.codigo.length)

        repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "NuevaClave9").getOrThrow()

        repo.autenticar("ana.perez@duoc.cl", "Cliente2026").errorEs<ErrorAuth.CredencialesInvalidas>()
        assertTrue(repo.autenticar("ana.perez@duoc.cl", "NuevaClave9").isSuccess)
    }

    @Test
    fun `el codigo es de un solo uso`() = runBlocking<Unit> {
        val codigo = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()!!
        repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "NuevaClave9").getOrThrow()
        repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "OtraClave77").errorEs<ErrorAuth.CodigoExpirado>()
    }

    @Test
    fun `el codigo vence a los diez minutos`() = runBlocking<Unit> {
        val codigo = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()!!
        ahora += UsuarioRepositorioLocal.VIGENCIA_CODIGO_MS + 1
        repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "NuevaClave9").errorEs<ErrorAuth.CodigoExpirado>()
        assertTrue(repo.autenticar("ana.perez@duoc.cl", "Cliente2026").isSuccess)
    }

    @Test
    fun `codigo incorrecto descuenta intentos y al tercero se anula el codigo`() = runBlocking<Unit> {
        val codigo = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()!!
        val malo = if (codigo.codigo == "000000") "111111" else "000000"

        assertEquals(2, repo.restablecerClave("ana.perez@duoc.cl", malo, "NuevaClave9").errorEs<ErrorAuth.CodigoInvalido>().intentosRestantes)
        assertEquals(1, repo.restablecerClave("ana.perez@duoc.cl", malo, "NuevaClave9").errorEs<ErrorAuth.CodigoInvalido>().intentosRestantes)
        repo.restablecerClave("ana.perez@duoc.cl", malo, "NuevaClave9").errorEs<ErrorAuth.DemasiadosIntentos>()
        // Ya anulado: ni el código correcto sirve.
        repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "NuevaClave9").errorEs<ErrorAuth.CodigoExpirado>()
    }

    @Test
    fun `una clave nueva debil se rechaza y detalla los requisitos`() = runBlocking<Unit> {
        val codigo = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()!!
        val error = repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "corta").errorEs<ErrorAuth.DatosInvalidos>()
        assertTrue(error.message!!.contains("8 caracteres"))
        // El código sigue vigente tras un error de validación.
        assertTrue(repo.restablecerClave("ana.perez@duoc.cl", codigo.codigo, "NuevaClave9").isSuccess)
    }

    @Test
    fun `solicitar recuperacion de un correo inexistente no revela nada`() = runBlocking<Unit> {
        val resultado = repo.solicitarRecuperacion("nadie@pizzeria.cl")
        assertTrue(resultado.isSuccess)
        assertNull(resultado.getOrNull())
        repo.solicitarRecuperacion("formato-malo").errorEs<ErrorAuth.DatosInvalidos>()
    }

    @Test
    fun `restablecer con un codigo de otro usuario falla`() = runBlocking<Unit> {
        val deAna = repo.solicitarRecuperacion("ana.perez@duoc.cl").getOrThrow()!!
        repo.restablecerClave("luis.soto@duoc.cl", deAna.codigo, "NuevaClave9").errorEs<ErrorAuth.CodigoExpirado>()
    }

    @Test
    fun `la sesion guarda y limpia el usuario activo`() = runBlocking<Unit> {
        val sesion = Sesion()
        assertNull(sesion.actual)
        sesion.iniciar(repo.autenticar("admin@pizzeria.cl", "Pizza2026!").getOrThrow())
        assertEquals("Administrador", sesion.usuario.value?.nombre)
        sesion.cerrar()
        assertNull(sesion.usuario.value)
    }
}
