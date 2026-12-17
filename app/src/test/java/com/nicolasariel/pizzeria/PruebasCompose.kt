package com.nicolasariel.pizzeria

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nicolasariel.pizzeria.datos.modelo.Rol
import com.nicolasariel.pizzeria.datos.modelo.Usuario
import com.nicolasariel.pizzeria.servicio.SeguimientoPedidosService
import org.robolectric.Robolectric
import org.robolectric.android.controller.ServiceController
import org.robolectric.Shadows.shadowOf

/** Utilidades compartidas por las pruebas de UI de Compose. */
internal inline fun <reified A : Activity> lanzar(
    compose: ComposeTestRule,
    intent: Intent? = null
): ActivityScenario<A> {
    cerrarEscenarioAnterior()
    val escenario = if (intent == null) ActivityScenario.launch(A::class.java) else ActivityScenario.launch(intent)
    registrarEscenario(escenario)
    compose.waitForIdle()
    return escenario
}

private var escenarioAbierto: ActivityScenario<*>? = null

/**
 * Cierra la Activity que dejó la prueba anterior: si queda viva, su ventana (y el Snackbar pendiente) siguen
 * pidiendo fotogramas y la siguiente prueba nunca llega a estar "inactiva".
 */
internal fun cerrarEscenarioAnterior() {
    runCatching { escenarioAbierto?.close() }
    escenarioAbierto = null
}

internal fun registrarEscenario(escenario: ActivityScenario<*>) {
    escenarioAbierto = escenario
}

/** Intent que la Activity inició con su último `startActivity` (o `null`). */
internal fun <A : Activity> ActivityScenario<A>.siguienteIntent(): Intent? {
    var intent: Intent? = null
    onActivity { intent = shadowOf(it).nextStartedActivity }
    return intent
}

/** Desplaza una lista perezosa hasta el elemento con la etiqueta dada y lo devuelve. */
internal fun ComposeTestRule.irA(lista: String, etiqueta: String): SemanticsNodeInteraction {
    onNodeWithTag(lista).performScrollToNode(hasTestTag(etiqueta))
    waitForIdle()
    return onNodeWithTag(etiqueta)
}

/** Comprueba que la tarjeta con la etiqueta dada contiene (en algún descendiente) cada texto indicado. */
internal fun ComposeTestRule.assertTarjetaContiene(etiqueta: String, vararg textos: String) {
    textos.forEach { texto ->
        onNode(hasTestTag(etiqueta) and hasAnyDescendant(hasText(texto, substring = true))).assertExists(
            "La tarjeta '$etiqueta' no contiene el texto '$texto'"
        )
    }
}

/** Crea e inicia el Service real (onCreate + onStartCommand); quien lo use debe llamar a `destroy()`. */
internal fun iniciarServicioReal(): ServiceController<SeguimientoPedidosService> {
    val contexto = ApplicationProvider.getApplicationContext<Context>()
    return Robolectric
        .buildService(SeguimientoPedidosService::class.java, Intent(contexto, SeguimientoPedidosService::class.java))
        .create()
        .startCommand(0, 1)
}

/** Inicia sesión como personal sin pasar por la pantalla de acceso (la guardia de las Activities lo exige). */
internal fun PizzeriaApp.ingresarComoPersonal() = sesion.iniciar(Usuario("admin@pizzeria.cl", "Administrador", Rol.PERSONAL))

/** Inicia sesión como un cliente (por defecto Ana Pérez, dueña del pedido #1). */
internal fun PizzeriaApp.ingresarComoCliente(correo: String = "ana.perez@duoc.cl", nombre: String = "Ana Pérez") =
    sesion.iniciar(Usuario(correo, nombre, Rol.CLIENTE))

/**
 * Crea una Activity (solo `onCreate`) y devuelve el primer intent que lanzó. Sirve para las pantallas que se
 * cierran solas en `onCreate` (guardia de acceso), donde `ActivityScenario.onActivity` ya no está disponible.
 */
internal inline fun <reified A : Activity> intentQueLanzaAlCrear(intent: Intent? = null): Intent? {
    val contexto = ApplicationProvider.getApplicationContext<Context>()
    val actividad = Robolectric.buildActivity(A::class.java, intent ?: Intent(contexto, A::class.java)).create().get()
    return shadowOf(actividad).nextStartedActivity
}

/** Comprueba el contenido escrito en un campo de texto (sin su etiqueta ni su texto de ayuda). */
internal fun ComposeTestRule.assertCampoEs(etiqueta: String, valor: String) {
    onNodeWithTag(etiqueta).assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(valor)))
}

/** Espera (con el reloj de la prueba) a que aparezca un texto, p. ej. el Snackbar tras guardar. */
@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
internal fun ComposeTestRule.esperarTexto(texto: String, milisegundos: Long = 3_000) {
    waitUntilAtLeastOneExists(androidx.compose.ui.test.hasText(texto), milisegundos)
}
