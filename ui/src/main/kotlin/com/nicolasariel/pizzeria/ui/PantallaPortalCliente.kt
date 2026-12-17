package com.nicolasariel.pizzeria.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Promocion
import com.nicolasariel.pizzeria.utilidades.formatearFechaHora
import com.nicolasariel.pizzeria.utilidades.formatearPesos

/**
 * Portal del cliente (EFT, "Acceso de usuarios"): solo lectura de **sus** pedidos con cuenta regresiva
 * de entrega, su historial de actividades y los avisos/promociones. Nunca muestra datos de otros clientes.
 */
@Composable
fun PantallaPortalCliente(
    estado: EstadoPizzeria,
    promociones: List<Promocion>,
    onVerDetalle: (Pedido) -> Unit,
    onCerrarSesion: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val ahora by rememberAhora()
    val titulos = listOf("Mis pedidos", "Historial", "Avisos")

    MarcoPantalla(
        titulo = "Hola, ${estado.usuario?.nombre.orEmpty()}",
        estado = estado,
        onMensajeMostrado = onMensajeMostrado,
        acciones = {
            IconButton(onClick = onCerrarSesion, modifier = Modifier.testTag("btn_cerrar_sesion")) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
            }
        }
    ) { relleno, _ ->
        Column(modifier = Modifier.fillMaxSize().padding(relleno)) {
            TabRow(selectedTabIndex = pestana) {
                titulos.forEachIndexed { i, titulo ->
                    Tab(
                        selected = pestana == i,
                        onClick = { pestana = i },
                        text = { Text(titulo, maxLines = 1) },
                        modifier = Modifier.testTag("pestana_$i")
                    )
                }
            }
            AnimatedContent(
                targetState = pestana,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
                label = "pestanas_portal"
            ) { actual ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("portal_lista_$actual"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (actual) {
                        0 -> contenidoPedidos(estado.pedidosVisibles, ahora, onVerDetalle)
                        1 -> contenidoHistorial(estado)
                        else -> contenidoAvisos(estado, promociones)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.contenidoPedidos(
    pedidos: List<Pedido>,
    ahora: Long,
    onVerDetalle: (Pedido) -> Unit
) {
    if (pedidos.isEmpty()) item { Text("Aún no tienes pedidos.", modifier = Modifier.testTag("portal_sin_pedidos")) }
    items(pedidos, key = { it.id }) { pedido ->
        Tarjeta(modifier = Modifier.animateItem().testTag("portal_pedido_${pedido.id}")) {
            Text("Pedido #${pedido.id}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            EtiquetaEstado(pedido.estado, Modifier.testTag("portal_estado_${pedido.id}"))
            Text(textoEntrega(pedido, ahora), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("portal_entrega_${pedido.id}"))
            pedido.items.forEach { item ->
                val tamano = item.tamano?.let { " (${it.etiqueta})" }.orEmpty()
                Text("${item.cantidad} × ${item.producto.nombre}$tamano", style = MaterialTheme.typography.bodySmall)
            }
            Text("Total: ${formatearPesos(pedido.total)}", fontWeight = FontWeight.SemiBold)
            pedido.repartidor?.let { Text("Repartidor: ${it.nombre}", style = MaterialTheme.typography.bodySmall) }
            TextButton(onClick = { onVerDetalle(pedido) }, modifier = Modifier.testTag("portal_btn_detalle_${pedido.id}")) {
                Text("Ver detalle e historial")
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.contenidoHistorial(estado: EstadoPizzeria) {
    val eventos = estado.historialVisible
    if (eventos.isEmpty()) item { Text("Aún no hay actividades.", modifier = Modifier.testTag("portal_sin_historial")) }
    items(eventos, key = { it.id }) { evento ->
        Tarjeta(modifier = Modifier.animateItem()) { LineaHistorial(evento) }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.contenidoAvisos(estado: EstadoPizzeria, promociones: List<Promocion>) {
    item(key = "promos") {
        Tarjeta(modifier = Modifier.testTag("portal_promociones")) {
            Titulo("Promociones de hoy")
            if (promociones.isEmpty()) Text("Hoy no hay promociones vigentes.", style = MaterialTheme.typography.bodySmall)
            promociones.forEach {
                Text(it.titulo, fontWeight = FontWeight.SemiBold)
                Text(it.detalle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val avisos = estado.avisosVisibles
    if (avisos.isEmpty()) item(key = "sin_avisos") { Text("Aún no tienes avisos.", modifier = Modifier.testTag("portal_sin_avisos")) }
    items(avisos, key = { it.id }) { aviso ->
        Tarjeta(modifier = Modifier.animateItem().testTag("aviso_${aviso.id}")) {
            Text("${formatearFechaHora(aviso.fecha)} · ${aviso.tipo.etiqueta}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(aviso.titulo, fontWeight = FontWeight.SemiBold)
            Text(aviso.texto, style = MaterialTheme.typography.bodySmall)
        }
    }
}
