package com.nicolasariel.pizzeria.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.datos.modelo.CategoriaProducto
import com.nicolasariel.pizzeria.datos.modelo.Cliente
import com.nicolasariel.pizzeria.datos.modelo.EstadoPedido
import com.nicolasariel.pizzeria.datos.modelo.ItemPedido
import com.nicolasariel.pizzeria.datos.modelo.Pedido
import com.nicolasariel.pizzeria.datos.modelo.Producto
import com.nicolasariel.pizzeria.datos.modelo.Repartidor
import com.nicolasariel.pizzeria.datos.modelo.TamanoPizza
import com.nicolasariel.pizzeria.datos.reglas.FiltroPedidos
import com.nicolasariel.pizzeria.datos.reglas.OrdenPedidos
import com.nicolasariel.pizzeria.datos.reglas.contarPorEstado
import com.nicolasariel.pizzeria.datos.reglas.filtrarYOrdenar
import com.nicolasariel.pizzeria.datos.repositorio.EdicionPedido
import com.nicolasariel.pizzeria.datos.repositorio.SolicitudPedido
import com.nicolasariel.pizzeria.utilidades.Validaciones
import com.nicolasariel.pizzeria.utilidades.formatearPesos

/** Acciones que la pantalla de pedidos delega en quien la usa (Activity/ViewModel). */
data class AccionesPedidos(
    val onRegistrar: (SolicitudPedido, (Result<Pedido>) -> Unit) -> Unit,
    val onEditar: (Int, EdicionPedido, (Result<Pedido>) -> Unit) -> Unit,
    val onAvanzar: (Pedido) -> Unit,
    val onCancelar: (Pedido) -> Unit,
    val onEliminar: (Pedido) -> Unit,
    val onCompartir: (Pedido) -> Unit,
    val onVerDetalle: (Pedido) -> Unit,
    val onExportarCsv: () -> Unit
)

/**
 * Gestión de pedidos (EFT, Pasos 2 y 3): formulario de alta/edición con validación en tiempo real y
 * listado dinámico (`LazyColumn`) con búsqueda, categorías por estado, filtros avanzados y orden.
 * En pantallas anchas el formulario y el listado se muestran lado a lado.
 */
@Composable
fun PantallaPedidos(
    estado: EstadoPizzeria,
    acciones: AccionesPedidos,
    onVolver: () -> Unit,
    onMensajeMostrado: () -> Unit
) {
    var editando by remember { mutableStateOf<Pedido?>(null) }
    var formularioAbierto by rememberSaveable { mutableStateOf(false) }

    // Estado del filtro elevado aquí: sobrevive a recomposiciones y alimenta la lista.
    var texto by rememberSaveable { mutableStateOf("") }
    var estadosElegidos by remember { mutableStateOf(emptySet<EstadoPedido>()) }
    var idRepartidor by rememberSaveable { mutableStateOf<Int?>(null) }
    var soloAtrasados by rememberSaveable { mutableStateOf(false) }
    var orden by rememberSaveable { mutableStateOf(OrdenPedidos.MAS_RECIENTES) }

    val ahora by rememberAhora()
    val filtro = FiltroPedidos(texto, estadosElegidos, idRepartidor, soloAtrasados)
    val visibles = remember(estado.pedidos, filtro, orden, ahora) { estado.pedidos.filtrarYOrdenar(filtro, orden, ahora) }
    val conteo = remember(estado.pedidos) { estado.pedidos.contarPorEstado() }

    val panel: @Composable () -> Unit = {
        PanelFiltros(
            texto = texto, onTexto = { texto = it },
            conteo = conteo, estadosElegidos = estadosElegidos,
            onAlternarEstado = { e -> estadosElegidos = if (e in estadosElegidos) estadosElegidos - e else estadosElegidos + e },
            orden = orden, onOrden = { orden = it },
            repartidores = estado.repartidores, idRepartidor = idRepartidor, onRepartidor = { idRepartidor = it },
            soloAtrasados = soloAtrasados, onAtrasados = { soloAtrasados = it },
            filtroActivo = filtro.activo,
            onLimpiar = { texto = ""; estadosElegidos = emptySet(); idRepartidor = null; soloAtrasados = false },
            mostrados = visibles.size, total = estado.pedidos.size,
            onExportarCsv = acciones.onExportarCsv
        )
    }

    MarcoPantalla(
        titulo = "Pedidos",
        estado = estado,
        onMensajeMostrado = onMensajeMostrado,
        onVolver = onVolver
    ) { relleno, expandido ->
        val formulario: @Composable () -> Unit = {
            FormularioPedido(
                estado = estado,
                editando = editando,
                onRegistrar = acciones.onRegistrar,
                onEditar = acciones.onEditar,
                onTerminar = { editando = null; formularioAbierto = false }
            )
        }
        if (expandido) {
            Row(modifier = Modifier.fillMaxSize().padding(relleno)) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) { formulario() }
                LazyColumn(
                    modifier = Modifier.weight(1.2f).testTag("lista_pedidos"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "panel") { panel() }
                    tarjetas(visibles, ahora, acciones) { editando = it }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(relleno).testTag("lista_pedidos"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "formulario") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { formularioAbierto = !formularioAbierto; if (!formularioAbierto) editando = null },
                            modifier = Modifier.fillMaxWidth().testTag("btn_nuevo_pedido")
                        ) { Text(if (formularioAbierto || editando != null) "Ocultar formulario" else "Nuevo pedido") }
                        AnimatedVisibility(
                            visible = formularioAbierto || editando != null,
                            enter = fadeIn(tween(300)),
                            exit = fadeOut(tween(200))
                        ) { formulario() }
                    }
                }
                item(key = "panel") { panel() }
                tarjetas(visibles, ahora, acciones) { editando = it; formularioAbierto = true }
            }
        }
    }
}

/** Items de la lista: cada tarjeta aparece/desaparece/se reubica con animación (`animateItem`). */
private fun LazyListScope.tarjetas(
    pedidos: List<Pedido>,
    ahora: Long,
    acciones: AccionesPedidos,
    onEditar: (Pedido) -> Unit
) {
    if (pedidos.isEmpty()) {
        item(key = "vacio") {
            Text(
                "No hay pedidos que coincidan con los filtros.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(8.dp).testTag("sin_resultados")
            )
        }
    }
    items(pedidos, key = { it.id }) { pedido ->
        TarjetaPedido(
            pedido = pedido,
            ahora = ahora,
            acciones = acciones,
            onEditar = { onEditar(pedido) },
            modifier = Modifier.animateItem()
        )
    }
}

// ------------------------------------------------------------------------------------------------- filtros

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelFiltros(
    texto: String,
    onTexto: (String) -> Unit,
    conteo: Map<EstadoPedido, Int>,
    estadosElegidos: Set<EstadoPedido>,
    onAlternarEstado: (EstadoPedido) -> Unit,
    orden: OrdenPedidos,
    onOrden: (OrdenPedidos) -> Unit,
    repartidores: List<Repartidor>,
    idRepartidor: Int?,
    onRepartidor: (Int?) -> Unit,
    soloAtrasados: Boolean,
    onAtrasados: (Boolean) -> Unit,
    filtroActivo: Boolean,
    onLimpiar: () -> Unit,
    mostrados: Int,
    total: Int,
    onExportarCsv: () -> Unit
) {
    Tarjeta {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Titulo(if (filtroActivo) "Pedidos ($mostrados de $total)" else "Pedidos registrados ($total)")
            OutlinedButton(
                onClick = onExportarCsv,
                enabled = total > 0,
                modifier = Modifier.testTag("btn_exportar_csv")
            ) { Text("Exportar CSV") }
        }
        OutlinedTextField(
            value = texto,
            onValueChange = { onTexto(it.take(60)) },
            label = { Text("Buscar (n.º, cliente, producto, dirección)") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (texto.isNotEmpty()) {
                    IconButton(onClick = { onTexto("") }, modifier = Modifier.testTag("btn_borrar_busqueda")) {
                        Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("campo_busqueda")
        )
        // Categorías: un chip por estado con su cantidad (se pueden combinar varios).
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EstadoPedido.entries.forEach { e ->
                FilterChip(
                    selected = e in estadosElegidos,
                    onClick = { onAlternarEstado(e) },
                    label = { Text("${e.etiqueta} (${conteo[e] ?: 0})") },
                    modifier = Modifier.testTag("chip_estado_${e.name}")
                )
            }
            FilterChip(
                selected = soloAtrasados,
                onClick = { onAtrasados(!soloAtrasados) },
                label = { Text("Solo atrasados") },
                modifier = Modifier.testTag("chip_atrasados")
            )
        }
        SelectorDesplegable(
            etiqueta = "Ordenar por",
            textoActual = orden.etiqueta,
            opciones = OrdenPedidos.entries.toList(),
            textoOpcion = { it.etiqueta },
            onSeleccion = onOrden,
            modifier = Modifier.testTag("selector_orden")
        )
        SelectorDesplegable(
            etiqueta = "Repartidor",
            textoActual = repartidores.firstOrNull { it.id == idRepartidor }?.nombre ?: "Todos",
            opciones = listOf<Repartidor?>(null) + repartidores,
            textoOpcion = { it?.nombre ?: "Todos" },
            onSeleccion = { onRepartidor(it?.id) },
            modifier = Modifier.testTag("selector_filtro_repartidor")
        )
        if (filtroActivo) {
            TextButton(onClick = onLimpiar, modifier = Modifier.testTag("btn_limpiar_filtros")) { Text("Limpiar filtros") }
        }
    }
}

// ------------------------------------------------------------------------------------------------- formulario

/**
 * Formulario de pedido: cliente, pizza, tamaño, ingredientes, cantidad, dirección, preferencias de
 * entrega y plazo. Valida cada campo mientras se escribe y deshabilita el botón hasta que todo es válido.
 * Si [editando] no es `null` modifica ese pedido en lugar de crear uno nuevo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioPedido(
    estado: EstadoPizzeria,
    editando: Pedido?,
    onRegistrar: (SolicitudPedido, (Result<Pedido>) -> Unit) -> Unit,
    onEditar: (Int, EdicionPedido, (Result<Pedido>) -> Unit) -> Unit,
    onTerminar: () -> Unit
) {
    var reinicio by remember { mutableIntStateOf(0) }
    // key(): al cambiar de pedido en edición, o tras guardar, los campos se reinician con los valores correspondientes.
    key(editando?.id ?: -1, reinicio) {
        val pizzas = estado.productos.filter { it.categoria == CategoriaProducto.PIZZA }
        val ingredientes = estado.productos.filter { it.categoria == CategoriaProducto.INGREDIENTE }
        val pizzaActual = editando?.items?.firstOrNull { it.producto.categoria == CategoriaProducto.PIZZA }

        var clienteElegido by remember { mutableStateOf<Cliente?>(editando?.cliente) }
        var pizzaElegida by remember { mutableStateOf<Producto?>(pizzaActual?.producto) }
        var tamano by remember { mutableStateOf(pizzaActual?.tamano ?: TamanoPizza.MEDIANA) }
        var extras by remember {
            mutableStateOf(editando?.items?.filter { it.producto.categoria == CategoriaProducto.INGREDIENTE }?.map { it.producto.id }?.toSet() ?: emptySet())
        }
        var cantidadTexto by remember { mutableStateOf(pizzaActual?.cantidad?.toString() ?: "1") }
        var direccion by remember { mutableStateOf(editando?.direccion ?: "") }
        var preferencias by remember { mutableStateOf(editando?.preferenciasEntrega ?: "") }
        var minutosTexto by remember { mutableStateOf(if (editando == null) "30" else "") }

        val cliente = clienteElegido ?: estado.clientes.firstOrNull()
        val pizza = pizzaElegida ?: pizzas.firstOrNull()
        val cantidad = cantidadTexto.toIntOrNull()
        val cantidadValida = cantidad != null && Validaciones.validarCantidad(cantidad)
        val direccionValida = Validaciones.validarDireccion(direccion)
        val minutos = minutosTexto.toIntOrNull()
        val minutosValidos = if (editando != null && minutosTexto.isEmpty()) true else minutos != null && Validaciones.validarMinutos(minutos)
        val formularioValido = cliente != null && pizza != null && cantidadValida && direccionValida && minutosValidos

        // Al elegir un cliente sin dirección escrita, se propone la dirección que ya tiene registrada.
        LaunchedEffect(cliente?.correo) {
            if (editando == null && direccion.isBlank()) direccion = cliente?.direccion.orEmpty()
        }

        val totalPrevio = if (pizza != null && cantidad != null && cantidadValida) {
            val lineas = buildList {
                add(ItemPedido(pizza, cantidad, tamano))
                ingredientes.filter { it.id in extras }.forEach { add(ItemPedido(it, cantidad)) }
                editando?.items?.filter { it.producto.categoria == CategoriaProducto.BEBIDA }?.let { addAll(it) }
            }
            lineas.sumOf { it.subtotal }
        } else 0

        Tarjeta(modifier = Modifier.testTag("formulario_pedido")) {
            Titulo(if (editando != null) "Editar pedido #${editando.id}" else "Nuevo pedido")
            if (editando != null) {
                Text("Cliente: ${editando.cliente.nombre}", style = MaterialTheme.typography.bodyMedium)
                Text("Pizza: ${pizzaActual?.producto?.nombre.orEmpty()}", style = MaterialTheme.typography.bodyMedium)
            } else {
                SelectorDesplegable(
                    etiqueta = "Cliente",
                    textoActual = cliente?.nombre ?: "Sin clientes",
                    opciones = estado.clientes,
                    textoOpcion = { it.nombre },
                    onSeleccion = { clienteElegido = it; if (direccion.isBlank() || direccion == cliente?.direccion) direccion = it.direccion },
                    modifier = Modifier.testTag("selector_cliente")
                )
                SelectorDesplegable(
                    etiqueta = "Pizza",
                    textoActual = pizza?.let { "${it.nombre} (${formatearPesos(it.precio)})" } ?: "Sin pizzas",
                    opciones = pizzas,
                    textoOpcion = { "${it.nombre} (${formatearPesos(it.precio)})" },
                    onSeleccion = { pizzaElegida = it },
                    modifier = Modifier.testTag("selector_producto")
                )
            }
            Text("Tamaño", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TamanoPizza.entries.forEach { t ->
                    FilterChip(
                        selected = tamano == t,
                        onClick = { tamano = t },
                        label = { Text(t.etiqueta) },
                        modifier = Modifier.testTag("chip_tamano_${t.name}")
                    )
                }
            }
            Text("Ingredientes extra (uno por pizza)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ingredientes.forEach { ing ->
                    FilterChip(
                        selected = ing.id in extras,
                        onClick = { extras = if (ing.id in extras) extras - ing.id else extras + ing.id },
                        label = { Text("${ing.nombre} +${formatearPesos(ing.precio)}") },
                        modifier = Modifier.testTag("chip_ingrediente_${ing.id}")
                    )
                }
            }
            OutlinedTextField(
                value = cantidadTexto,
                onValueChange = { cantidadTexto = it.filter(Char::isDigit).take(3) },
                label = { Text("Cantidad (1-100)") },
                isError = !cantidadValida,
                supportingText = { Text(if (!cantidadValida) "Ingrese un número entre 1 y 100" else "Unidades de pizza") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("campo_cantidad")
            )
            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it.take(80) },
                label = { Text("Dirección de entrega") },
                isError = direccion.isNotEmpty() && !direccionValida,
                supportingText = {
                    Text(
                        if (direccion.isNotEmpty() && !direccionValida) "De 5 a 80 caracteres: letras, números y . , # - /"
                        else "Ej.: Av. Siempre Viva 742 (${direccion.length}/80)"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("campo_direccion")
            )
            OutlinedTextField(
                value = preferencias,
                onValueChange = { preferencias = it.take(100) },
                label = { Text("Preferencias de entrega (opcional)") },
                supportingText = { Text("Ej.: tocar el timbre, dejar en conserjería (${preferencias.length}/100)") },
                modifier = Modifier.fillMaxWidth().testTag("campo_preferencias")
            )
            OutlinedTextField(
                value = minutosTexto,
                onValueChange = { minutosTexto = it.filter(Char::isDigit).take(3) },
                label = { Text(if (editando == null) "Entrega en (minutos)" else "Reprogramar entrega en (minutos)") },
                isError = !minutosValidos,
                supportingText = {
                    Text(
                        if (!minutosValidos) "Ingrese entre ${Validaciones.MINUTOS_MINIMOS} y ${Validaciones.MINUTOS_MAXIMOS} minutos"
                        else if (editando == null) "Con ese plazo se programan los avisos automáticos" else "Déjalo vacío para mantener la hora actual"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("campo_minutos")
            )
            Text(
                "Total estimado: ${formatearPesos(totalPrevio)}",
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("total_previo")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (!formularioValido) return@Button
                        val alTerminar: (Result<Pedido>) -> Unit = { if (it.isSuccess) { reinicio++; onTerminar() } }
                        if (editando != null) {
                            onEditar(
                                editando.id,
                                EdicionPedido(direccion.trim(), preferencias.trim(), cantidad!!, tamano, extras.toList(), minutos),
                                alTerminar
                            )
                        } else {
                            onRegistrar(
                                SolicitudPedido(
                                    correoCliente = cliente!!.correo, idPizza = pizza!!.id, cantidad = cantidad!!,
                                    direccion = direccion.trim(), tamano = tamano, idsIngredientes = extras.toList(),
                                    preferenciasEntrega = preferencias.trim(), minutosEntrega = minutos!!
                                ),
                                alTerminar
                            )
                        }
                    },
                    enabled = formularioValido,
                    modifier = Modifier.weight(1f).testTag("btn_registrar_pedido")
                ) { Text(if (editando != null) "Guardar cambios" else "Registrar pedido", maxLines = 1) }
                if (editando != null) {
                    OutlinedButton(onClick = onTerminar, modifier = Modifier.testTag("btn_cancelar_edicion")) { Text("Cancelar") }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------- tarjeta

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaPedido(
    pedido: Pedido,
    ahora: Long,
    acciones: AccionesPedidos,
    onEditar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmarCancelar by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    val atrasado = pedido.atrasado(ahora)

    Tarjeta(modifier = modifier.testTag("pedido_${pedido.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                pedido.cliente.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { acciones.onCompartir(pedido) }, modifier = Modifier.testTag("btn_compartir_${pedido.id}")) {
                Icon(Icons.Filled.Share, contentDescription = "Compartir pedido ${pedido.id}")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Pedido #${pedido.id} ·", style = MaterialTheme.typography.bodyMedium)
            EtiquetaEstado(pedido.estado, Modifier.testTag("estado_${pedido.id}"))
        }
        Text(
            textoEntrega(pedido, ahora),
            style = MaterialTheme.typography.bodySmall,
            color = if (atrasado) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (atrasado) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.testTag("entrega_${pedido.id}")
        )
        pedido.items.forEach { item ->
            val tamano = item.tamano?.let { " (${it.etiqueta})" }.orEmpty()
            Text(
                "${item.cantidad} × ${item.producto.nombre}$tamano = ${formatearPesos(item.subtotal)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (pedido.preferenciasEntrega.isNotBlank()) {
            Text("Preferencias: ${pedido.preferenciasEntrega}", style = MaterialTheme.typography.bodySmall)
        }
        pedido.repartidor?.let { Text("Repartidor: ${it.nombre}", style = MaterialTheme.typography.bodySmall) }
        Text("Total: ${formatearPesos(pedido.total)}", fontWeight = FontWeight.SemiBold)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { acciones.onAvanzar(pedido) },
                enabled = !pedido.estado.esFinal,
                modifier = Modifier.testTag("btn_actualizar_${pedido.id}")
            ) { Text(pedido.estado.siguiente()?.let { "Pasar a: ${it.etiqueta}" } ?: "Finalizado", maxLines = 1) }
            OutlinedButton(
                onClick = onEditar,
                enabled = !pedido.estado.esFinal,
                modifier = Modifier.testTag("btn_editar_${pedido.id}")
            ) { Text("Editar", maxLines = 1) }
            OutlinedButton(
                onClick = { confirmarCancelar = true },
                enabled = !pedido.estado.esFinal,
                modifier = Modifier.testTag("btn_cancelar_${pedido.id}")
            ) { Text("Cancelar", maxLines = 1) }
            OutlinedButton(
                onClick = { confirmarEliminar = true },
                modifier = Modifier.testTag("btn_eliminar_${pedido.id}")
            ) { Text("Eliminar", maxLines = 1) }
            TextButton(onClick = { acciones.onVerDetalle(pedido) }, modifier = Modifier.testTag("btn_detalle_${pedido.id}")) {
                Text("Detalle", maxLines = 1)
            }
        }
    }

    if (confirmarCancelar) {
        AlertDialog(
            onDismissRequest = { confirmarCancelar = false },
            title = { Text("Cancelar pedido #${pedido.id}") },
            text = { Text("¿Seguro que desea cancelar el pedido de ${pedido.cliente.nombre}? Quedará como cancelado y no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmarCancelar = false; acciones.onCancelar(pedido) },
                    modifier = Modifier.testTag("btn_confirmar_cancelar")
                ) { Text("Sí, cancelar") }
            },
            dismissButton = { TextButton(onClick = { confirmarCancelar = false }) { Text("No") } }
        )
    }
    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar pedido #${pedido.id}") },
            text = { Text("Se eliminará el pedido de ${pedido.cliente.nombre} de la lista (quedará constancia en el historial). Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmarEliminar = false; acciones.onEliminar(pedido) },
                    modifier = Modifier.testTag("btn_confirmar_eliminar")
                ) { Text("Sí, eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminar = false }) { Text("No") } }
        )
    }
}
