package com.reyesclavero.recordatorios.data

import com.reyesclavero.recordatorios.data.local.RecordatorioDao
import com.reyesclavero.recordatorios.data.local.aDominio
import com.reyesclavero.recordatorios.data.local.aEntidad
import com.reyesclavero.recordatorios.data.remote.FuenteRemota
import com.reyesclavero.recordatorios.data.remote.ResultadoRemoto
import com.reyesclavero.recordatorios.data.remote.aDto
import com.reyesclavero.recordatorios.data.remote.aEntidadSincronizada
import com.reyesclavero.recordatorios.data.remote.esReintentable
import com.reyesclavero.recordatorios.domain.model.Categoria
import com.reyesclavero.recordatorios.domain.model.EstadoRecordatorio
import com.reyesclavero.recordatorios.domain.model.EstadoSync
import com.reyesclavero.recordatorios.domain.model.Recordatorio
import com.reyesclavero.recordatorios.domain.repository.RecordatorioRepository
import com.reyesclavero.recordatorios.domain.repository.ResultadoSincronizacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// LOCAL-FIRST: la interfaz lee y escribe SIEMPRE en Room.
// La red solo se usa al sincronizar, y nunca bloquea lo que ve el usuario.
class RecordatorioRepositoryLocalFirst(
    private val dao: RecordatorioDao,
    private val remota: FuenteRemota,
    override val categorias: List<Categoria>,
    private val alcanceSync: CoroutineScope          // ← NUEVO
) : RecordatorioRepository {

    // Impide que dos sincronizaciones se ejecuten al mismo tiempo
    private val mutexSync = Mutex()

    // ================= LECTURAS: desde Room =================

    override fun observarRecordatorios(): Flow<List<Recordatorio>> =
        dao.observarVisibles().map { entidades -> entidades.map { it.aDominio() } }

    override fun observarPorId(id: String): Flow<Recordatorio?> =
        dao.observarPorId(id).map { it?.aDominio() }

    override fun observarCantidadPendientes(): Flow<Int> =
        dao.observarCantidadPendientes()

    // ================= ESCRITURAS: Room primero, marcadas como PENDIENTE =================

    override suspend fun guardar(recordatorio: Recordatorio) {
        dao.guardar(recordatorio.aEntidad(EstadoSync.PENDIENTE, System.currentTimeMillis()))
        intentarSincronizar()                                    // ← NUEVO
    }

    override suspend fun cambiarCompletado(id: String, completado: Boolean) {
        val actual = dao.obtenerPorId(id)?.aDominio() ?: return
        val nuevoEstado = if (completado) {
            EstadoRecordatorio.Completado(LocalDate.now())
        } else {
            EstadoRecordatorio.Pendiente
        }
        guardar(actual.copy(estado = nuevoEstado))
    }

    // No se borra de inmediato: se marca, para poder avisar al servidor aunque no haya red
    override suspend fun eliminar(id: String) {
        val actual = dao.obtenerPorId(id) ?: return
        dao.guardar(
            actual.copy(
                estadoSync = EstadoSync.PENDIENTE_ELIMINAR.name,
                actualizadoEn = System.currentTimeMillis()
            )
        )
        intentarSincronizar()                                    // ← NUEVO
    }

    // ================= SINCRONIZACIÓN =================

    override suspend fun sincronizar(): ResultadoSincronizacion {
        // Si otra sincronización ya está corriendo, no se inicia una segunda
        if (!mutexSync.tryLock()) return ResultadoSincronizacion.YaEnCurso
        try {
            // ---- 1) ENVIAR los cambios pendientes ----
            var enviados = 0
            for (entidad in dao.obtenerPendientes()) {
                val esEliminacion = entidad.estadoSync == EstadoSync.PENDIENTE_ELIMINAR.name

                val resultado: ResultadoRemoto<*> =
                    if (esEliminacion) remota.eliminar(entidad.id)
                    else remota.guardar(entidad.aDto())   // PUT con el MISMO id → no duplica

                when {
                    resultado is ResultadoRemoto.Exito -> {
                        if (esEliminacion) dao.eliminarConfirmado(entidad.id)
                        else dao.marcarSincronizado(entidad.id, entidad.actualizadoEn)
                        enviados++
                    }
                    // Sin red, timeout o 5xx: queda PENDIENTE y se detiene (se reintentará después)
                    resultado.esReintentable -> return ResultadoSincronizacion.Fallo(mensajePara(resultado))
                    // 4xx: el servidor rechazó ese registro → ERROR, y se sigue con los demás
                    else -> dao.marcarError(entidad.id)
                }
            }

            // ---- 2) TRAER los datos remotos ----
            return when (val remoto = remota.obtenerTodos()) {
                is ResultadoRemoto.Exito -> {
                    var recibidos = 0
                    for (dto in remoto.datos) {
                        val local = dao.obtenerPorId(dto.id)
                        // Nunca se pisa un cambio local que todavía no se ha enviado
                        if (local == null || local.estadoSync == EstadoSync.SINCRONIZADO.name) {
                            dao.guardar(dto.aEntidadSincronizada())
                            recibidos++
                        }
                    }
                    ResultadoSincronizacion.Exito(enviados, recibidos)
                }
                else -> ResultadoSincronizacion.Fallo(mensajePara(remoto))
            }
        } finally {
            mutexSync.unlock()   // se libera SIEMPRE, incluso si algo falla
        }
    }

    // Tras cada cambio local, intenta enviarlo en segundo plano.
    // No se espera el resultado: si falla, el cambio queda PENDIENTE y se reintenta después.
    private fun intentarSincronizar() {
        alcanceSync.launch { sincronizar() }
    }

    private fun mensajePara(resultado: ResultadoRemoto<*>): String = when (resultado) {
        is ResultadoRemoto.SinConexion ->
            "Sin conexión. Tus cambios quedaron guardados y se enviarán cuando vuelva la red."
        is ResultadoRemoto.Timeout ->
            "El servidor no respondió a tiempo. Se reintentará más tarde."
        is ResultadoRemoto.ErrorHttp ->
            "El servidor respondió con un error (${resultado.codigo}). Se reintentará más tarde."
        is ResultadoRemoto.Desconocido ->
            "Ocurrió un error inesperado al sincronizar."
        is ResultadoRemoto.Exito -> ""
    }
}

