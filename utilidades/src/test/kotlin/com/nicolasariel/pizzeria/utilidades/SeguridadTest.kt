package com.nicolasariel.pizzeria.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeguridadTest {

    @Test
    fun `la clave correcta se verifica y la incorrecta no`() {
        val guardado = Seguridad.hashClave("Pizza2026!", iteraciones = 1000)
        assertTrue(Seguridad.verificar("Pizza2026!", guardado))
        assertFalse(Seguridad.verificar("pizza2026!", guardado))
        assertFalse(Seguridad.verificar("", guardado))
    }

    @Test
    fun `el hash no contiene la clave en claro y la sal hace distintos los hashes`() {
        val a = Seguridad.hashClave("Cliente2026", iteraciones = 1000)
        val b = Seguridad.hashClave("Cliente2026", iteraciones = 1000)
        assertFalse(a.hash.contains("Cliente2026"))
        assertNotEquals(a.sal, b.sal)
        assertNotEquals(a.hash, b.hash)
        assertEquals(64, a.hash.length)
    }

    @Test
    fun `los codigos numericos tienen la longitud pedida y solo digitos`() {
        repeat(200) {
            val codigo = Seguridad.codigoNumerico(6)
            assertEquals(6, codigo.length)
            assertTrue(codigo.all(Char::isDigit))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un codigo de longitud absurda se rechaza`() {
        Seguridad.codigoNumerico(2)
    }

    @Test
    fun `sha256 es determinista y iguales compara en tiempo constante`() {
        assertEquals(Seguridad.sha256("123456"), Seguridad.sha256("123456"))
        assertEquals("8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92", Seguridad.sha256("123456"))
        assertTrue(Seguridad.iguales("abc", "abc"))
        assertFalse(Seguridad.iguales("abc", "abd"))
        assertFalse(Seguridad.iguales("abc", "abcd"))
    }
}
