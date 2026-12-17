package com.nicolasariel.pizzeria

import androidx.compose.runtime.Composable
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.ui.PantallaHistorial

/** Registro global de actividades (solo personal). */
class HistorialActivity : BaseActivity() {

    override val rolRequerido = Rol.PERSONAL

    @Composable
    override fun Contenido() {
        PantallaHistorial(estado = vm.estado, onVolver = ::volver, onMensajeMostrado = vm::mensajeMostrado)
    }
}
