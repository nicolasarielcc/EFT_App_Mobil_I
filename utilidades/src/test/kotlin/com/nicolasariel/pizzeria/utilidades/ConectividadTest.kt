package com.nicolasariel.pizzeria.utilidades

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConectividadTest {

    @Test
    fun sincronizaSoloAlPasarDeSinWifiAConWifi() {
        assertTrue(debeSincronizar(wifiAntes = false, wifiAhora = true))
    }

    @Test
    fun noRepiteLaAlertaSiYaEstabaEnWifi() {
        assertFalse(debeSincronizar(wifiAntes = true, wifiAhora = true))
    }

    @Test
    fun noSincronizaAlPerderLaConexion() {
        assertFalse(debeSincronizar(wifiAntes = true, wifiAhora = false))
        assertFalse(debeSincronizar(wifiAntes = false, wifiAhora = false))
    }
}
