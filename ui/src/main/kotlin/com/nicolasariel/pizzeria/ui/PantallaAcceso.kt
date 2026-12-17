package com.nicolasariel.pizzeria.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nicolasariel.pizzeria.utilidades.Validaciones

/**
 * Acceso al sistema (EFT, Paso 1): inicio de sesión y recuperación de contraseña en dos pasos.
 * Los pasos se alternan con Fade In/Out. Los mensajes de error se anuncian a los lectores de pantalla.
 */
@Composable
fun PantallaAcceso(
    estado: EstadoAcceso,
    onIngresar: (correo: String, clave: String) -> Unit,
    onSolicitarCodigo: (correo: String) -> Unit,
    onRestablecer: (codigo: String, nuevaClave: String) -> Unit,
    onIrA: (PasoAcceso) -> Unit,
    onEditar: () -> Unit
) {
    MarcoBase(
        titulo = "Pizzería",
        mensaje = null,
        cargando = estado.validando,
        mensajeCarga = when (estado.paso) {
            PasoAcceso.INGRESO -> "Validando credenciales..."
            PasoAcceso.SOLICITAR_CODIGO -> "Enviando código..."
            PasoAcceso.RESTABLECER -> "Actualizando contraseña..."
        },
        onMensajeMostrado = {}
    ) { relleno, _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logotipo de la pizzería",
                modifier = Modifier.size(96.dp).testTag("logo")
            )
            AnimatedContent(
                targetState = estado.paso,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                label = "paso_acceso"
            ) { paso ->
                Column(
                    modifier = Modifier.widthIn(max = AnchoMaximoContenido).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (paso) {
                        PasoAcceso.INGRESO -> FormularioIngreso(estado, onIngresar, onIrA, onEditar)
                        PasoAcceso.SOLICITAR_CODIGO -> FormularioSolicitud(estado, onSolicitarCodigo, onIrA, onEditar)
                        PasoAcceso.RESTABLECER -> FormularioRestablecer(estado, onRestablecer, onIrA, onEditar)
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioIngreso(
    estado: EstadoAcceso,
    onIngresar: (String, String) -> Unit,
    onIrA: (PasoAcceso) -> Unit,
    onEditar: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var verClave by remember { mutableStateOf(false) }
    var verCuentas by remember { mutableStateOf(false) }
    val correoValido = Validaciones.validarCorreo(correo)
    val puedeIngresar = correoValido && clave.isNotEmpty() && !estado.validando

    Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(
        "Acceso para el personal de la pizzería y para clientes.",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center
    )
    estado.info?.let { MensajeInformativo(it, "info_acceso") }

    OutlinedTextField(
        value = correo,
        onValueChange = { correo = it.take(80); onEditar() },
        label = { Text("Correo") },
        singleLine = true,
        enabled = !estado.validando,
        isError = correo.isNotEmpty() && !correoValido,
        supportingText = { if (correo.isNotEmpty() && !correoValido) Text("Usa el formato nombre@dominio.cl") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth().testTag("campo_correo")
    )
    CampoClave(
        valor = clave,
        etiqueta = "Contraseña",
        visible = verClave,
        enabled = !estado.validando,
        etiquetaPrueba = "campo_clave",
        onCambio = { clave = it.take(64); onEditar() },
        onAlternar = { verClave = !verClave }
    )
    MensajeError(estado.error)
    Button(
        onClick = { onIngresar(correo, clave) },
        enabled = puedeIngresar,
        modifier = Modifier.fillMaxWidth().testTag("btn_ingresar")
    ) {
        if (estado.validando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        else Text("Ingresar")
    }
    TextButton(
        onClick = { onIrA(PasoAcceso.SOLICITAR_CODIGO) },
        enabled = !estado.validando,
        modifier = Modifier.testTag("btn_olvide_clave")
    ) { Text("¿Olvidaste tu contraseña?") }

    TextButton(onClick = { verCuentas = !verCuentas }, modifier = Modifier.testTag("btn_cuentas_prueba")) {
        Text(if (verCuentas) "Ocultar cuentas de prueba" else "Ver cuentas de prueba")
    }
    AnimatedVisibility(visible = verCuentas, enter = fadeIn(tween(250)), exit = fadeOut(tween(200))) {
        Tarjeta(modifier = Modifier.testTag("cuentas_prueba")) {
            Text("Cuentas de demostración", fontWeight = FontWeight.SemiBold)
            Text("Personal: admin@pizzeria.cl · Pizza2026!", style = MaterialTheme.typography.bodySmall)
            Text("Cliente: ana.perez@duoc.cl · Cliente2026", style = MaterialTheme.typography.bodySmall)
            Text("Cliente: luis.soto@duoc.cl · Cliente2026", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun FormularioSolicitud(
    estado: EstadoAcceso,
    onSolicitarCodigo: (String) -> Unit,
    onIrA: (PasoAcceso) -> Unit,
    onEditar: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf(estado.correoRecuperacion) }
    val correoValido = Validaciones.validarCorreo(correo)

    Text("Recuperar contraseña", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(
        "Ingresa el correo de tu cuenta. Te enviaremos un código de 6 dígitos.",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center
    )
    OutlinedTextField(
        value = correo,
        onValueChange = { correo = it.take(80); onEditar() },
        label = { Text("Correo de la cuenta") },
        singleLine = true,
        enabled = !estado.validando,
        isError = correo.isNotEmpty() && !correoValido,
        supportingText = { if (correo.isNotEmpty() && !correoValido) Text("Usa el formato nombre@dominio.cl") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth().testTag("campo_correo_recuperacion")
    )
    MensajeError(estado.error)
    Button(
        onClick = { onSolicitarCodigo(correo) },
        enabled = correoValido && !estado.validando,
        modifier = Modifier.fillMaxWidth().testTag("btn_enviar_codigo")
    ) { Text("Enviar código") }
    TextButton(onClick = { onIrA(PasoAcceso.INGRESO) }, modifier = Modifier.testTag("btn_volver_ingreso")) {
        Text("Volver a iniciar sesión")
    }
}

@Composable
private fun FormularioRestablecer(
    estado: EstadoAcceso,
    onRestablecer: (String, String) -> Unit,
    onIrA: (PasoAcceso) -> Unit,
    onEditar: () -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var repetir by rememberSaveable { mutableStateOf("") }
    var verClave by remember { mutableStateOf(false) }
    val errores = Validaciones.erroresClave(clave)
    val coinciden = clave.isNotEmpty() && clave == repetir
    val listo = Validaciones.validarCodigo(codigo) && errores.isEmpty() && coinciden && !estado.validando

    Text("Nueva contraseña", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    estado.info?.let { MensajeInformativo(it, "info_recuperacion") }
    estado.codigoDemo?.let {
        Tarjeta(modifier = Modifier.testTag("codigo_demo")) {
            Text("Modo demostración (sin servidor de correo)", fontWeight = FontWeight.SemiBold)
            Text("Tu código es $it", style = MaterialTheme.typography.titleMedium)
        }
    }
    OutlinedTextField(
        value = codigo,
        onValueChange = { codigo = it.filter(Char::isDigit).take(6); onEditar() },
        label = { Text("Código de 6 dígitos") },
        singleLine = true,
        enabled = !estado.validando,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth().testTag("campo_codigo")
    )
    CampoClave(
        valor = clave, etiqueta = "Contraseña nueva", visible = verClave, enabled = !estado.validando,
        etiquetaPrueba = "campo_clave_nueva", onCambio = { clave = it.take(64); onEditar() }, onAlternar = { verClave = !verClave }
    )
    CampoClave(
        valor = repetir, etiqueta = "Repite la contraseña", visible = verClave, enabled = !estado.validando,
        etiquetaPrueba = "campo_clave_repetida", onCambio = { repetir = it.take(64); onEditar() }, onAlternar = { verClave = !verClave }
    )
    // Checklist de requisitos en vivo: el usuario ve qué le falta antes de enviar.
    Column(modifier = Modifier.fillMaxWidth().testTag("requisitos_clave"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val requisitos = listOf(
            "Al menos ${Validaciones.CLAVE_MINIMA} caracteres" to (clave.length >= Validaciones.CLAVE_MINIMA),
            "Al menos una letra" to clave.any { it.isLetter() },
            "Al menos un número" to clave.any { it.isDigit() },
            "Las dos contraseñas coinciden" to coinciden
        )
        requisitos.forEach { (texto, cumple) ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (cumple) "✓" else "○", color = if (cumple) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                Text(texto, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    MensajeError(estado.error)
    Button(
        onClick = { onRestablecer(codigo, clave) },
        enabled = listo,
        modifier = Modifier.fillMaxWidth().testTag("btn_cambiar_clave")
    ) { Text("Cambiar contraseña") }
    TextButton(onClick = { onIrA(PasoAcceso.SOLICITAR_CODIGO) }, modifier = Modifier.testTag("btn_pedir_otro_codigo")) {
        Text("Pedir otro código")
    }
    TextButton(onClick = { onIrA(PasoAcceso.INGRESO) }) { Text("Volver a iniciar sesión") }
}

@Composable
private fun CampoClave(
    valor: String,
    etiqueta: String,
    visible: Boolean,
    enabled: Boolean,
    etiquetaPrueba: String,
    onCambio: (String) -> Unit,
    onAlternar: () -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            TextButton(onClick = onAlternar, modifier = Modifier.testTag("${etiquetaPrueba}_ver")) {
                Text(if (visible) "Ocultar" else "Mostrar")
            }
        },
        modifier = Modifier.fillMaxWidth().testTag(etiquetaPrueba)
    )
}

@Composable
private fun MensajeError(mensaje: String?) {
    AnimatedVisibility(visible = mensaje != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Text(
            text = mensaje.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Assertive }
                .testTag("error_acceso")
        )
    }
}

@Composable
private fun MensajeInformativo(mensaje: String, etiquetaPrueba: String) {
    Text(
        text = mensaje,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(etiquetaPrueba)
    )
}
