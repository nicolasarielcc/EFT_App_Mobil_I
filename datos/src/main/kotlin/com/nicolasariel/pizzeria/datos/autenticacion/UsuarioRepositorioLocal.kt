package com.nicolasariel.pizzeria.datos.autenticacion

import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import com.nicolasariel.pizzeria.utilidades.ClaveHash
import com.nicolasariel.pizzeria.utilidades.Seguridad
import com.nicolasariel.pizzeria.utilidades.Validaciones
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Usuario inicial del sistema (la clave en claro solo existe aquí, para sembrar los datos de demostración). */
data class UsuarioSemilla(val usuario: Usuario, val clave: String)

/**
 * Implementación en memoria de [UsuarioRepositorio] con medidas de seguridad:
 *
 * - Contraseñas con **PBKDF2 + sal** (nunca en claro) y comparación en tiempo constante.
 * - **Bloqueo temporal** tras [MAX_INTENTOS] intentos fallidos consecutivos.
 * - Mensajes genéricos ante credenciales inválidas (no revela si el correo existe).
 * - Recuperación con código de 6 dígitos: **un solo uso**, vence en [VIGENCIA_CODIGO_MS],
 *   se guarda solo su SHA-256 y se anula tras [MAX_INTENTOS_CODIGO] errores.
 *
 * @param reloj fuente de tiempo inyectable (las pruebas la adelantan sin esperar).
 * @param despachador hilo donde se ejecuta el trabajo costoso (PBKDF2); inyectable para pruebas deterministas.
 */
class UsuarioRepositorioLocal(
    private val reloj: () -> Long = System::currentTimeMillis,
    private val latenciaMs: Long = 300L,
    private val iteraciones: Int = Seguridad.ITERACIONES_POR_DEFECTO,
    private val semillas: List<UsuarioSemilla> = USUARIOS_DEMO,
    private val despachador: CoroutineDispatcher = Dispatchers.Default
) : UsuarioRepositorio {

    private class Registro(
        val usuario: Usuario,
        var clave: ClaveHash,
        var intentosFallidos: Int = 0,
        var bloqueadoHasta: Long = 0L,
        var codigoHash: String? = null,
        var codigoVence: Long = 0L,
        var intentosCodigo: Int = 0
    )

    private val candado = Any()

    // Derivar PBKDF2 cuesta; se hace una vez, en el primer uso y fuera del hilo principal.
    private val registros: Map<String, Registro> by lazy {
        semillas.associate { it.usuario.correo.lowercase() to Registro(it.usuario, Seguridad.hashClave(it.clave, iteraciones)) }
    }

    /** Hash ficticio para que un correo inexistente tarde lo mismo que uno real (evita enumerar usuarios por tiempos). */
    private val hashFicticio: ClaveHash by lazy { Seguridad.hashClave("ficticia-no-valida", iteraciones) }

    override suspend fun autenticar(correo: String, clave: String): Result<Usuario> {
        simularLatencia()
        val id = correo.trim().lowercase()
        if (id.isEmpty() || clave.isEmpty()) {
            return Result.failure(ErrorAuth.DatosInvalidos("Ingresa tu correo y tu contraseña"))
        }
        if (!Validaciones.validarCorreo(id)) {
            return Result.failure(ErrorAuth.DatosInvalidos("El correo no tiene un formato válido"))
        }

        val registro = withContext(despachador) { registros[id] }
        val ahora = reloj()
        if (registro != null) {
            val restante = synchronized(candado) { registro.bloqueadoHasta - ahora }
            if (restante > 0) return Result.failure(ErrorAuth.CuentaBloqueada((restante + 999) / 1000))
        }

        val correcta = withContext(despachador) {
            Seguridad.verificar(clave, registro?.clave ?: hashFicticio) && registro != null
        }

        if (registro == null) return Result.failure(ErrorAuth.CredencialesInvalidas())
        return synchronized(candado) {
            if (correcta) {
                registro.intentosFallidos = 0
                registro.bloqueadoHasta = 0
                Result.success(registro.usuario)
            } else {
                registro.intentosFallidos++
                if (registro.intentosFallidos >= MAX_INTENTOS) {
                    registro.intentosFallidos = 0
                    registro.bloqueadoHasta = ahora + BLOQUEO_MS
                    Result.failure(ErrorAuth.CuentaBloqueada(BLOQUEO_MS / 1000))
                } else {
                    Result.failure(ErrorAuth.CredencialesInvalidas())
                }
            }
        }
    }

    override suspend fun solicitarRecuperacion(correo: String): Result<CodigoRecuperacion?> {
        simularLatencia()
        val id = correo.trim().lowercase()
        if (!Validaciones.validarCorreo(id)) {
            return Result.failure(ErrorAuth.DatosInvalidos("Ingresa un correo con formato válido"))
        }
        val registro = withContext(despachador) { registros[id] } ?: return Result.success(null)
        val codigo = Seguridad.codigoNumerico(6)
        val vence = reloj() + VIGENCIA_CODIGO_MS
        synchronized(candado) {
            registro.codigoHash = Seguridad.sha256(codigo)
            registro.codigoVence = vence
            registro.intentosCodigo = 0
        }
        return Result.success(CodigoRecuperacion(registro.usuario.correo, codigo, vence))
    }

    override suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Result<Unit> {
        simularLatencia()
        if (!Validaciones.validarCodigo(codigo.trim())) {
            return Result.failure(ErrorAuth.DatosInvalidos("El código tiene 6 dígitos"))
        }
        val errores = Validaciones.erroresClave(nuevaClave)
        if (errores.isNotEmpty()) {
            return Result.failure(ErrorAuth.DatosInvalidos("Contraseña débil: ${errores.joinToString(", ").lowercase()}"))
        }
        val registro = withContext(despachador) { registros[correo.trim().lowercase()] }
            ?: return Result.failure(ErrorAuth.CodigoInvalido(0))
        val nuevoHash = withContext(despachador) { Seguridad.hashClave(nuevaClave, iteraciones) }

        return synchronized(candado) {
            val guardado = registro.codigoHash
                ?: return@synchronized Result.failure(ErrorAuth.CodigoExpirado())
            if (reloj() > registro.codigoVence) {
                registro.codigoHash = null
                return@synchronized Result.failure(ErrorAuth.CodigoExpirado())
            }
            if (!Seguridad.iguales(guardado, Seguridad.sha256(codigo.trim()))) {
                registro.intentosCodigo++
                return@synchronized if (registro.intentosCodigo >= MAX_INTENTOS_CODIGO) {
                    registro.codigoHash = null
                    Result.failure(ErrorAuth.DemasiadosIntentos())
                } else {
                    Result.failure(ErrorAuth.CodigoInvalido(MAX_INTENTOS_CODIGO - registro.intentosCodigo))
                }
            }
            registro.clave = nuevoHash
            registro.codigoHash = null            // un solo uso
            registro.intentosFallidos = 0
            registro.bloqueadoHasta = 0
            Result.success(Unit)
        }
    }

    private suspend fun simularLatencia() {
        if (latenciaMs > 0) delay(latenciaMs)
    }

    companion object {
        const val MAX_INTENTOS = 3
        const val BLOQUEO_MS = 30_000L
        const val MAX_INTENTOS_CODIGO = 3
        const val VIGENCIA_CODIGO_MS = 10 * 60_000L

        /** Cuentas de demostración (documentadas en el README). */
        val USUARIOS_DEMO = listOf(
            UsuarioSemilla(Usuario("admin@pizzeria.cl", "Administrador", Rol.PERSONAL), "Pizza2026!"),
            UsuarioSemilla(Usuario("ana.perez@duoc.cl", "Ana Pérez", Rol.CLIENTE), "Cliente2026"),
            UsuarioSemilla(Usuario("luis.soto@duoc.cl", "Luis Soto", Rol.CLIENTE), "Cliente2026")
        )
    }
}
