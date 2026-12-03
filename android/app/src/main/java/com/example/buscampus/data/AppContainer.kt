package com.example.buscampus.data

import com.example.buscampus.data.remote.BusApiService
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

interface AppContainer {
    val lignesRepository: LignesRepository
}

class DefaultAppContainer : AppContainer {
    private val retrofit = Retrofit.Builder()
        .baseUrl("http://127.0.0.1:8000/api/")
        .addConverterFactory(
            Json.asConverterFactory(MediaType.get("application/json"))        )
        .build()

    private val busApiService: BusApiService by lazy {
        retrofit.create(BusApiService::class.java)
    }

    override val lignesRepository: LignesRepository by lazy {
        NetworkLignesRepository(busApiService)
    }
}