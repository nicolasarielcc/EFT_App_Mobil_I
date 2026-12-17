package com.nicolasariel.pizzeria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Repartidor

data class AccionesRepartidores(
    val onAvanzar: (Pedido) -> Unit,
    val onAsignar: (Pedido, Repartidor) -> Unit,
    val onDisponibilidad: (Repartidor, Boolean) -> Unit
)

/**
 * Coordinación de entregas: cada repartidor con sus pedidos activos (estado actualizable en tiempo real),
 * su disponibilidad, y la lista de pedidos pendientes de asignar.
 */
@Composable
fun PantallaRepartidores(
    estado: EstadoPizzeria,
    acciones: AccionesRepartidores,
    onVolver: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    val ahora by rememberAhora()
    val sinRepartidor = estado.pedidos.filter { !it.estado.esFinal && it.repartidor == null }

    val pendientes: @Composable () -> Unit = {
        Tarjeta(modifier = Modifier.testTag("pedidos_sin_repartidor")) {
            Titulo("Pedidos sin repartidor (${sinRepartidor.size})")
            if (sinRepartidor.isEmpty()) Text("Todos los pedidos activos tienen repartidor.", style = MaterialTheme.typography.bodySmall)
            sinRepartidor.forEach { pedido ->
                Text("#${pedido.id} · ${pedido.cliente.nombre} · ${pedido.estado.etiqueta}", fontWeight = FontWeight.SemiBold)
                Text(pedido.direccion, style = MaterialTheme.typography.bodySmall)
                SelectorDesplegable(
                    etiqueta = "Asignar",
                    textoActual = "Elegir repartidor",
                    opciones = estado.repartidores.filter { it.disponible },
                    textoOpcion = { "${it.nombre} · ${it.zona}" },
                    onSeleccion = { acciones.onAsignar(pedido, it) },
                    modifier = Modifier.testTag("asignar_${pedido.id}")
                )
            }
        }
    }
    val tarjeta: @Composable (Repartidor, Modifier) -> Unit = { repartidor, modificador ->
                val activos = estado.pedidos.filter { it.repartidor?.id == repartidor.id && !it.estado.esFinal }
                Tarjeta(modifier = modificador.testTag("repartidor_${repartidor.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Text(repartidor.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Zona ${repartidor.zona} · ${repartidor.telefono}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (repartidor.disponible) "Disponible" else if (activos.isNotEmpty()) "En reparto" else "No disponible",
                                color = if (repartidor.disponible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("disponibilidad_${repartidor.id}")
                            )
                        }
                        Switch(
                            checked = repartidor.disponible,
                            onCheckedChange = { acciones.onDisponibilidad(repartidor, it) },
                            modifier = Modifier
                                .testTag("switch_disponible_${repartidor.id}")
                                .semantics { contentDescription = "Disponibilidad de ${repartidor.nombre}" }
                        )
                    }
                    activos.forEach { pedido ->
                        Text("Pedido #${pedido.id} · ${pedido.cliente.nombre}", fontWeight = FontWeight.SemiBold)
                        Text("${pedido.direccion} · ${textoEntrega(pedido, ahora)}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            EtiquetaEstado(pedido.estado)
                            Button(
                                onClick = { acciones.onAvanzar(pedido) },
                                modifier = Modifier.testTag("btn_entrega_${pedido.id}")
                            ) { Text(pedido.estado.siguiente()?.let { "Pasar a: ${it.etiqueta}" } ?: "Finalizado", maxLines = 1) }
                        }
                    }
                    if (activos.isEmpty()) Text("Sin pedidos asignados.", style = MaterialTheme.typography.bodySmall)
                }
    }

    MarcoPantalla(titulo = "Repartidores", estado = estado, onMensajeMostrado = onMensajeMostrado, onVolver = onVolver) { relleno, expandido ->
        if (expandido) {
            // Pantallas anchas: tarjetas de repartidores en dos o más columnas; los pendientes ocupan todo el ancho.
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 340.dp),
                modifier = Modifier.fillMaxSize().padding(relleno).testTag("lista_repartidores"),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "pendientes", span = { GridItemSpan(maxLineSpan) }) { pendientes() }
                items(estado.repartidores, key = { it.id }) { repartidor -> tarjeta(repartidor, Modifier.animateItem()) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(relleno).testTag("lista_repartidores"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "pendientes") { pendientes() }
                items(estado.repartidores, key = { it.id }) { repartidor -> tarjeta(repartidor, Modifier.animateItem()) }
            }
        }
    }
}
