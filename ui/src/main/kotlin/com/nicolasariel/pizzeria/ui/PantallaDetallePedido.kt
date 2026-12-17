package com.nicolasariel.pizzeria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.EventoHistorial
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Repartidor
import com.nicolasariel.pizzeria.utilidades.formatearFechaHora
import com.nicolasariel.pizzeria.utilidades.formatearPesos

data class AccionesDetalle(
    val onCompartir: (Pedido) -> Unit,
    val onAvanzar: (Pedido) -> Unit,
    val onAsignar: (Pedido, Repartidor) -> Unit,
    val onAgregarNota: (Int, String, (Result<EventoHistorial>) -> Unit) -> Unit,
    val onEditarNota: (Int, String, (Result<EventoHistorial>) -> Unit) -> Unit,
    val onEliminarNota: (Int) -> Unit
)

/**
 * Detalle/confirmación de un pedido con su **historial de actividades**. El personal puede avanzar el
 * estado, asignar repartidor y crear/editar/eliminar notas; el cliente solo consulta su propio pedido.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaDetallePedido(
    idPedido: Int?,
    estado: EstadoPizzeria,
    acciones: AccionesDetalle,
    onVolver: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    // Para un cliente, `pedidosVisibles` solo contiene los suyos: un enlace a pedido ajeno no muestra nada.
    val pedido = idPedido?.let { id -> estado.pedidosVisibles.firstOrNull { it.id == id } }
    val ahora by rememberAhora()

    MarcoPantalla(
        titulo = if (pedido != null) "Pedido #${pedido.id}" else "Pedido",
        estado = estado,
        onMensajeMostrado = onMensajeMostrado,
        onVolver = onVolver
    ) { relleno, _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = AnchoMaximoContenido),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pedido == null) {
                    Tarjeta {
                        Text("Pedido no disponible", style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("pedido_no_disponible"))
                        Text("No existe o no tienes acceso a este pedido.")
                    }
                    return@Column
                }
                val historial = remember(estado.historialVisible, pedido.id) {
                    estado.historialVisible.filter { it.pedidoId == pedido.id }
                }
                Tarjeta(modifier = Modifier.testTag("detalle_pedido")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Titulo(pedido.cliente.nombre)
                        EtiquetaEstado(pedido.estado, Modifier.testTag("detalle_estado"))
                    }
                    Text(textoEntrega(pedido, ahora), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("detalle_entrega"))
                    pedido.entregaEstimada?.let { FilaDato("Entrega comprometida", formatearFechaHora(it)) }
                    pedido.items.forEach { item ->
                        val tamano = item.tamano?.let { " (${it.etiqueta})" }.orEmpty()
                        Text("${item.cantidad} × ${item.producto.nombre}$tamano = ${formatearPesos(item.subtotal)}")
                    }
                    FilaDato("Total", formatearPesos(pedido.total))
                    FilaDato("Dirección", pedido.direccion)
                    if (pedido.preferenciasEntrega.isNotBlank()) FilaDato("Preferencias", pedido.preferenciasEntrega)
                    FilaDato("Repartidor", pedido.repartidor?.nombre ?: "Sin asignar")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (estado.esPersonal) {
                            Button(
                                onClick = { acciones.onAvanzar(pedido) },
                                enabled = !pedido.estado.esFinal,
                                modifier = Modifier.testTag("btn_detalle_actualizar")
                            ) { Text(pedido.estado.siguiente()?.let { "Pasar a: ${it.etiqueta}" } ?: "Finalizado") }
                        }
                        OutlinedButton(onClick = { acciones.onCompartir(pedido) }, modifier = Modifier.testTag("btn_detalle_compartir")) {
                            Text("Compartir")
                        }
                    }
                }

                if (estado.esPersonal && !pedido.estado.esFinal) {
                    Tarjeta {
                        Titulo("Asignar repartidor")
                        SelectorDesplegable(
                            etiqueta = "Repartidor",
                            textoActual = pedido.repartidor?.nombre ?: "Elegir",
                            opciones = estado.repartidores.filter { it.disponible },
                            textoOpcion = { "${it.nombre} · ${it.zona}" },
                            onSeleccion = { acciones.onAsignar(pedido, it) },
                            modifier = Modifier.testTag("selector_repartidor")
                        )
                        if (estado.repartidores.none { it.disponible }) Text("No hay repartidores disponibles.", style = MaterialTheme.typography.bodySmall)
                    }
                }

                SeccionHistorial(pedido, historial, estado.esPersonal, acciones)
            }
        }
    }
}

@Composable
private fun SeccionHistorial(
    pedido: Pedido,
    historial: List<EventoHistorial>,
    puedeEditar: Boolean,
    acciones: AccionesDetalle
) {
    var texto by remember { mutableStateOf("") }
    var editando by remember { mutableStateOf<EventoHistorial?>(null) }
    var porEliminar by remember { mutableStateOf<EventoHistorial?>(null) }
    val valida = texto.trim().length in 3..200

    Tarjeta(modifier = Modifier.testTag("historial_pedido")) {
        Titulo("Historial de actividades (${historial.size})")
        if (historial.isEmpty()) Text("Aún no hay actividades.", style = MaterialTheme.typography.bodySmall)
        historial.forEach { evento ->
            LineaHistorial(
                evento = evento,
                onEditar = if (puedeEditar) ({ editando = evento; texto = evento.descripcion }) else null,
                onEliminar = if (puedeEditar) ({ porEliminar = evento }) else null
            )
        }
        if (puedeEditar) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it.take(200) },
                label = { Text(if (editando != null) "Editar nota" else "Nueva nota") },
                isError = texto.isNotEmpty() && !valida,
                supportingText = { Text(if (texto.isNotEmpty() && !valida) "Entre 3 y 200 caracteres" else "${texto.length}/200") },
                modifier = Modifier.fillMaxWidth().testTag("campo_nota")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val alTerminar: (Result<EventoHistorial>) -> Unit = { if (it.isSuccess) { texto = ""; editando = null } }
                        editando?.let { acciones.onEditarNota(it.id, texto, alTerminar) } ?: acciones.onAgregarNota(pedido.id, texto, alTerminar)
                    },
                    enabled = valida,
                    modifier = Modifier.testTag("btn_guardar_nota")
                ) { Text(if (editando != null) "Guardar cambios" else "Agregar nota") }
                if (editando != null) {
                    OutlinedButton(onClick = { editando = null; texto = "" }, modifier = Modifier.testTag("btn_cancelar_nota")) { Text("Cancelar") }
                }
            }
        }
    }

    porEliminar?.let { nota ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar nota") },
            text = { Text("¿Eliminar la nota \"${nota.descripcion}\"?") },
            confirmButton = {
                TextButton(
                    onClick = { porEliminar = null; acciones.onEliminarNota(nota.id) },
                    modifier = Modifier.testTag("btn_confirmar_eliminar_nota")
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } }
        )
    }
}
