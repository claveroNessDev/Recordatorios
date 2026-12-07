package com.reyesclavero.recordatorios.data.remote

import com.reyesclavero.recordatorios.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

// Construye el cliente HTTP y la API. Se crea UNA vez (desde ContenedorApp).
object ClienteRemoto {

    // Tolerante: si el servidor agrega campos nuevos, la app no falla
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun crearApi(urlBase: String): RecordatoriosApi {
        // Registra cada solicitud y respuesta en Logcat, solo en la versión de desarrollo
        val registro = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
            else HttpLoggingInterceptor.Level.NONE
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)   // máximo para establecer la conexión
            .readTimeout(15, TimeUnit.SECONDS)      // máximo esperando la respuesta
            .writeTimeout(15, TimeUnit.SECONDS)     // máximo enviando el cuerpo
            .addInterceptor(registro)
            .build()

        return Retrofit.Builder()
            .baseUrl(urlBase)                       // viene de BuildConfig.API_BASE_URL
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(RecordatoriosApi::class.java)
    }
}