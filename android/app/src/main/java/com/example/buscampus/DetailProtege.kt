package com.example.buscampus

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.buscampus.data.remote.DetailApi
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

@Composable
fun DetailProtege(
    id: Int,
    token: String?,
    connecter: (String) -> Unit,
    sessionExpiree: () -> Unit,
    estFavorite: Boolean,
    basculerFavori: (Int) -> Unit,
    retour: () -> Unit
) {
    var messageConnexion by remember { mutableStateOf<String?>(null) }

    if (token == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = retour) { Text("← Retour") }
            Text("Horaires de la ligne", style = MaterialTheme.typography.headlineSmall)
            Text(messageConnexion ?: "Connecte-toi pour consulter les arrêts et les départs.")
            BoutonConnexion { nouveauToken ->
                messageConnexion = null
                connecter(nouveauToken)
            }
        }
        return
    }

    var tentative by remember(id, token) { mutableIntStateOf(0) }
    var ligne by remember(id, token) { mutableStateOf<LigneBus?>(null) }
    var erreur by remember(id, token) { mutableStateOf<String?>(null) }

    LaunchedEffect(id, token, tentative) {
        erreur = null
        try {
            ligne = DetailApi.service.getDetail(id, "Bearer $token")
        } catch (e: HttpException) {
            when (e.code()) {
                401 -> {
                    messageConnexion = "Spring a refusé la session. Reconnecte-toi."
                    sessionExpiree()
                }
                404 -> erreur = "Cette ligne est introuvable."
                else -> erreur = "Erreur du serveur (${e.code()})."
            }
        } catch (e: IOException) {
            erreur = "Impossible de joindre Spring. Vérifie le serveur et le câble USB."
        } catch (e: SerializationException) {
            erreur = "Le détail reçu ne correspond pas au format attendu."
        }
    }

    val detail = ligne
    if (detail != null) {
        EcranDetail(
            ligne = detail,
            estFavorite = estFavorite,
            basculerFavori = basculerFavori,
            retour = retour
        )
    } else {
        Column(modifier = Modifier.padding(20.dp)) {
            TextButton(onClick = retour) { Text("← Retour") }
            Text(erreur ?: "Chargement des horaires…")
            if (erreur != null) {
                Button(onClick = { tentative++ }) { Text("Réessayer") }
            }
        }
    }
}