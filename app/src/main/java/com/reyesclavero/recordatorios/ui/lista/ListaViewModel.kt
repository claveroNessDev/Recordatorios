package com.reyesclavero.recordatorios.ui.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reyesclavero.recordatorios.di.ContenedorApp
import com.reyesclavero.recordatorios.domain.filtros.ordenarPorPrioridad
import com.reyesclavero.recordatorios.domain.model.EstadoRecordatorio
import com.reyesclavero.recordatorios.domain.model.OrdenLista
import com.reyesclavero.recordatorios.domain.model.PreferenciasUsuario
import com.reyesclavero.recordatorios.domain.model.Recordatorio
import com.reyesclavero.recordatorios.domain.repository.PreferenciasRepository
import com.reyesclavero.recordatorios.domain.repository.RecordatorioRepository
import com.reyesclavero.recordatorios.domain.repository.ResultadoSincronizacion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Estado de la sincronización que se muestra sobre el listado
data class EstadoSincronizacionUi(
    val pendientes: Int = 0,            // cambios que todavía no llegan al servidor
    val sincronizando: Boolean = false,
    val mensaje: String? = null         // resultado del último intento manual
)

class ListaViewModel(
    private val repositorio: RecordatorioRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ListaUiState>(ListaUiState.Cargando)
    val uiState: StateFlow<ListaUiState> = _uiState.asStateFlow()

    private val _sync = MutableStateFlow(EstadoSincronizacionUi())
    val sync: StateFlow<EstadoSincronizacionUi> = _sync.asStateFlow()

    private var trabajoCarga: Job? = null

    init {
        cargar()
        // Cantidad de pendientes, siempre actualizada desde Room
        viewModelScope.launch {
            repositorio.observarCantidadPendientes().collect { cantidad ->
                _sync.update { it.copy(pendientes = cantidad) }
            }
        }
    }

    // Combina los recordatorios (Room) con las preferencias (DataStore):
    // si cambia cualquiera de los dos, el listado se recalcula solo
    fun cargar() {
        trabajoCarga?.cancel()
        trabajoCarga = viewModelScope.launch {
            _uiState.value = ListaUiState.Cargando
            combine(
                repositorio.observarRecordatorios(),
                preferencias.preferencias
            ) { lista, prefs -> aplicarPreferencias(lista, prefs) }
                .catch {
                    _uiState.value = ListaUiState.Error(
                        "No pudimos leer tus recordatorios guardados. Inténtalo de nuevo."
                    )
                }
                .collect { lista ->
                    _uiState.value = if (lista.isEmpty()) ListaUiState.Vacio
                    else ListaUiState.ConDatos(lista)
                }
        }
    }

    // Sincronización manual (botón "Sincronizar")
    fun sincronizar() {
        viewModelScope.launch {
            _sync.update { it.copy(sincronizando = true, mensaje = null) }
            val mensaje = when (val resultado = repositorio.sincronizar()) {
                is ResultadoSincronizacion.Exito ->
                    "Sincronizado: ${resultado.enviados} enviado(s), ${resultado.recibidos} recibido(s)."
                is ResultadoSincronizacion.Fallo -> resultado.mensaje
                ResultadoSincronizacion.YaEnCurso -> "Ya hay una sincronización en curso."
            }
            _sync.update { it.copy(sincronizando = false, mensaje = mensaje) }
        }
    }

    fun descartarMensaje() {
        _sync.update { it.copy(mensaje = null) }
    }

    // Aplica las preferencias de DataStore: filtro de completados y orden
    private fun aplicarPreferencias(
        lista: List<Recordatorio>,
        prefs: PreferenciasUsuario
    ): List<Recordatorio> {
        val visibles = if (prefs.mostrarCompletados) lista
        else lista.filter { it.estado !is EstadoRecordatorio.Completado }
        return when (prefs.orden) {
            OrdenLista.PRIORIDAD -> ordenarPorPrioridad(visibles)
            // Los que no tienen fecha van al final
            OrdenLista.FECHA_LIMITE -> visibles.sortedBy { it.fechaLimite?.toEpochDay() ?: Long.MAX_VALUE }
            OrdenLista.TITULO -> visibles.sortedBy { it.titulo.lowercase() }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ListaViewModel(ContenedorApp.repositorio, ContenedorApp.preferencias) }
        }
    }
}

