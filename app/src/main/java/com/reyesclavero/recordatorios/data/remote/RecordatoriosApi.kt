package com.reyesclavero.recordatorios.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

// Los endpoints del servidor, declarados como funciones. Retrofit genera la implementación.
// Las rutas son RELATIVAS: la URL base (http://10.0.2.2:3000/) se configura aparte.
interface RecordatoriosApi {

    // Consultar todos los recordatorios remotos
    @GET("recordatorios")
    suspend fun obtenerTodos(): List<RecordatorioDto>

    // Crear o reemplazar con id conocido → idempotente: repetirlo no duplica
    @PUT("recordatorios/{id}")
    suspend fun guardar(
        @Path("id") id: String,
        @Body recordatorio: RecordatorioDto
    ): RecordatorioDto

    // Eliminar (el servidor responde 204, sin contenido)
    @DELETE("recordatorios/{id}")
    suspend fun eliminar(@Path("id") id: String)
}

