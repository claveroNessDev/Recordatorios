package com.reyesclavero.recordatorios.data.local

import com.reyesclavero.recordatorios.domain.model.Categoria
import com.reyesclavero.recordatorios.domain.model.EstadoRecordatorio
import com.reyesclavero.recordatorios.domain.model.EstadoSync
import com.reyesclavero.recordatorios.domain.model.Prioridad
import com.reyesclavero.recordatorios.domain.model.Recordatorio
import java.time.LocalDate

// ---------- Conversiones reutilizables (también las usa la capa remota) ----------

fun Prioridad.aTexto(): String = etiqueta              // "Baja" | "Media" | "Alta"

fun textoAPrioridad(texto: String): Prioridad = when (texto) {
    "Baja" -> Prioridad.Baja
    "Alta" -> Prioridad.Alta
    else -> Prioridad.Media                            // valor desconocido → prioridad media
}

fun EstadoRecordatorio.aTexto(): String = when (this) {
    is EstadoRecordatorio.Pendiente -> "PENDIENTE"
    is EstadoRecordatorio.Completado -> "COMPLETADO"
    is EstadoRecordatorio.Pospuesto -> "POSPUESTO"
}

fun EstadoRecordatorio.fechaTexto(): String? = when (this) {
    is EstadoRecordatorio.Pendiente -> null
    is EstadoRecordatorio.Completado -> fecha.toString()   // formato ISO: 2026-11-26
    is EstadoRecordatorio.Pospuesto -> hasta.toString()
}

fun textoAEstado(texto: String, fecha: String?): EstadoRecordatorio {
    val fechaLeida = fecha?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    return when {
        texto == "COMPLETADO" && fechaLeida != null -> EstadoRecordatorio.Completado(fechaLeida)
        texto == "POSPUESTO" && fechaLeida != null -> EstadoRecordatorio.Pospuesto(fechaLeida)
        else -> EstadoRecordatorio.Pendiente               // dato incompleto o desconocido → pendiente
    }
}

fun textoAFecha(texto: String?): LocalDate? =
    texto?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

// ---------- Entidad (Room) → Dominio ----------

fun RecordatorioEntity.aDominio(): Recordatorio = Recordatorio(
    id = id,
    titulo = titulo,
    categoria = Categoria(categoriaId, categoriaNombre),
    prioridad = textoAPrioridad(prioridad),
    estado = textoAEstado(estado, fechaEstado),
    descripcion = descripcion,
    fechaLimite = textoAFecha(fechaLimite),
    ubicacion = ubicacion,
    estadoSync = runCatching { EstadoSync.valueOf(estadoSync) }.getOrDefault(EstadoSync.PENDIENTE)
)

// ---------- Dominio → Entidad (Room) ----------

fun Recordatorio.aEntidad(estadoSync: EstadoSync, actualizadoEn: Long): RecordatorioEntity =
    RecordatorioEntity(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        categoriaId = categoria.id,
        categoriaNombre = categoria.nombre,
        prioridad = prioridad.aTexto(),
        estado = estado.aTexto(),
        fechaEstado = estado.fechaTexto(),
        fechaLimite = fechaLimite?.toString(),
        ubicacion = ubicacion,
        estadoSync = estadoSync.name,
        actualizadoEn = actualizadoEn
    )

