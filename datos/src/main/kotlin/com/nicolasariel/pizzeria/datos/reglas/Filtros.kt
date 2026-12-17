package com.nicolasariel.pizzeria.datos.reglas

import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import java.text.Normalizer

/** Criterios de ordenamiento de pedidos. */
enum class OrdenPedidos(val etiqueta: String) {
    MAS_RECIENTES("Más recientes"),
    MAS_ANTIGUOS("Más antiguos"),
    TOTAL_MAYOR("Mayor total"),
    TOTAL_MENOR("Menor total"),
    CLIENTE_AZ("Cliente (A-Z)"),
    ESTADO("Estado del pedido")
}

/**
 * Filtro avanzado de pedidos (EFT, Paso 2 y 3). Todos los criterios se combinan con **AND**;
 * un criterio vacío no filtra.
 */
data class FiltroPedidos(
    /** Busca en número, cliente, correo, productos, dirección y repartidor (sin distinguir tildes ni mayúsculas). */
    val texto: String = "",
    val estados: Set<EstadoPedido> = emptySet(),
    val idRepartidor: Int? = null,
    val soloAtrasados: Boolean = false,
    val totalMinimo: Int? = null,
    val totalMaximo: Int? = null
) {
    val activo: Boolean
        get() = texto.isNotBlank() || estados.isNotEmpty() || idRepartidor != null ||
            soloAtrasados || totalMinimo != null || totalMaximo != null
}

/** Filtra y ordena en un solo recorrido lógico; [ahora] solo se usa para el criterio de atraso. */
fun List<Pedido>.filtrarYOrdenar(filtro: FiltroPedidos, orden: OrdenPedidos, ahora: Long): List<Pedido> {
    val consulta = filtro.texto.normalizado()
    val filtrados = filter { pedido ->
        (filtro.estados.isEmpty() || pedido.estado in filtro.estados) &&
            (filtro.idRepartidor == null || pedido.repartidor?.id == filtro.idRepartidor) &&
            (!filtro.soloAtrasados || pedido.atrasado(ahora)) &&
            (filtro.totalMinimo == null || pedido.total >= filtro.totalMinimo) &&
            (filtro.totalMaximo == null || pedido.total <= filtro.totalMaximo) &&
            (consulta.isEmpty() || pedido.textoBusqueda().contains(consulta))
    }
    return when (orden) {
        OrdenPedidos.MAS_RECIENTES -> filtrados.sortedByDescending { it.id }
        OrdenPedidos.MAS_ANTIGUOS -> filtrados.sortedBy { it.id }
        OrdenPedidos.TOTAL_MAYOR -> filtrados.sortedByDescending { it.total }
        OrdenPedidos.TOTAL_MENOR -> filtrados.sortedBy { it.total }
        OrdenPedidos.CLIENTE_AZ -> filtrados.sortedBy { it.cliente.nombre.normalizado() }
        OrdenPedidos.ESTADO -> filtrados.sortedWith(compareBy({ it.estado.ordinal }, { -it.id }))
    }
}

/** Cantidad de pedidos por estado: son las "categorías" que muestran los chips de la lista. */
fun List<Pedido>.contarPorEstado(): Map<EstadoPedido, Int> =
    EstadoPedido.entries.associateWith { estado -> count { it.estado == estado } }

enum class OrdenClientes(val etiqueta: String) {
    NOMBRE_AZ("Nombre (A-Z)"),
    NOMBRE_ZA("Nombre (Z-A)"),
    CORREO("Correo")
}

fun List<Cliente>.filtrarYOrdenar(texto: String, orden: OrdenClientes): List<Cliente> {
    val consulta = texto.normalizado()
    val filtrados = if (consulta.isEmpty()) this else filter {
        "${it.nombre} ${it.correo} ${it.telefono} ${it.direccion} ${it.preferencias}".normalizado().contains(consulta)
    }
    return when (orden) {
        OrdenClientes.NOMBRE_AZ -> filtrados.sortedBy { it.nombre.normalizado() }
        OrdenClientes.NOMBRE_ZA -> filtrados.sortedByDescending { it.nombre.normalizado() }
        OrdenClientes.CORREO -> filtrados.sortedBy { it.correo.lowercase() }
    }
}

private fun Pedido.textoBusqueda(): String =
    "#$id $id ${cliente.nombre} ${cliente.correo} $resumenProductos $direccion ${repartidor?.nombre.orEmpty()} ${estado.etiqueta}"
        .normalizado()

/** Minúsculas y sin tildes: "Ñuñoa" coincide con "nunoa". */
internal fun String.normalizado(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
