package com.reyesclavero.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// DAO = las operaciones permitidas sobre la tabla. Room genera el código al compilar (KSP).
@Dao
interface RecordatorioDao {

    // ---- LECTURAS OBSERVABLES (Flow): la interfaz se actualiza sola cuando la tabla cambia ----

    // Lo que ve el usuario: todo, menos lo que está marcado para eliminar
    @Query("SELECT * FROM recordatorios WHERE estadoSync != 'PENDIENTE_ELIMINAR'")
    fun observarVisibles(): Flow<List<RecordatorioEntity>>

    @Query("SELECT * FROM recordatorios WHERE id = :id AND estadoSync != 'PENDIENTE_ELIMINAR'")
    fun observarPorId(id: String): Flow<RecordatorioEntity?>

    @Query("SELECT COUNT(*) FROM recordatorios WHERE estadoSync IN ('PENDIENTE', 'PENDIENTE_ELIMINAR')")
    fun observarCantidadPendientes(): Flow<Int>

    // ---- LECTURAS PUNTUALES (suspend) ----

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerPorId(id: String): RecordatorioEntity?

    // Cambios que todavía no llegan al servidor
    @Query("SELECT * FROM recordatorios WHERE estadoSync IN ('PENDIENTE', 'PENDIENTE_ELIMINAR')")
    suspend fun obtenerPendientes(): List<RecordatorioEntity>

    // ---- ESCRITURAS ----

    // Upsert = inserta si el id no existe, reemplaza si ya existe (nunca duplica)
    @Upsert
    suspend fun guardar(entidad: RecordatorioEntity)

    // Marca como sincronizado SOLO si nadie lo modificó mientras se enviaba
    @Query("UPDATE recordatorios SET estadoSync = 'SINCRONIZADO' WHERE id = :id AND actualizadoEn = :actualizadoEn")
    suspend fun marcarSincronizado(id: String, actualizadoEn: Long)

    @Query("UPDATE recordatorios SET estadoSync = 'ERROR' WHERE id = :id")
    suspend fun marcarError(id: String)

    // Borrado físico: solo después de que el servidor confirmó la eliminación
    @Query("DELETE FROM recordatorios WHERE id = :id AND estadoSync = 'PENDIENTE_ELIMINAR'")
    suspend fun eliminarConfirmado(id: String)
}


