package com.example.buscampus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.buscampus.data.remote.MeteoActuelle
import com.example.buscampus.data.remote.MeteoApi
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

sealed interface EtatMeteo {
    object Chargement : EtatMeteo
    object Erreur : EtatMeteo
    data class Succes(val meteo: MeteoActuelle) : EtatMeteo
}

class MeteoViewModel : ViewModel() {
    var etat by mutableStateOf<EtatMeteo>(EtatMeteo.Chargement)
        private set

    init {
        charger()
    }

    fun charger() {
        etat = EtatMeteo.Chargement

        viewModelScope.launch {
            etat = try {
                val reponse = MeteoApi.service.getMeteo(
                    latitude = 37.27,
                    longitude = 9.87
                )
                EtatMeteo.Succes(reponse.current)
            } catch (e: IOException) {
                EtatMeteo.Erreur
            } catch (e: HttpException) {
                EtatMeteo.Erreur
            } catch (e: SerializationException) {
                EtatMeteo.Erreur
            }
        }
    }
}

private fun descriptionMeteo(code: Int): String = when (code) {
    0 -> "Ciel dégagé"
    1 -> "Plutôt dégagé"
    2 -> "Partiellement nuageux"
    3 -> "Ciel couvert"
    45, 48 -> "Brouillard"
    51, 53, 55 -> "Bruine"
    56, 57 -> "Bruine verglaçante"
    61, 63, 65 -> "Pluie"
    66, 67 -> "Pluie verglaçante"
    71, 73, 75, 77 -> "Neige"
    80, 81, 82 -> "Averses"
    85, 86 -> "Averses de neige"
    95 -> "Orage"
    96, 99 -> "Orage avec grêle"
    else -> "Conditions variables"
}

@Composable
fun CarteMeteo(meteoViewModel: MeteoViewModel = viewModel()) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Météo à Bizerte",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            when (val etat = meteoViewModel.etat) {
                EtatMeteo.Chargement -> {
                    Text("Chargement de la météo…")
                }

                EtatMeteo.Erreur -> {
                    Text("Météo indisponible.")
                    TextButton(onClick = meteoViewModel::charger) {
                        Text("Réessayer")
                    }
                }

                is EtatMeteo.Succes -> {
                    val meteo = etat.meteo

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${meteo.temperature.roundToInt()}°C",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = descriptionMeteo(meteo.codeMeteo),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Vent : ${meteo.vent.roundToInt()} km/h",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Text(
                        text = "Source : Open-Meteo",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}