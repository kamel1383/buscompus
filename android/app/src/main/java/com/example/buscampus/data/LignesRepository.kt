package com.example.buscampus.data

import com.example.buscampus.data.model.LigneResume
import com.example.buscampus.data.remote.BusApiService

interface LignesRepository {
    suspend fun getLignes(): List<LigneResume>
}

class NetworkLignesRepository(
    private val busApiService: BusApiService
) : LignesRepository {
    override suspend fun getLignes(): List<LigneResume> =
        busApiService.getLignes()
}