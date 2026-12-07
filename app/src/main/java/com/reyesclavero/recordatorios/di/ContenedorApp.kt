package com.reyesclavero.recordatorios.di

import android.content.Context
import androidx.room.Room
import com.reyesclavero.recordatorios.BuildConfig
import com.reyesclavero.recordatorios.data.DatosSimulados
import com.reyesclavero.recordatorios.data.ObservadorConectividad
import com.reyesclavero.recordatorios.data.RecordatorioRepositoryLocalFirst
import com.reyesclavero.recordatorios.data.local.AppDatabase
import com.reyesclavero.recordatorios.data.preferencias.PreferenciasRepositoryDataStore
import com.reyesclavero.recordatorios.data.remote.ClienteRemoto
import com.reyesclavero.recordatorios.data.remote.FuenteRemota
import com.reyesclavero.recordatorios.domain.repository.PreferenciasRepository
import com.reyesclavero.recordatorios.domain.repository.RecordatorioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

// Inyección de dependencias manual: cada pieza se crea UNA sola vez, la primera vez que se usa
object ContenedorApp {

    private lateinit var appContext: Context

    // Alcance de corrutinas de TODA la app (vive mientras la app esté abierta)
    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Se llama UNA vez al iniciar la app (desde RecordatoriosApp)
    fun inicializar(context: Context) {
        appContext = context.applicationContext
        iniciarSincronizacionAutomatica()
    }

    // ---- Datos locales ----
    private val baseDeDatos: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "recordatorios.db").build()
    }

    // ---- Datos remotos (la URL viene de local.properties, no del código) ----
    private val fuenteRemota: FuenteRemota by lazy {
        FuenteRemota(ClienteRemoto.crearApi(BuildConfig.API_BASE_URL))
    }

    // ---- Repositorios (las pantallas solo conocen las INTERFACES) ----
    val repositorio: RecordatorioRepository by lazy {
        RecordatorioRepositoryLocalFirst(
            dao = baseDeDatos.recordatorioDao(),
            remota = fuenteRemota,
            categorias = DatosSimulados.categorias.toList(),
            alcanceSync = alcanceApp                             // ← NUEVO
        )
    }

    val preferencias: PreferenciasRepository by lazy {
        PreferenciasRepositoryDataStore(appContext)
    }

    private val conectividad: ObservadorConectividad by lazy {
        ObservadorConectividad(appContext)
    }

    // Cada vez que hay red (al abrir la app y cada vez que VUELVE), sincroniza los pendientes
    private fun iniciarSincronizacionAutomatica() {
        alcanceApp.launch {
            conectividad.hayConexion
                .filter { hayRed -> hayRed }
                .collect { repositorio.sincronizar() }
        }
    }
}