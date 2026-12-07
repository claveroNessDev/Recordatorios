package com.reyesclavero.recordatorios.data.remote

import com.reyesclavero.recordatorios.data.local.RecordatorioEntity
import kotlinx.serialization.Serializable

// DTO (Data Transfer Object): el JSON que se envía y recibe del servidor.
// Es parecido a la entidad, pero NO incluye estadoSync: eso es información solo del teléfono.
@Serializable
data class RecordatorioDto(
    val id: String,
    val titulo: String,
    val descripcion: String? = null,
    val categoriaId: Int,
    val categoriaNombre: String,
    val prioridad: String,
    val estado: String,
    val fechaEstado: String? = null,
    val fechaLimite: String? = null,
    val ubicacion: String? = null,
    val actualizadoEn: Long = 0
)

// Entidad local → DTO (para ENVIAR al servidor)
fun RecordatorioEntity.aDto(): RecordatorioDto = RecordatorioDto(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoriaId,
    categoriaNombre = categoriaNombre,
    prioridad = prioridad,
    estado = estado,
    fechaEstado = fechaEstado,
    fechaLimite = fechaLimite,
    ubicacion = ubicacion,
    actualizadoEn = actualizadoEn
)

// DTO → Entidad local (lo que LLEGA del servidor ya está sincronizado)
fun RecordatorioDto.aEntidadSincronizada(): RecordatorioEntity = RecordatorioEntity(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoriaId,
    categoriaNombre = categoriaNombre,
    prioridad = prioridad,
    estado = estado,
    fechaEstado = fechaEstado,
    fechaLimite = fechaLimite,
    ubicacion = ubicacion,
    estadoSync = "SINCRONIZADO",
    actualizadoEn = actualizadoEn
)

