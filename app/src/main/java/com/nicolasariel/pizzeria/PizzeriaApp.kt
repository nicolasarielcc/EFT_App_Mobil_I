package com.nicolasariel.pizzeria

import android.app.Application
import com.nicolasariel.pizzeria.datos.autenticacion.Sesion
import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorio
import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorioLocal
import com.nicolasariel.pizzeria.datos.repositorio.PizzeriaRepositorio
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.proveedor.PedidosContract
import com.nicolasariel.pizzeria.receptor.ConectividadReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Punto de entrada de la aplicación. Mantiene las **únicas instancias** del repositorio, de la
 * autenticación y de la sesión que usan las Activities, el Service, el Content Provider y el
 * Broadcast Receiver (todos los crea el sistema, por lo que no pueden recibir dependencias por constructor).
 */
open class PizzeriaApp : Application() {

    /** Sesión activa (quién ingresó y con qué rol). */
    val sesion: Sesion = Sesion()

    /** Fuente de verdad compartida por todos los componentes. Registra en el historial al usuario que actúa. */
    val repositorio: PizzeriaRepositorio by lazy { crearRepositorio() }

    /** Autenticación (inicio de sesión y recuperación de contraseña). */
    val usuarios: UsuarioRepositorio by lazy { crearUsuarios() }

    /** Puntos de extensión para que las pruebas usen repositorios sin latencia simulada. */
    protected open fun crearRepositorio(): PizzeriaRepositorio =
        PizzeriaRepositorio(autor = { sesion.actual?.nombre ?: "Sistema" })

    protected open fun crearUsuarios(): UsuarioRepositorio = UsuarioRepositorioLocal()

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var receiver: ConectividadReceiver? = null

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanales(this)
        receiver = ConectividadReceiver.registrar(this)

        // Cada alta o cambio de estado avisa a quienes observan el Content Provider.
        alcance.launch {
            repositorio.cambios.collect {
                contentResolver.notifyChange(PedidosContract.uriLista(this@PizzeriaApp), null)
            }
        }
    }
}
