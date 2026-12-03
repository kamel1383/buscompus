package com.example.buscampus.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class ReponseMeteo(
    val current: MeteoActuelle
)

@Serializable
data class MeteoActuelle(
    @SerialName("temperature_2m")
    val temperature: Double,

    @SerialName("weather_code")
    val codeMeteo: Int,

    @SerialName("wind_speed_10m")
    val vent: Double
)

interface MeteoApiService {
    @GET("v1/forecast")
    suspend fun getMeteo(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") champs: String =
            "temperature_2m,weather_code,wind_speed_10m",
        @Query("temperature_unit") uniteTemperature: String = "celsius",
        @Query("wind_speed_unit") uniteVent: String = "kmh",
        @Query("timezone") fuseau: String = "Africa/Tunis"
    ): ReponseMeteo
}

object MeteoApi {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    val service: MeteoApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(
                json.asConverterFactory(MediaType.get("application/json"))
            )
            .build()
            .create(MeteoApiService::class.java)
    }
}