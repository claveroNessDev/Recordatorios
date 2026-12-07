package com.reyesclavero.recordatorios.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Una FILA de la tabla "recordatorios". Solo tipos simples (texto, número, booleano),
// así Room los guarda sin conversores. El modelo de dominio se arma desde aquí con un mapper.
@Entity(tableName = "recordatorios")
data class RecordatorioEntity(
    @PrimaryKey val id: String,          // UUID generado en el dispositivo
    val titulo: String,
    val descripcion: String?,
    val categoriaId: Int,
    val categoriaNombre: String,
    val prioridad: String,               // "Baja" | "Media" | "Alta"
    val estado: String,                  // "PENDIENTE" | "COMPLETADO" | "POSPUESTO"
    val fechaEstado: String?,            // fecha de completado o pospuesto (ISO: 2026-11-25)
    val fechaLimite: String?,            // ISO o null
    val ubicacion: String?,
    val estadoSync: String,              // "SINCRONIZADO" | "PENDIENTE" | "PENDIENTE_ELIMINAR" | "ERROR"
    val actualizadoEn: Long              // momento del último cambio local (milisegundos)
)

