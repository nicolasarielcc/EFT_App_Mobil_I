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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.reglas.OrdenClientes
import com.nicolasariel.pizzeria.datos.reglas.filtrarYOrdenar
import com.nicolasariel.pizzeria.utilidades.Validaciones

data class AccionesClientes(
    val onRegistrar: (Cliente, (Result<Unit>) -> Unit) -> Unit,
    val onActualizar: (String, Cliente, (Result<Unit>) -> Unit) -> Unit,
    val onEliminar: (Cliente) -> Unit
)

/**
 * Gestión de clientes (CRUD): alta y edición con validación en tiempo real, listado con búsqueda y
 * orden, y eliminación con confirmación. En pantallas anchas formulario y listado van en dos columnas.
 */
@Composable
fun PantallaClientes(
    estado: EstadoPizzeria,
    acciones: AccionesClientes,
    onVolver: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    var editando by remember { mutableStateOf<Cliente?>(null) }
    var texto by rememberSaveable { mutableStateOf("") }
    var orden by rememberSaveable { mutableStateOf(OrdenClientes.NOMBRE_AZ) }
    val visibles = remember(estado.clientes, texto, orden) { estado.clientes.filtrarYOrdenar(texto, orden) }

    MarcoPantalla(titulo = "Clientes", estado = estado, onMensajeMostrado = onMensajeMostrado, onVolver = onVolver) { relleno, expandido ->
        val formulario: @Composable () -> Unit = {
            FormularioCliente(editando, acciones) { editando = null }
        }
        val lista: LazyListScope.() -> Unit = {
            item(key = "busqueda") {
                Tarjeta {
                    Titulo("Clientes (${visibles.size} de ${estado.clientes.size})")
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it.take(60) },
                        label = { Text("Buscar (nombre, correo, teléfono, preferencias)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campo_busqueda_clientes")
                    )
                    SelectorDesplegable(
                        etiqueta = "Ordenar por",
                        textoActual = orden.etiqueta,
                        opciones = OrdenClientes.entries.toList(),
                        textoOpcion = { it.etiqueta },
                        onSeleccion = { orden = it },
                        modifier = Modifier.testTag("selector_orden_clientes")
                    )
                }
            }
            if (visibles.isEmpty()) {
                item(key = "vacio") { Text("No hay clientes que coincidan.", modifier = Modifier.testTag("clientes_vacio")) }
            }
            items(visibles, key = { it.correo }) { cliente ->
                TarjetaCliente(
                    cliente = cliente,
                    pedidos = estado.pedidos.count { it.cliente.correo == cliente.correo },
                    onEditar = { editando = cliente },
                    onEliminar = { acciones.onEliminar(cliente) },
                    modifier = Modifier.animateItem()
                )
            }
        }
        if (expandido) {
            Row(modifier = Modifier.fillMaxSize().padding(relleno)) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) { formulario() }
                LazyColumn(
                    modifier = Modifier.weight(1f).testTag("lista_clientes"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = lista
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(relleno).testTag("lista_clientes"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "formulario") { formulario() }
                lista()
            }
        }
    }
}

@Composable
private fun FormularioCliente(editando: Cliente?, acciones: AccionesClientes, onTerminar: () -> Unit) {
    var reinicio by remember { mutableIntStateOf(0) }
    key(editando?.correo, reinicio) {
        var nombre by remember { mutableStateOf(editando?.nombre ?: "") }
        var correo by remember { mutableStateOf(editando?.correo ?: "") }
        var telefono by remember { mutableStateOf(editando?.telefono ?: "") }
        var direccion by remember { mutableStateOf(editando?.direccion ?: "") }
        var preferencias by remember { mutableStateOf(editando?.preferencias ?: "") }

        val nombreValido = Validaciones.validarNombre(nombre)
        val correoValido = Validaciones.validarCorreo(correo)
        val telefonoValido = Validaciones.validarTelefono(telefono)
        val direccionValida = direccion.isBlank() || Validaciones.validarDireccion(direccion)
        val valido = nombreValido && correoValido && telefonoValido && direccionValida

        Tarjeta(modifier = Modifier.testTag("formulario_cliente")) {
            Titulo(if (editando != null) "Editar cliente" else "Nuevo cliente")
            OutlinedTextField(
                value = nombre, onValueChange = { nombre = it.take(60) }, label = { Text("Nombre") },
                isError = nombre.isNotEmpty() && !nombreValido,
                supportingText = { if (nombre.isNotEmpty() && !nombreValido) Text("De 3 a 60 letras") },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_nombre")
            )
            OutlinedTextField(
                value = correo, onValueChange = { correo = it.take(80) }, label = { Text("Correo") },
                isError = correo.isNotEmpty() && !correoValido,
                supportingText = { if (correo.isNotEmpty() && !correoValido) Text("Usa el formato nombre@dominio.cl") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_correo_cliente")
            )
            OutlinedTextField(
                value = telefono, onValueChange = { telefono = it.filter { c -> c.isDigit() || c in "+ ()-" }.take(20) },
                label = { Text("Teléfono") },
                isError = telefono.isNotEmpty() && !telefonoValido,
                supportingText = {
                    Text(
                        if (telefono.isNotEmpty() && !telefonoValido) "Entre 10 y 12 dígitos"
                        else if (telefonoValido) "Se guardará como ${Validaciones.formatearTelefono(telefono)}" else "Ej.: 9 1234 5678"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_telefono")
            )
            OutlinedTextField(
                value = direccion, onValueChange = { direccion = it.take(80) }, label = { Text("Dirección (opcional)") },
                isError = !direccionValida,
                supportingText = { if (!direccionValida) Text("De 5 a 80 caracteres") },
                singleLine = true, modifier = Modifier.fillMaxWidth().testTag("campo_direccion_cliente")
            )
            OutlinedTextField(
                value = preferencias, onValueChange = { preferencias = it.take(120) },
                label = { Text("Preferencias de compra (opcional)") },
                supportingText = { Text("Ej.: sin cebolla, masa delgada (${preferencias.length}/120)") },
                modifier = Modifier.fillMaxWidth().testTag("campo_preferencias_cliente")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val cliente = Cliente(nombre.trim(), correo.trim(), telefono, direccion.trim(), preferencias.trim())
                        val alTerminar: (Result<Unit>) -> Unit = { if (it.isSuccess) { reinicio++; onTerminar() } }
                        if (editando != null) acciones.onActualizar(editando.correo, cliente, alTerminar)
                        else acciones.onRegistrar(cliente, alTerminar)
                    },
                    enabled = valido,
                    modifier = Modifier.weight(1f).testTag("btn_guardar_cliente")
                ) { Text(if (editando != null) "Guardar cambios" else "Registrar cliente", maxLines = 1) }
                if (editando != null) {
                    OutlinedButton(onClick = onTerminar, modifier = Modifier.testTag("btn_cancelar_edicion_cliente")) { Text("Cancelar") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaCliente(
    cliente: Cliente,
    pedidos: Int,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmar by remember { mutableStateOf(false) }
    Tarjeta(modifier = modifier.testTag("cliente_${cliente.correo}")) {
        Text(cliente.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(cliente.correo, style = MaterialTheme.typography.bodyMedium)
        Text(cliente.telefono, style = MaterialTheme.typography.bodyMedium)
        if (cliente.direccion.isNotBlank()) Text(cliente.direccion, style = MaterialTheme.typography.bodySmall)
        if (cliente.preferencias.isNotBlank()) Text("Preferencias: ${cliente.preferencias}", style = MaterialTheme.typography.bodySmall)
        Text("$pedidos pedido(s) registrados", style = MaterialTheme.typography.bodySmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEditar, modifier = Modifier.testTag("btn_editar_cliente_${cliente.correo}")) { Text("Editar") }
            OutlinedButton(onClick = { confirmar = true }, modifier = Modifier.testTag("btn_eliminar_cliente_${cliente.correo}")) { Text("Eliminar") }
        }
    }
    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("Eliminar cliente") },
            text = { Text("¿Eliminar a ${cliente.nombre}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmar = false; onEliminar() }, modifier = Modifier.testTag("btn_confirmar_eliminar_cliente")) {
                    Text("Sí, eliminar")
                }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("No") } }
        )
    }
}
