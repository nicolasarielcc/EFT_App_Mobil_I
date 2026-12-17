package com.nicolasariel.pizzeria.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesTest {

    @Test
    fun correoValidoSeAcepta() {
        assertTrue(Validaciones.validarCorreo("ana.perez@duoc.cl"))
    }

    @Test
    fun correoInvalidoSeRechaza() {
        assertFalse(Validaciones.validarCorreo("ana.perez@"))
        assertFalse(Validaciones.validarCorreo("sin-arroba.cl"))
    }

    @Test
    fun nombreRechazaNumerosYMuyCorto() {
        assertTrue(Validaciones.validarNombre("María José"))
        assertFalse(Validaciones.validarNombre("Al"))
        assertFalse(Validaciones.validarNombre("Juan123"))
    }

    @Test
    fun telefonoRequiereDiezOMasDigitos() {
        assertTrue(Validaciones.validarTelefono("912345678".padEnd(10, '0')))
        assertTrue(Validaciones.validarTelefono("56912345678"))
        assertFalse(Validaciones.validarTelefono("1234"))
    }

    @Test
    fun formatearTelefonoUsaCodigoPorDefecto() {
        assertEquals("+56 (912) 345-6780", Validaciones.formatearTelefono("9123456780"))
    }

    @Test
    fun formatearTelefonoRespetaCodigoDePais() {
        assertEquals("+54 (911) 234-5678", Validaciones.formatearTelefono("549112345678"))
    }

    @Test
    fun cantidadDentroDelRango() {
        assertTrue(Validaciones.validarCantidad(1))
        assertTrue(Validaciones.validarCantidad(100))
        assertFalse(Validaciones.validarCantidad(0))
        assertFalse(Validaciones.validarCantidad(101))
    }

    @Test
    fun direccionAceptaFormatoHabitualYRechazaVaciaOSimbolos() {
        assertTrue(Validaciones.validarDireccion("Av. Providencia 1234, Depto 5B"))
        assertTrue(Validaciones.validarDireccion("  Los Aromos #45  "))
        assertFalse(Validaciones.validarDireccion("abc"))
        assertFalse(Validaciones.validarDireccion("<script>alert(1)</script>"))
        assertFalse(Validaciones.validarDireccion("x".repeat(81)))
    }

    @Test
    fun `una clave valida cumple largo, letra y numero`() {
        assertTrue(Validaciones.validarClave("Pizza2026!"))
        assertTrue(Validaciones.validarClave("abcdefg1"))
    }

    @Test
    fun `una clave debil informa exactamente que requisitos faltan`() {
        assertEquals(listOf("Al menos 8 caracteres", "Al menos un número"), Validaciones.erroresClave("abcdef"))
        assertEquals(listOf("Al menos una letra"), Validaciones.erroresClave("12345678"))
        assertEquals(listOf("Sin espacios"), Validaciones.erroresClave("abcd 1234"))
    }

    @Test
    fun `el codigo de recuperacion tiene seis digitos`() {
        assertTrue(Validaciones.validarCodigo("048213"))
        assertFalse(Validaciones.validarCodigo("04821"))
        assertFalse(Validaciones.validarCodigo("04821a"))
    }

    @Test
    fun `los minutos de entrega estan entre 1 y 180`() {
        assertTrue(Validaciones.validarMinutos(1))
        assertTrue(Validaciones.validarMinutos(180))
        assertFalse(Validaciones.validarMinutos(0))
        assertFalse(Validaciones.validarMinutos(181))
    }
}
