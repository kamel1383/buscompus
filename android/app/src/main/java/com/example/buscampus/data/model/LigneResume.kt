package com.example.buscampus.data.model

import kotlinx.serialization.Serializable

@Serializable
data class LigneResume(
    val id: Int,
    val numero: String,
    val trajet: String
)