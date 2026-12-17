package com.nicolasariel.pizzeria.utilidades

/**
 * Validaciones de entrada para el formulario de clientes y pedidos.
 * Adaptadas de la solución de S1 (regex y rangos).
 */
object Validaciones {

    const val CANTIDAD_MINIMA = 1
    const val CANTIDAD_MAXIMA = 100
    const val CODIGO_PAIS_POR_DEFECTO = "56"

    private val REGEX_CORREO = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_NOMBRE = Regex("^[\\p{L} .'-]{3,60}$")
    private val REGEX_DIRECCION = Regex("^[\\p{L}\\p{N} .,#°'/-]{5,80}$")

    /** Correo con formato `nombre@dominio.com`. */
    fun validarCorreo(correo: String): Boolean = REGEX_CORREO.matches(correo.trim())

    /** Nombre de 3 a 60 caracteres, solo letras, espacios y signos básicos. */
    fun validarNombre(nombre: String): Boolean = REGEX_NOMBRE.matches(nombre.trim())

    /** Teléfono con 10 dígitos o con código de país (11 o 12 dígitos). */
    fun validarTelefono(telefono: String): Boolean =
        telefono.count { it.isDigit() } in 10..12

    /** Dirección de entrega de 5 a 80 caracteres (letras, números y signos de dirección). */
    fun validarDireccion(direccion: String): Boolean = REGEX_DIRECCION.matches(direccion.trim())

    /** Cantidad dentro del rango permitido (1 a 100). */
    fun validarCantidad(cantidad: Int): Boolean = cantidad in CANTIDAD_MINIMA..CANTIDAD_MAXIMA

    const val CLAVE_MINIMA = 8
    const val MINUTOS_MINIMOS = 1
    const val MINUTOS_MAXIMOS = 180

    /**
     * Requisitos de una contraseña nueva. Devuelve los que **no** se cumplen (lista vacía = válida),
     * para que la UI indique al usuario exactamente qué corregir.
     */
    fun erroresClave(clave: String): List<String> = buildList {
        if (clave.length < CLAVE_MINIMA) add("Al menos $CLAVE_MINIMA caracteres")
        if (clave.none { it.isLetter() }) add("Al menos una letra")
        if (clave.none { it.isDigit() }) add("Al menos un número")
        if (clave.any { it.isWhitespace() }) add("Sin espacios")
    }

    fun validarClave(clave: String): Boolean = erroresClave(clave).isEmpty()

    /** Código de recuperación de 6 dígitos. */
    fun validarCodigo(codigo: String): Boolean = codigo.length == 6 && codigo.all { it.isDigit() }

    /** Minutos estimados de entrega (1 a 180). */
    fun validarMinutos(minutos: Int): Boolean = minutos in MINUTOS_MINIMOS..MINUTOS_MAXIMOS

    /** Normaliza el teléfono al formato `+XX (XXX) XXX-XXXX`. */
    fun formatearTelefono(telefono: String): String {
        val digitos = telefono.filter { it.isDigit() }
        val codigoPais = if (digitos.length > 10) digitos.dropLast(10) else CODIGO_PAIS_POR_DEFECTO
        val resto = digitos.takeLast(10)
        return "+$codigoPais (${resto.substring(0, 3)}) ${resto.substring(3, 6)}-${resto.substring(6, 10)}"
    }
}
