package com.nicolasariel.pizzeria.datos.autenticacion

import com.nicolasariel.pizzeria.datos.modelo.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Errores de negocio de la autenticación. El mensaje es apto para mostrarse al usuario. */
sealed class ErrorAuth(mensaje: String) : Exception(mensaje) {
    /** Mensaje deliberadamente genérico: no revela si el correo existe. */
    class CredencialesInvalidas : ErrorAuth("Correo o contraseña incorrectos")

    class CuentaBloqueada(val segundos: Long) :
        ErrorAuth("Demasiados intentos fallidos. Intenta de nuevo en $segundos s")

    class DatosInvalidos(detalle: String) : ErrorAuth(detalle)

    class CodigoInvalido(val intentosRestantes: Int) :
        ErrorAuth("Código incorrecto. Intentos restantes: $intentosRestantes")

    class CodigoExpirado : ErrorAuth("El código expiró. Solicita uno nuevo")

    class DemasiadosIntentos : ErrorAuth("Superaste los intentos permitidos. Solicita un código nuevo")
}

/** Código de recuperación que el sistema "envía" al correo del usuario (en la app, como notificación). */
data class CodigoRecuperacion(val correo: String, val codigo: String, val venceEn: Long)

/**
 * Contrato de autenticación (misma idea que `UsuarioRepository` del ejemplo del profesor): la UI y
 * los ViewModels dependen de esta interfaz, no de la implementación, lo que permite probarlos con un doble.
 */
interface UsuarioRepositorio {

    /** Valida las credenciales y devuelve el [Usuario] (sin contraseña) o un [ErrorAuth]. */
    suspend fun autenticar(correo: String, clave: String): Result<Usuario>

    /**
     * Inicia la recuperación. Devuelve el [CodigoRecuperacion] si el correo existe y `null` si no,
     * de modo que la UI responda igual en ambos casos (no permite averiguar qué correos están registrados).
     */
    suspend fun solicitarRecuperacion(correo: String): Result<CodigoRecuperacion?>

    /** Cambia la contraseña si el [codigo] es válido, vigente y de un solo uso. */
    suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Result<Unit>
}

/** Sesión activa de la aplicación, compartida por todas las Activities (los componentes del sistema no se pasan dependencias). */
class Sesion {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    val actual: Usuario? get() = _usuario.value

    fun iniciar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun cerrar() {
        _usuario.value = null
    }
}
