package com.nicolasariel.pizzeria.utilidades

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Contraseña almacenada: nunca se guarda en claro, solo la sal, las iteraciones y el resultado de PBKDF2. */
data class ClaveHash(val sal: String, val hash: String, val iteraciones: Int)

/**
 * Utilidades de seguridad para la autenticación (EFT, Paso 1).
 *
 * - Contraseñas con **PBKDF2-HMAC-SHA256** y sal aleatoria por usuario (resiste tablas arcoíris).
 * - Comparación en **tiempo constante** (`MessageDigest.isEqual`) para no filtrar información por tiempos.
 * - Códigos de recuperación generados con `SecureRandom`.
 *
 * Solo usa la JDK (disponible en Android API 26+), por lo que vive en el módulo JVM puro.
 */
object Seguridad {

    const val ITERACIONES_POR_DEFECTO = 60_000
    private const val BYTES_SAL = 16
    private const val BITS_CLAVE = 256
    private const val ALGORITMO = "PBKDF2WithHmacSHA256"

    private val aleatorio = SecureRandom()

    /** Deriva el hash de [clave] con una sal nueva. */
    fun hashClave(clave: String, iteraciones: Int = ITERACIONES_POR_DEFECTO): ClaveHash {
        val sal = ByteArray(BYTES_SAL).also(aleatorio::nextBytes)
        return ClaveHash(sal.aHex(), derivar(clave, sal, iteraciones).aHex(), iteraciones)
    }

    /** `true` si [clave] corresponde al hash guardado. */
    fun verificar(clave: String, guardado: ClaveHash): Boolean {
        val esperado = guardado.hash.deHex()
        val obtenido = derivar(clave, guardado.sal.deHex(), guardado.iteraciones)
        return MessageDigest.isEqual(esperado, obtenido)
    }

    /** Código numérico aleatorio de [digitos] dígitos (con ceros a la izquierda), p. ej. `"048213"`. */
    fun codigoNumerico(digitos: Int = 6): String {
        require(digitos in 4..9) { "Un código debe tener entre 4 y 9 dígitos" }
        var tope = 1
        repeat(digitos) { tope *= 10 }
        return aleatorio.nextInt(tope).toString().padStart(digitos, '0')
    }

    /** SHA-256 en hexadecimal; se usa para guardar los códigos de recuperación sin dejarlos en claro. */
    fun sha256(texto: String): String =
        MessageDigest.getInstance("SHA-256").digest(texto.toByteArray(Charsets.UTF_8)).aHex()

    /** Comparación de textos en tiempo constante. */
    fun iguales(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    private fun derivar(clave: String, sal: ByteArray, iteraciones: Int): ByteArray {
        val especificacion = PBEKeySpec(clave.toCharArray(), sal, iteraciones, BITS_CLAVE)
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).encoded
        } finally {
            especificacion.clearPassword()
        }
    }

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.deHex(): ByteArray {
        require(length % 2 == 0) { "Hexadecimal inválido" }
        return ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
