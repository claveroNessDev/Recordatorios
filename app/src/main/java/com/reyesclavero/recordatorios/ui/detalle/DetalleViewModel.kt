package com.reyesclavero.recordatorios.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reyesclavero.recordatorios.di.ContenedorApp
import com.reyesclavero.recordatorios.domain.repository.RecordatorioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetalleViewModel(
    private val recordatorioId: String,                  // ← ahora String (UUID)
    private val repositorio: RecordatorioRepository
) : ViewModel() {

    // OBSERVA el recordatorio en Room: si lo completas, la pantalla se actualiza sola
    val uiState: StateFlow<DetalleUiState> = repositorio.observarPorId(recordatorioId)
        .map { recordatorio ->
            if (recordatorio != null) DetalleUiState.Encontrado(recordatorio)
            else DetalleUiState.NoEncontrado
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DetalleUiState.Cargando
        )

    // Avisa a la pantalla que debe volver al listado después de eliminar
    private val _eliminado = MutableStateFlow(false)
    val eliminado: StateFlow<Boolean> = _eliminado.asStateFlow()

    // MODIFICAR: marcar como completado o reabrir
    fun cambiarCompletado(completado: Boolean) {
        viewModelScope.launch { repositorio.cambiarCompletado(recordatorioId, completado) }
    }

    // ELIMINAR: se marca localmente y se avisa al servidor al sincronizar
    fun eliminar() {
        viewModelScope.launch {
            repositorio.eliminar(recordatorioId)
            _eliminado.value = true
        }
    }

    companion object {
        fun factory(recordatorioId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { DetalleViewModel(recordatorioId, ContenedorApp.repositorio) }
        }
    }
}