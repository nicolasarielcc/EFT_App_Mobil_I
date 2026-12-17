package com.nicolasariel.pizzeria.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nicolasariel.pizzeria.datos.autenticacion.CodigoRecuperacion
import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorio
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Pasos del flujo de acceso: ingresar, pedir el código y fijar la contraseña nueva. */
enum class PasoAcceso { INGRESO, SOLICITAR_CODIGO, RESTABLECER }

data class EstadoAcceso(
    val paso: PasoAcceso = PasoAcceso.INGRESO,
    val validando: Boolean = false,
    val error: String? = null,
    /** Mensaje informativo (p. ej. "Contraseña actualizada"). */
    val info: String? = null,
    /** Correo con el que se inició la recuperación (se reutiliza en el paso siguiente). */
    val correoRecuperacion: String = "",
    /** Solo si no se pudo avisar por notificación: el código se muestra en pantalla (modo demostración, sin servidor de correo). */
    val codigoDemo: String? = null,
    /** Usuario autenticado; cuando es distinto de `null` la Activity navega a su pantalla principal. */
    val usuario: Usuario? = null
)

/**
 * ViewModel del acceso (misma estructura que `LoginViewModel` del ejemplo del profesor): recibe el
 * [UsuarioRepositorio] por constructor, publica un estado inmutable y no conoce ninguna vista.
 *
 * @param entregarCodigo "envía" el código de recuperación al usuario (la app lo hace con una
 *   notificación, simulando el correo); devuelve `false` si no pudo entregarlo.
 * @param alIniciarSesion se invoca tras un acceso correcto (auditoría en el historial).
 */
class AccesoViewModel(
    private val usuarios: UsuarioRepositorio,
    private val sesion: Sesion,
    private val entregarCodigo: (CodigoRecuperacion) -> Boolean = { false },
    private val alIniciarSesion: (Usuario) -> Unit = {}
) : ViewModel() {

    var estado by mutableStateOf(EstadoAcceso())
        private set

    fun ingresar(correo: String, clave: String) {
        if (estado.validando || estado.usuario != null) return
        trabajar {
            usuarios.autenticar(correo, clave).fold(
                onSuccess = { usuario ->
                    sesion.iniciar(usuario)
                    alIniciarSesion(usuario)
                    estado = estado.copy(usuario = usuario, error = null, info = null)
                },
                onFailure = { estado = estado.copy(error = mensaje(it)) }
            )
        }
    }

    fun solicitarCodigo(correo: String) {
        if (estado.validando) return
        trabajar {
            usuarios.solicitarRecuperacion(correo).fold(
                onSuccess = { codigo ->
                    val entregado = codigo?.let(entregarCodigo) ?: true
                    estado = estado.copy(
                        paso = PasoAcceso.RESTABLECER,
                        correoRecuperacion = correo.trim(),
                        // Respuesta idéntica exista o no el correo: no se puede averiguar quién está registrado.
                        info = "Si el correo está registrado, enviamos un código de 6 dígitos (vale 10 minutos).",
                        codigoDemo = codigo?.codigo?.takeIf { !entregado },
                        error = null
                    )
                },
                onFailure = { estado = estado.copy(error = mensaje(it)) }
            )
        }
    }

    fun restablecer(codigo: String, nuevaClave: String) {
        if (estado.validando) return
        trabajar {
            usuarios.restablecerClave(estado.correoRecuperacion, codigo, nuevaClave).fold(
                onSuccess = {
                    estado = EstadoAcceso(info = "Contraseña actualizada. Ya puedes iniciar sesión.")
                },
                onFailure = { estado = estado.copy(error = mensaje(it)) }
            )
        }
    }

    fun irA(paso: PasoAcceso) {
        estado = estado.copy(paso = paso, error = null, info = null, codigoDemo = null)
    }

    /** Limpia el error al editar un campo (como `limpiarError` del ejemplo del profesor). */
    fun limpiarError() {
        if (estado.error != null) estado = estado.copy(error = null)
    }

    /** Vuelve a mostrar el formulario tras cerrar la sesión. */
    fun reiniciar() {
        estado = EstadoAcceso()
    }

    private fun trabajar(bloque: suspend () -> Unit) {
        estado = estado.copy(validando = true, error = null)
        viewModelScope.launch {
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                estado = estado.copy(error = "No se pudo completar la operación. Inténtalo de nuevo")
            } finally {
                estado = estado.copy(validando = false)
            }
        }
    }

    private fun mensaje(error: Throwable): String =
        error.message?.takeIf(String::isNotBlank) ?: "No se pudo completar la operación. Inténtalo de nuevo"
}

fun fabricaAccesoViewModel(
    usuarios: UsuarioRepositorio,
    sesion: Sesion,
    entregarCodigo: (CodigoRecuperacion) -> Boolean,
    alIniciarSesion: (Usuario) -> Unit
): ViewModelProvider.Factory = viewModelFactory {
    initializer { AccesoViewModel(usuarios, sesion, entregarCodigo, alIniciarSesion) }
}
