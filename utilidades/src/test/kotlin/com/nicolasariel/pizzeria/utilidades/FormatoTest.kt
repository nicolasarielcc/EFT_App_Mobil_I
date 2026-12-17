package com.nicolasariel.pizzeria.utilidades

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoTest {

    @Test
    fun formateaMontosConSeparadorDeMiles() {
        assertEquals("$0", formatearPesos(0))
        assertEquals("$990", formatearPesos(990))
        assertEquals("$12.990", formatearPesos(12990))
        assertEquals("$1.250.000", formatearPesos(1250000))
    }

    @Test
    fun formateaMontosNegativos() {
        assertEquals("-$4.500", formatearPesos(-4500))
    }
}
