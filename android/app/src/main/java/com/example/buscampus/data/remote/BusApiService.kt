package com.example.buscampus.data.remote

import com.example.buscampus.data.model.LigneResume
import retrofit2.http.GET

interface BusApiService {
    @GET("lignes")
    suspend fun getLignes(): List<LigneResume>
}