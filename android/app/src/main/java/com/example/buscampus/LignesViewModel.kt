package com.example.buscampus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.buscampus.data.LignesRepository
import com.example.buscampus.data.model.LigneResume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

sealed interface LignesUiState {
    object Chargement : LignesUiState
    data class Succes(val lignes: List<LigneResume>) : LignesUiState
    object Erreur : LignesUiState
}

class LignesViewModel(
    private val repository: LignesRepository
) : ViewModel() {

    var uiState by mutableStateOf<LignesUiState>(LignesUiState.Chargement)
        private set

    init {
        chargerLignes()
    }

    fun chargerLignes() {
        uiState = LignesUiState.Chargement
        viewModelScope.launch {
            uiState = try {
                LignesUiState.Succes(repository.getLignes())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LignesUiState.Erreur
            }
        }
    }
}