package com.nicolasariel.pizzeria.datos.reglas

import com.nicolasariel.pizzeria.datos.modelo.Aviso
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.TipoAviso

/** Alerta candidata producida por una regla; [clave] evita emitirla dos veces. */
data class Alerta(
    val clave: String,
    val tipo: TipoAviso,
    val titulo: String,
    val texto: String,
    val destinatario: String,
    val pedidoId: Int?
)

/**
 * Reglas **predefinidas** que disparan notificaciones automáticas (EFT, Paso 4). Es una función
 * pura (sin Android ni reloj propio) para poder probarla con cualquier hora.
 *
 * | Condición | Aviso | Destinatario |
 * |---|---|---|
 * | `EN_CAMINO` y faltan ≤ [UMBRAL_PROXIMA_MIN] min (o la mitad del plazo si es corto) | Entrega próxima | Cliente |
 * | No terminó y superó la hora comprometida | Pedido atrasado | Personal |
 * | `EN_PREPARACION` hace más de [LIMITE_PREPARACION_MIN] min | Recordatorio | Personal |
 */
object MotorAlertas {

    const val UMBRAL_PROXIMA_MIN = 5L
    const val LIMITE_PREPARACION_MIN = 15L

    fun evaluar(pedidos: List<Pedido>, ahora: Long): List<Alerta> = buildList {
        for (pedido in pedidos) {
            if (pedido.estado.esFinal) continue
            val restantes = pedido.minutosRestantes(ahora)

            if (pedido.estado == EstadoPedido.EN_CAMINO && restantes != null && restantes >= 0 &&
                restantes <= umbralProxima(pedido)
            ) {
                add(
                    Alerta(
                        clave = "proxima:${pedido.id}",
                        tipo = TipoAviso.PROXIMA_ENTREGA,
                        titulo = "Tu pedido #${pedido.id} está por llegar",
                        texto = "${pedido.cliente.nombre}, ${textoRestante(restantes)} para la entrega en ${pedido.direccion}.",
                        destinatario = pedido.cliente.correo,
                        pedidoId = pedido.id
                    )
                )
            }

            if (pedido.atrasado(ahora)) {
                add(
                    Alerta(
                        clave = "atraso:${pedido.id}",
                        tipo = TipoAviso.ATRASO,
                        titulo = "Pedido #${pedido.id} atrasado",
                        texto = "Superó su hora de entrega (${pedido.cliente.nombre}, ${pedido.direccion}).",
                        destinatario = Aviso.DESTINO_PERSONAL,
                        pedidoId = pedido.id
                    )
                )
            }

            if (pedido.estado == EstadoPedido.EN_PREPARACION && pedido.creadoEn > 0 &&
                ahora - pedido.creadoEn > LIMITE_PREPARACION_MIN * Pedido.MS_POR_MINUTO
            ) {
                add(
                    Alerta(
                        clave = "preparacion:${pedido.id}",
                        tipo = TipoAviso.RECORDATORIO,
                        titulo = "Recordatorio: pedido #${pedido.id}",
                        texto = "Lleva más de $LIMITE_PREPARACION_MIN min en preparación (${pedido.cliente.nombre}).",
                        destinatario = Aviso.DESTINO_PERSONAL,
                        pedidoId = pedido.id
                    )
                )
            }
        }
    }

    /** Con plazos cortos (p. ej. 2 min) avisa al pasar la mitad; con plazos normales, a los 5 min. */
    private fun umbralProxima(pedido: Pedido): Long {
        val plazo = ((pedido.entregaEstimada ?: return 0L) - pedido.creadoEn) / Pedido.MS_POR_MINUTO
        return minOf(UMBRAL_PROXIMA_MIN, maxOf(1L, plazo / 2))
    }

    private fun textoRestante(minutos: Long): String =
        if (minutos <= 0) "faltan menos de 1 minuto" else "faltan $minutos min"
}
