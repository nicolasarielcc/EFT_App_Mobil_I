package com.nicolasariel.pizzeria

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import com.nicolasariel.pizzeria.notificaciones.Notificaciones
import com.nicolasariel.pizzeria.ui.AccesoViewModel
import com.nicolasariel.pizzeria.ui.PantallaAcceso
import com.nicolasariel.pizzeria.ui.PizzeriaTema
import com.nicolasariel.pizzeria.ui.fabricaAccesoViewModel

/**
 * Pantalla de acceso (LAUNCHER): inicio de sesión y recuperación de contraseña. Tras un acceso correcto
 * abre la pantalla del rol (personal o cliente) o el destino que el usuario intentaba abrir antes de ingresar.
 */
class LoginActivity : ComponentActivity() {

    private val app: PizzeriaApp get() = application as PizzeriaApp

    private val vm: AccesoViewModel by viewModels {
        fabricaAccesoViewModel(
            usuarios = app.usuarios,
            sesion = app.sesion,
            entregarCodigo = { codigo -> Notificaciones.enviarCodigoRecuperacion(this, codigo) },
            alIniciarSesion = { app.repositorio.registrarSesion("Inicio de sesión: ${it.nombre} (${it.rol.etiqueta})") }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Si ya hay una sesión viva (p. ej. se volvió a abrir desde el lanzador), se salta el formulario.
        app.sesion.actual?.let {
            irA(BaseActivity.pantallaPrincipalDe(it))
            return
        }

        setContent {
            PizzeriaTema {
                // El código de recuperación llega como notificación: se pide el permiso al entrar.
                val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
                val contexto = LocalContext.current
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notificaciones.puedeNotificar(contexto)) {
                        pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                LaunchedEffect(vm.estado.usuario) {
                    vm.estado.usuario?.let { usuario ->
                        val posterior = IntentCompat.getParcelableExtra(intent, EXTRA_DESTINO_POSTERIOR, Intent::class.java)
                        irA(BaseActivity.pantallaPrincipalDe(usuario), posterior)
                    }
                }
                PantallaAcceso(
                    estado = vm.estado,
                    onIngresar = vm::ingresar,
                    onSolicitarCodigo = vm::solicitarCodigo,
                    onRestablecer = vm::restablecer,
                    onIrA = vm::irA,
                    onEditar = vm::limpiarError
                )
            }
        }
    }

    private fun irA(pantalla: Class<*>, posterior: Intent? = null) {
        // El destino original (si lo hubo) se abre sobre la pantalla principal, para que "volver" tenga sentido.
        val intents = buildList {
            add(Intent(this@LoginActivity, pantalla))
            posterior?.let { add(it) }
        }
        startActivities(intents.toTypedArray())
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }

    companion object {
        const val EXTRA_DESTINO_POSTERIOR = "com.nicolasariel.pizzeria.extra.DESTINO_POSTERIOR"

        /** Intent que abre el acceso en una tarea nueva, opcionalmente recordando [destinoPosterior]. */
        fun intentHacia(contexto: Context, destinoPosterior: Intent?): Intent =
            Intent(contexto, LoginActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                destinoPosterior?.takeIf { it.component?.className != LoginActivity::class.java.name }?.let {
                    putExtra(EXTRA_DESTINO_POSTERIOR, Intent(it))
                }
            }
    }
}
