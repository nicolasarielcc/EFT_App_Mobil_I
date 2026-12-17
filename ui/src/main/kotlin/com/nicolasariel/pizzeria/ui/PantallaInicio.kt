package com.nicolasariel.pizzeria.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.utilidades.formatearPesos

/** Destinos a los que el personal puede navegar desde la pantalla principal. */
data class AccionesInicio(
    val onIrPedidos: () -> Unit,
    val onIrClientes: () -> Unit,
    val onIrRepartidores: () -> Unit,
    val onIrHistorial: () -> Unit,
    val onCerrarSesion: () -> Unit
)

/**
 * Pantalla principal del personal: logotipo, saludo, resumen en vivo, alertas internas, interruptor del
 * servicio de notificaciones y botones de navegación. El menú de la barra (DropdownMenu) repite los accesos.
 */
@Composable
fun PantallaInicio(
    estado: EstadoPizzeria,
    servicioActivo: Boolean,
    onCambiarServicio: (Boolean) -> Unit,
    acciones: AccionesInicio,
    onMensajeMostrado: () -> Unit
) {
    var menuAbierto by remember { mutableStateOf(false) }

    MarcoPantalla(
        titulo = "Pizzería",
        estado = estado,
        onMensajeMostrado = onMensajeMostrado,
        acciones = {
            IconButton(onClick = { menuAbierto = true }, modifier = Modifier.testTag("btn_menu")) {
                Icon(Icons.Filled.DateRange, contentDescription = "Menú")
            }
            DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                DropdownMenuItem(
                    text = { Text("Pedidos") },
                    leadingIcon = { Icon(Icons.Filled.ShoppingCart, null) },
                    onClick = { menuAbierto = false; acciones.onIrPedidos() },
                    modifier = Modifier.testTag("menu_pedidos")
                )
                DropdownMenuItem(
                    text = { Text("Clientes") },
                    leadingIcon = { Icon(Icons.Filled.Person, null) },
                    onClick = { menuAbierto = false; acciones.onIrClientes() },
                    modifier = Modifier.testTag("menu_clientes")
                )
                DropdownMenuItem(
                    text = { Text("Repartidores") },
                    leadingIcon = { Icon(Icons.Filled.Place, null) },
                    onClick = { menuAbierto = false; acciones.onIrRepartidores() },
                    modifier = Modifier.testTag("menu_repartidores")
                )
                DropdownMenuItem(
                    text = { Text("Historial") },
                    leadingIcon = { Icon(Icons.Filled.DateRange, null) },
                    onClick = { menuAbierto = false; acciones.onIrHistorial() },
                    modifier = Modifier.testTag("menu_historial")
                )
            }
            IconButton(onClick = acciones.onCerrarSesion, modifier = Modifier.testTag("btn_cerrar_sesion")) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
            }
        }
    ) { relleno, expandido ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logotipo de la pizzería",
                modifier = Modifier.size(if (expandido) 140.dp else 100.dp).testTag("logo")
            )
            Text(
                text = "Hola, ${estado.usuario?.nombre ?: ""}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("saludo")
            )
            Text(
                text = textoResumen(estado),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("resumen_texto")
            )

            Column(
                modifier = Modifier.widthIn(max = AnchoMaximoContenido),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val r = estado.resumen
                Tarjeta {
                    FilaDato("Pedidos activos", r.pedidosActivos.toString())
                    FilaDato("Pedidos entregados", r.pedidosEntregados.toString())
                    FilaDato("Clientes registrados", r.totalClientes.toString())
                    FilaDato("Repartidores disponibles", r.repartidoresDisponibles.toString())
                    FilaDato("Ingresos acumulados", formatearPesos(r.ingresos))
                    FilaDato("Última sincronización Wi-Fi", r.ultimaSincronizacion ?: "—")
                }

                val alertas = estado.avisosVisibles.take(3)
                if (alertas.isNotEmpty()) {
                    Tarjeta(modifier = Modifier.testTag("tarjeta_alertas")) {
                        Titulo("Alertas del sistema")
                        alertas.forEach { aviso ->
                            Text(aviso.titulo, fontWeight = FontWeight.SemiBold)
                            Text(aviso.texto, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Tarjeta {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notificaciones automáticas", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (servicioActivo) "Servicio activo: avisa entregas próximas, atrasos y promociones"
                                else "Servicio detenido",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = servicioActivo,
                            onCheckedChange = onCambiarServicio,
                            modifier = Modifier
                                .testTag("switch_servicio")
                                .semantics { contentDescription = "Activar notificaciones automáticas" }
                        )
                    }
                }

                if (expandido) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BotonNavegacion("Pedidos", Icons.Filled.ShoppingCart, "btn_pedidos", acciones.onIrPedidos, Modifier.weight(1f))
                        BotonNavegacion("Clientes", Icons.Filled.Person, "btn_clientes", acciones.onIrClientes, Modifier.weight(1f))
                        BotonNavegacion("Repartidores", Icons.Filled.Place, "btn_repartidores", acciones.onIrRepartidores, Modifier.weight(1f))
                        BotonNavegacion("Historial", Icons.Filled.DateRange, "btn_historial", acciones.onIrHistorial, Modifier.weight(1f))
                    }
                } else {
                    BotonNavegacion("Pedidos", Icons.Filled.ShoppingCart, "btn_pedidos", acciones.onIrPedidos, Modifier.fillMaxWidth())
                    BotonNavegacion("Clientes", Icons.Filled.Person, "btn_clientes", acciones.onIrClientes, Modifier.fillMaxWidth())
                    BotonNavegacion("Repartidores", Icons.Filled.Place, "btn_repartidores", acciones.onIrRepartidores, Modifier.fillMaxWidth())
                    BotonNavegacion("Historial", Icons.Filled.DateRange, "btn_historial", acciones.onIrHistorial, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun BotonNavegacion(
    texto: String,
    icono: ImageVector,
    etiquetaPrueba: String,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Button(onClick = onClick, modifier = modifier.testTag(etiquetaPrueba)) {
        Icon(icono, contentDescription = null)
        Text("  $texto", maxLines = 1)
    }
}

private fun textoResumen(estado: EstadoPizzeria): String {
    val r = estado.resumen
    return "Hoy hay ${r.pedidosActivos} " +
        (if (r.pedidosActivos == 1) "pedido activo" else "pedidos activos") +
        " y ${r.repartidoresDisponibles} " +
        (if (r.repartidoresDisponibles == 1) "repartidor disponible." else "repartidores disponibles.")
}
