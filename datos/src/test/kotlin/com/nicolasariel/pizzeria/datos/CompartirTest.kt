package com.nicolasariel.pizzeria.datos

import com.nicolasariel.pizzeria.datos.modelo.CategoriaProducto
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EnlacePedido
import com.nicolasariel.pizzeria.datos.modelo.ItemPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.PedidosCsv
import com.nicolasariel.pizzeria.datos.modelo.Producto
import com.nicolasariel.pizzeria.datos.modelo.asuntoCompartir
import com.nicolasariel.pizzeria.datos.modelo.textoCompartir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompartirTest {

    private val pedido = Pedido(
        id = 7,
        cliente = Cliente("Ana \"La Jefa\" Pérez", "ana@duoc.cl", "+56 (912) 345-6781"),
        items = listOf(ItemPedido(Producto(1, "Pizza Margarita", CategoriaProducto.PIZZA, 8990), 2)),
        direccion = "Av. Providencia 1234"
    )

    @Test
    fun enlaceSeConstruyeYSeExtrae() {
        assertEquals("pizzeria://pedido/7", EnlacePedido.construir(7))
        assertEquals(7, EnlacePedido.extraerId("pizzeria://pedido/7"))
        assertEquals(12, EnlacePedido.extraerId("pizzeria://pedido/12/"))
    }

    @Test
    fun enlaceInvalidoDevuelveNulo() {
        assertNull(EnlacePedido.extraerId(null))
        assertNull(EnlacePedido.extraerId("https://pedido/7"))
        assertNull(EnlacePedido.extraerId("pizzeria://pedido/abc"))
        assertNull(EnlacePedido.extraerId("pizzeria://cliente/7"))
    }

    @Test
    fun textoParaCompartirIncluyeLosDatosClave() {
        val texto = pedido.textoCompartir()
        assertTrue(texto.contains("Pedido #7"))
        assertTrue(texto.contains("2 × Pizza Margarita = \$17.980"))
        assertTrue(texto.contains("Av. Providencia 1234"))
        assertTrue(texto.endsWith("pizzeria://pedido/7"))
        assertEquals("Pedido #7 - Pizzería", pedido.asuntoCompartir())
    }

    @Test
    fun csvTieneEncabezadoYEscapaComillas() {
        val lineas = PedidosCsv.generar(listOf(pedido)).trim().lines()
        assertEquals("id;cliente;correo;productos;estado;total;direccion;repartidor", lineas[0])
        assertEquals(
            "\"7\";\"Ana \"\"La Jefa\"\" Pérez\";\"ana@duoc.cl\";\"2x Pizza Margarita\";" +
                "\"En preparación\";\"17980\";\"Av. Providencia 1234\";\"\"",
            lineas[1]
        )
    }
}
