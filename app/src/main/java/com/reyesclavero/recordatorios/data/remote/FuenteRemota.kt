package com.reyesclavero.recordatorios.data.remote

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

// Resultado de una llamada remota: cada tipo de falla es un caso distinto
sealed interface ResultadoRemoto<out T> {
    data class Exito<T>(val datos: T) : ResultadoRemoto<T>
    data class ErrorHttp(val codigo: Int) : ResultadoRemoto<Nothing>        // el servidor respondió 4xx o 5xx
    data object Timeout : ResultadoRemoto<Nothing>                          // el servidor no respondió a tiempo
    data object SinConexion : ResultadoRemoto<Nothing>                      // no se pudo llegar al servidor
    data class Desconocido(val causa: Throwable) : ResultadoRemoto<Nothing> // ej. JSON con formato inesperado
}

// ¿Vale la pena reintentar más tarde? Los 4xx son errores de la solicitud: repetirla no los arregla
val ResultadoRemoto<*>.esReintentable: Boolean
    get() = when (this) {
        is ResultadoRemoto.SinConexion, is ResultadoRemoto.Timeout -> true
        is ResultadoRemoto.ErrorHttp -> codigo >= 500
        else -> false
    }

// Único punto de contacto con la red. Ninguna pantalla ni ViewModel usa Retrofit directamente.
class FuenteRemota(private val api: RecordatoriosApi) {

    suspend fun obtenerTodos(): ResultadoRemoto<List<RecordatorioDto>> =
        llamar { api.obtenerTodos() }

    suspend fun guardar(dto: RecordatorioDto): ResultadoRemoto<RecordatorioDto> =
        llamar { api.guardar(dto.id, dto) }

    suspend fun eliminar(id: String): ResultadoRemoto<Unit> =
        llamar { api.eliminar(id) }

    // Convierte excepciones en resultados. El ORDEN de los catch importa:
    // SocketTimeoutException es un tipo de IOException, por eso va antes.
    private suspend fun <T> llamar(bloque: suspend () -> T): ResultadoRemoto<T> =
        try {
            ResultadoRemoto.Exito(bloque())
        } catch (e: CancellationException) {
            throw e                                       // no se "traga" la cancelación de la corrutina
        } catch (e: HttpException) {
            ResultadoRemoto.ErrorHttp(e.code())
        } catch (e: SocketTimeoutException) {
            ResultadoRemoto.Timeout
        } catch (e: IOException) {
            ResultadoRemoto.SinConexion
        } catch (e: Exception) {
            ResultadoRemoto.Desconocido(e)
        }
}

