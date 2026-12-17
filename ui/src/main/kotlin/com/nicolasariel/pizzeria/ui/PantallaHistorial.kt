package com.nicolasariel.pizzeria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.EventoHistorial
import com.nicolasariel.pizzeria.datos.modelo.TipoEvento
import com.nicolasariel.pizzeria.utilidades.formatearFechaHora

/** Una línea del registro de actividades: cuándo, qué y quién. Las notas muestran editar/eliminar. */
@Composable
fun LineaHistorial(
    evento: EventoHistorial,
    modifier: Modifier = Modifier,
    onEditar: (() -> Unit)? = null,
    onEliminar: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().testTag("evento_${evento.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "${formatearFechaHora(evento.fecha)} · ${evento.tipo.etiqueta}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(evento.descripcion, style = MaterialTheme.typography.bodyMedium)
            Text("por ${evento.autor}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (evento.editable && onEditar != null) {
            IconButton(onClick = onEditar, modifier = Modifier.testTag("btn_editar_nota_${evento.id}")) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar nota")
            }
        }
        if (evento.editable && onEliminar != null) {
            IconButton(onClick = onEliminar, modifier = Modifier.testTag("btn_eliminar_nota_${evento.id}")) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar nota")
            }
        }
    }
}

/** Historial global de actividades (solo personal): búsqueda de texto y filtro por tipo de evento. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaHistorial(
    estado: EstadoPizzeria,
    onVolver: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    var texto by rememberSaveable { mutableStateOf("") }
    var tipos by remember { mutableStateOf(emptySet<TipoEvento>()) }
    val visibles = remember(estado.historialVisible, texto, tipos) {
        val consulta = texto.trim().lowercase()
        estado.historialVisible.filter { e ->
            (tipos.isEmpty() || e.tipo in tipos) &&
                (consulta.isEmpty() || "${e.descripcion} ${e.autor} ${e.tipo.etiqueta}".lowercase().contains(consulta))
        }
    }

    MarcoPantalla(
        titulo = "Historial de actividades",
        estado = estado,
        onMensajeMostrado = onMensajeMostrado,
        onVolver = onVolver
    ) { relleno, _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(relleno).testTag("lista_historial"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "filtros") {
                Tarjeta {
                    Titulo("Registro (${visibles.size} de ${estado.historialVisible.size})")
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it.take(60) },
                        label = { Text("Buscar en el historial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campo_busqueda_historial")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TipoEvento.entries.forEach { t ->
                            FilterChip(
                                selected = t in tipos,
                                onClick = { tipos = if (t in tipos) tipos - t else tipos + t },
                                label = { Text(t.etiqueta) },
                                modifier = Modifier.testTag("chip_tipo_${t.name}")
                            )
                        }
                    }
                }
            }
            if (visibles.isEmpty()) {
                item(key = "vacio") { Text("No hay actividades que coincidan.", modifier = Modifier.testTag("historial_vacio")) }
            }
            items(visibles, key = { it.id }) { evento ->
                Tarjeta { LineaHistorial(evento) }
            }
        }
    }
}
