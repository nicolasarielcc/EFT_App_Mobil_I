package com.nicolasariel.pizzeria.datos.reglas

import com.nicolasariel.pizzeria.datos.modelo.Promocion
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Promociones de la pizzería. Reutiliza la idea de S1: una promoción está vigente si la fecha
 * cae en un **rango** (`fecha in desde..hasta`) o coincide con un día de la semana.
 */
object Promociones {

    private val VERANO = LocalDate.of(2026, 12, 1)..LocalDate.of(2027, 2, 28)

    fun vigentes(fecha: LocalDate): List<Promocion> = buildList {
        if (fecha.dayOfWeek == DayOfWeek.TUESDAY) {
            add(Promocion("martes-2x1", "Martes 2x1", "Lleva 2 pizzas personales y paga solo 1."))
        }
        if (fecha.dayOfWeek == DayOfWeek.FRIDAY) {
            add(Promocion("viernes-bebida", "Viernes de familia", "Bebida 1.5 L gratis en tu pizza familiar."))
        }
        if (fecha in VERANO) {
            add(Promocion("verano", "Verano con sabor", "Queso extra gratis en cualquier pizza."))
        }
    }
}
