package com.reyesclavero.recordatorios.domain.repository

import com.reyesclavero.recordatorios.domain.model.Categoria
import com.reyesclavero.recordatorios.domain.model.Recordatorio
import kotlinx.coroutines.flow.Flow

// Resultado de un intento de sincronización (para informar al usuario)
sealed interface ResultadoSincronizacion {
    data class Exito(val enviados: Int, val recibidos: Int) : ResultadoSincronizacion
    data class Fallo(val mensaje: String) : ResultadoSincronizacion   // sin conexión, timeout, error del servidor…
    data object YaEnCurso : ResultadoSincronizacion                   // otra sincronización ya se está ejecutando
}

// QUÉ se puede hacer con los recordatorios. Las pantallas no saben si hay Room, red o ambos.
interface RecordatorioRepository {

    // ---- LECTURAS: siempre desde la base local (fuente de verdad), como flujos observables ----
    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarPorId(id: String): Flow<Recordatorio?>
    fun observarCantidadPendientes(): Flow<Int>

    // Opciones válidas para el formulario
    val categorias: List<Categoria>

    // ---- ESCRITURAS: se guardan localmente PRIMERO y quedan pendientes de enviar ----
    suspend fun guardar(recordatorio: Recordatorio)
    suspend fun cambiarCompletado(id: String, completado: Boolean)
    suspend fun eliminar(id: String)

    // ---- SINCRONIZACIÓN con el servicio remoto ----
    suspend fun sincronizar(): ResultadoSincronizacion
}

