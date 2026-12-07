package com.reyesclavero.recordatorios.domain.model

import java.time.LocalDate

// Estado del registro respecto del servidor
enum class EstadoSync {
    SINCRONIZADO,          // igual en el teléfono y en el servidor
    PENDIENTE,             // creado o modificado sin conexión: falta enviarlo
    PENDIENTE_ELIMINAR,    // eliminado sin conexión: falta avisar al servidor
    ERROR                  // el servidor lo rechazó (no se reintenta solo)
}

// Entidad principal. Los datos opcionales son anulables (?) y por defecto valen null
data class Recordatorio(
    val id: String,                                   // ← antes Long; ahora UUID generado en el dispositivo
    val titulo: String,
    val categoria: Categoria,
    val prioridad: Prioridad,
    val estado: EstadoRecordatorio,
    val descripcion: String? = null,
    val fechaLimite: LocalDate? = null,
    val ubicacion: String? = null,
    val estadoSync: EstadoSync = EstadoSync.SINCRONIZADO   // ← NUEVO
)

