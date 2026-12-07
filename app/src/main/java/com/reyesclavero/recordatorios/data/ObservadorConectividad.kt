package com.reyesclavero.recordatorios.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

// Convierte los avisos del sistema ("hay red" / "se perdió la red") en un Flow<Boolean>
class ObservadorConectividad(context: Context) {

    private val gestor = context.getSystemService(ConnectivityManager::class.java)

    val hayConexion: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(false) }
        }

        trySend(estadoActual())                          // valor inicial
        gestor.registerDefaultNetworkCallback(callback)   // empieza a escuchar

        // Al dejar de observar, se deja de escuchar (evita fugas de memoria)
        awaitClose { gestor.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()                              // solo emite cuando el valor CAMBIA

    private fun estadoActual(): Boolean {
        val red = gestor.activeNetwork ?: return false
        val capacidades = gestor.getNetworkCapabilities(red) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}