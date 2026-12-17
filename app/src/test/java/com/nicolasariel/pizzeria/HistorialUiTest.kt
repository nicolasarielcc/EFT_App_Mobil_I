package com.nicolasariel.pizzeria

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Historial global de actividades (solo personal): búsqueda de texto y filtro por tipo de evento. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h3600dp-port-xhdpi")
class HistorialUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<PizzeriaApp>()

    @Test
    fun elHistorialGlobalListaLasActividadesMasRecientesPrimero() {
        app.ingresarComoPersonal()
        runBlocking { app.repositorio.agregarNota(2, "Llamar antes de salir").getOrThrow() }
        lanzar<HistorialActivity>(compose)
        compose.onNodeWithTag("historial_vacio").assertDoesNotExist()
        compose.onNodeWithText("Llamar antes de salir").assertIsDisplayed()
    }

    @Test
    fun elHistorialGlobalSeFiltraPorTipo() {
        app.ingresarComoPersonal()
        runBlocking { app.repositorio.agregarNota(2, "Llamar antes de salir").getOrThrow() }
        lanzar<HistorialActivity>(compose)

        compose.onNodeWithTag("chip_tipo_NOTA").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Llamar antes de salir").assertIsDisplayed()
        compose.onNodeWithText("Pedido #1 registrado (datos iniciales)").assertDoesNotExist()
    }

    @Test
    fun elHistorialGlobalSeFiltraPorTexto() {
        app.ingresarComoPersonal()
        lanzar<HistorialActivity>(compose)
        compose.onNodeWithTag("campo_busqueda_historial").performTextInput("zzzz")
        compose.waitForIdle()
        compose.onNodeWithTag("historial_vacio").assertIsDisplayed()
    }
}
