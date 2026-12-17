package com.nicolasariel.pizzeria

import com.nicolasariel.pizzeria.datos.autenticacion.UsuarioRepositorioLocal
import com.nicolasariel.pizzeria.datos.repositorio.PizzeriaRepositorio
import kotlinx.coroutines.Dispatchers

/** `Application` de las pruebas: igual a la real, pero sin latencia simulada y con PBKDF2 liviano. */
class PizzeriaAppDePrueba : PizzeriaApp() {
    override fun crearRepositorio() = PizzeriaRepositorio(latenciaMs = 0, autor = { sesion.actual?.nombre ?: "Sistema" })
    override fun crearUsuarios() = UsuarioRepositorioLocal(latenciaMs = 0, iteraciones = 1000, despachador = Dispatchers.Unconfined)
}
