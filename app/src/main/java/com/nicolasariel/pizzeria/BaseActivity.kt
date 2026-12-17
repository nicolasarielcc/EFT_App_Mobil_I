package com.nicolasariel.pizzeria

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService
import com.nicolasariel.pizzeria.ui.PizzeriaTema
import com.nicolasariel.pizzeria.ui.PizzeriaViewModel
import com.nicolasariel.pizzeria.ui.fabricaPizzeriaViewModel
import kotlinx.coroutines.launch

/**
 * Base de las Activities protegidas. Aplica la **guardia de acceso**: sin sesión envía al inicio de
 * sesión (recordando a dónde iba el usuario) y, si el rol no corresponde a la pantalla, lo lleva a la
 * suya. También observa la sesión: al cerrarla, cualquier pantalla abierta vuelve al inicio de sesión.
 * Las transiciones entre pantallas usan Fade In / Fade Out.
 */
abstract class BaseActivity : ComponentActivity() {

    protected val app: PizzeriaApp get() = application as PizzeriaApp

    protected val vm: PizzeriaViewModel by viewModels { fabricaPizzeriaViewModel(app.repositorio, app.sesion) }

    /** Rol que puede ver esta pantalla; `null` si basta con haber iniciado sesión. */
    protected open val rolRequerido: Rol? = null

    /** Contenido Compose de la pantalla (ya dentro del tema y con el acceso verificado). */
    @Composable
    protected abstract fun Contenido()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val usuario = app.sesion.actual
        if (usuario == null) {
            // Se conserva el destino original (p. ej. un enlace pizzeria://pedido/3) para abrirlo tras el login.
            startActivity(LoginActivity.intentHacia(this, destinoPosterior = intent))
            terminarConFade()
            return
        }
        if (rolRequerido != null && usuario.rol != rolRequerido) {
            startActivity(Intent(this, pantallaPrincipalDe(usuario)))
            terminarConFade()
            return
        }

        setContent { PizzeriaTema { Contenido() } }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.sesion.usuario.collect { if (it == null) volverAlLogin() }
            }
        }
    }

    /** Navegación con intent **explícito** hacia otra Activity de la aplicación, con Fade. */
    protected fun abrir(destino: Class<*>, configurar: Intent.() -> Unit = {}) {
        startActivity(Intent(this, destino).apply(configurar))
        aplicarFade()
    }

    /**
     * Vuelve a la pantalla anterior; si esta Activity abrió una tarea nueva (p. ej. desde una
     * notificación o un enlace externo) lleva primero a la pantalla principal del usuario.
     */
    protected fun volver() {
        if (isTaskRoot) {
            app.sesion.actual?.let { startActivity(Intent(this, pantallaPrincipalDe(it))) }
        }
        terminarConFade()
    }

    /** Cierra la sesión (queda en el historial), detiene las notificaciones y vuelve al acceso. */
    protected fun cerrarSesion() {
        app.sesion.actual?.let { app.repositorio.registrarSesion("Cierre de sesión: ${it.nombre} (${it.rol.etiqueta})") }
        SeguimientoPedidosService.detener(this)
        vm.cerrarSesion()
    }

    private fun volverAlLogin() {
        startActivity(LoginActivity.intentHacia(this, destinoPosterior = null))
        terminarConFade()
    }

    private fun terminarConFade() {
        finish()
        aplicarFade()
    }

    @Suppress("DEPRECATION") // overridePendingTransition sigue siendo la vía compatible con API 26+
    private fun aplicarFade() = overridePendingTransition(R.anim.fade_in, R.anim.fade_out)

    companion object {
        /** Pantalla inicial según el rol: el personal gestiona; el cliente consulta. */
        fun pantallaPrincipalDe(usuario: Usuario): Class<*> = when (usuario.rol) {
            Rol.PERSONAL -> MainActivity::class.java
            Rol.CLIENTE -> PortalClienteActivity::class.java
        }
    }
}
