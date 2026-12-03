package com.example.buscampus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.buscampus.data.model.LigneResume
import com.example.buscampus.data.remote.DetailApi
import com.example.buscampus.data.remote.NouvelleLigne
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
@Composable
fun EcranAdmin(
    token: String?,
    connecter: (String) -> Unit,
    changerCompte: () -> Unit,
    publie: () -> Unit,
    retour: () -> Unit,
    listeModifiee: () -> Unit = {}
) {
    if (token == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = retour) {
                Text("← Retour")
            }
            Text(
                "Espace administration",
                style = MaterialTheme.typography.headlineMedium
            )
            Text("Connecte-toi avec le compte administrateur.")
            BoutonConnexion(autoriserInscription = false, onToken = connecter)
        }
        return
    }

    // Un changement de compte réinitialise le formulaire et la sélection.
    key(token) {
        AdministrationConnectee(
            token = token,
            changerCompte = changerCompte,
            publie = publie,
            retour = retour,
            listeModifiee = listeModifiee
        )
    }
}

@Composable
private fun AdministrationConnectee(
    token: String,
    changerCompte: () -> Unit,
    publie: () -> Unit,
    retour: () -> Unit,
    listeModifiee: () -> Unit
) {
    val auth = "Bearer $token"
    val scope = rememberCoroutineScope()

    var admin by remember { mutableStateOf<Boolean?>(null) }
    var lignes by remember { mutableStateOf(emptyList<LigneResume>()) }
    var erreur by remember { mutableStateOf<String?>(null) }
    var tentative by remember { mutableIntStateOf(0) }
    var envoi by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }

    var idEnEdition by rememberSaveable { mutableStateOf<Int?>(null) }
    var numero by rememberSaveable { mutableStateOf("") }
    var trajet by rememberSaveable { mutableStateOf("") }
    var arrets by rememberSaveable { mutableStateOf("") }
    var departs by rememberSaveable { mutableStateOf("") }

    var ligneASupprimer by remember { mutableStateOf<LigneResume?>(null) }

    fun afficherErreur(e: Exception) {
        when (e) {
            is CancellationException -> throw e

            is HttpException -> when (e.code()) {
                400 -> erreur = "Vérifie les champs du formulaire."
                401 -> changerCompte()
                403 -> erreur = "Cette action est réservée à l’administrateur."
                404 -> erreur = "Cette ligne est introuvable. Actualise la liste."
                409 -> erreur = "Ce numéro de ligne existe déjà."
                else -> erreur = "Le serveur a répondu avec le code ${e.code()}."
            }

            is IOException -> erreur =
                "Connexion interrompue. Vérifie que Spring est lancé."

            else -> erreur = "Impossible de traiter la réponse du serveur."
        }
    }

    fun executerAction(action: suspend () -> Unit) {
        if (envoi) return

        envoi = true
        erreur = null
        info = null

        scope.launch {
            try {
                action()
            } catch (e: Exception) {
                afficherErreur(e)
            } finally {
                envoi = false
            }
        }
    }

    fun viderFormulaire() {
        idEnEdition = null
        numero = ""
        trajet = ""
        arrets = ""
        departs = ""
        erreur = null
    }

    LaunchedEffect(token, tentative) {
        admin = null
        erreur = null

        try {
            val profil = DetailApi.service.profil(auth)

            if (profil.admin) {
                lignes = DetailApi.service.listerPourAdmin()
            }

            admin = profil.admin
        } catch (e: Exception) {
            afficherErreur(e)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = retour, enabled = !envoi) {
            Text("← Retour")
        }

        Text(
            "Espace administration",
            style = MaterialTheme.typography.headlineMedium
        )

        info?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        if (admin == null) {
            Text(erreur ?: "Chargement de l’espace administration…")

            if (erreur != null) {
                OutlinedButton(onClick = { tentative++ }) {
                    Text("Réessayer")
                }
            }
            return@Column
        }

        if (admin == false) {
            Text("La gestion des lignes est réservée à l’administrateur.")

            OutlinedButton(onClick = changerCompte) {
                Text("Changer de compte")
            }
            return@Column
        }

        Text(
            "Lignes existantes",
            style = MaterialTheme.typography.titleLarge
        )

        if (lignes.isEmpty()) {
            Text("Aucune ligne enregistrée.")
        }

        lignes.forEach { ligne ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(ligne.numero, style = MaterialTheme.typography.titleMedium)
                    Text(ligne.trajet)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !envoi,
                            onClick = {
                                executerAction {
                                    val detail = DetailApi.service.getDetail(
                                        ligne.id, auth
                                    )

                                    idEnEdition = detail.id
                                    numero = detail.numero
                                    trajet = detail.trajet
                                    arrets = detail.arrets.joinToString("\n")
                                    departs = detail.departs.joinToString(", ")
                                }
                            }
                        ) {
                            Text("Modifier")
                        }

                        TextButton(
                            enabled = !envoi,
                            onClick = { ligneASupprimer = ligne }
                        ) {
                            Text(
                                "Supprimer",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = if (idEnEdition == null) {
                "Nouvelle ligne"
            } else {
                "Modifier la ligne n° $idEnEdition"
            },
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = numero,
            onValueChange = { numero = it },
            label = { Text("Numéro de ligne") },
            placeholder = { Text("Ligne 3") },
            singleLine = true,
            enabled = !envoi,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = trajet,
            onValueChange = { trajet = it },
            label = { Text("Trajet") },
            placeholder = { Text("Résidence → Campus") },
            singleLine = true,
            enabled = !envoi,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = arrets,
            onValueChange = { arrets = it },
            label = { Text("Arrêts dans l’ordre") },
            supportingText = { Text("Écris un arrêt par ligne.") },
            minLines = 3,
            enabled = !envoi,
            modifier = Modifier.fillMaxWidth()
        )

        SelecteurDeparts(
            departs = departs,
            enabled = !envoi,
            onChange = { departs = it }
        )

        erreur?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
        }

        Button(
            enabled = !envoi,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val listeArrets = arrets.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val listeDeparts = departs.split(',', '\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val formatHeure = Regex("([01][0-9]|2[0-3]):[0-5][0-9]")

                val probleme = when {
                    numero.trim().length !in 1..40 ->
                        "Le numéro doit contenir entre 1 et 40 caractères."

                    trajet.trim().length !in 1..160 ->
                        "Le trajet doit contenir entre 1 et 160 caractères."

                    listeArrets.size !in 2..50 ->
                        "Indique entre 2 et 50 arrêts."

                    listeArrets.any { it.length > 100 } ->
                        "Le nom d’un arrêt dépasse 100 caractères."

                    listeDeparts.size !in 1..100 ->
                        "Indique entre 1 et 100 départs."

                    listeDeparts.any { !formatHeure.matches(it) } ->
                        "Utilise le format HH:mm, par exemple 07:30."

                    else -> null
                }

                if (probleme != null) {
                    erreur = probleme
                } else {
                    val demande = NouvelleLigne(
                        numero = numero.trim(),
                        trajet = trajet.trim(),
                        arrets = listeArrets,
                        departs = listeDeparts
                    )

                    val id = idEnEdition

                    executerAction {
                        if (id == null) {
                            DetailApi.service.ajouter(auth, demande)
                            publie()
                        } else {
                            DetailApi.service.modifier(id, auth, demande)
                            viderFormulaire()
                            info = "Ligne modifiée."
                            listeModifiee()
                            tentative++
                        }
                    }
                }
            }
        ) {
            Text(
                when {
                    envoi -> "Opération en cours…"
                    idEnEdition != null -> "Enregistrer les modifications"
                    else -> "Publier la ligne"
                }
            )
        }

        if (idEnEdition != null) {
            TextButton(
                enabled = !envoi,
                onClick = { viderFormulaire() }
            ) {
                Text("Annuler la modification")
            }
        }

        TextButton(
            enabled = !envoi,
            onClick = { tentative++ }
        ) {
            Text("Actualiser la liste")
        }

        TextButton(onClick = changerCompte, enabled = !envoi) {
            Text("Changer de compte")
        }
    }

    ligneASupprimer?.let { ligne ->
        AlertDialog(
            onDismissRequest = { ligneASupprimer = null },
            title = { Text("Supprimer ${ligne.numero} ?") },
            text = {
                Text("Le trajet « ${ligne.trajet} », ses arrêts et ses départs seront supprimés.")
            },
            dismissButton = {
                TextButton(onClick = { ligneASupprimer = null }) {
                    Text("Annuler")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ligneASupprimer = null

                        executerAction {
                            DetailApi.service.supprimer(ligne.id, auth)
                            if (idEnEdition == ligne.id) {
                                viderFormulaire()
                            }
                            info = "Ligne supprimée."
                            listeModifiee()
                            tentative++
                        }
                    }
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

}
@Composable
private fun SelecteurDeparts(
    departs: String,
    enabled: Boolean,
    onChange: (String) -> Unit
) {
    val contexte = LocalContext.current

    val horaires = departs.split(',', '\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    // Un index correspond à un départ existant. null signifie « ajouter ».
    fun ouvrirHorloge(index: Int?) {
        val heureInitiale = index?.let { horaires[it] } ?: "07:00"
        val heures = heureInitiale.substringBefore(":").toInt()
        val minutes = heureInitiale.substringAfter(":").toInt()

        TimePickerDialog(
            contexte,
            { _, heureChoisie, minuteChoisie ->
                val nouvelHoraire = String.format(
                    Locale.ROOT, "%02d:%02d", heureChoisie, minuteChoisie
                )

                val nouveauxHoraires = horaires.toMutableList()

                if (index == null) {
                    nouveauxHoraires.add(nouvelHoraire)
                } else {
                    nouveauxHoraires[index] = nouvelHoraire
                }

                onChange(nouveauxHoraires.joinToString(", "))
            },
            heures,
            minutes,
            true // Affichage sur 24 heures
        ).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Heures de départ",
            style = MaterialTheme.typography.titleMedium
        )

        horaires.forEachIndexed { index, horaire ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = enabled,
                    onClick = { ouvrirHorloge(index) }
                ) {
                    Text(horaire)
                }

                TextButton(
                    enabled = enabled,
                    onClick = {
                        val nouveauxHoraires = horaires.toMutableList()
                        nouveauxHoraires.removeAt(index)
                        onChange(nouveauxHoraires.joinToString(", "))
                    }
                ) {
                    Text("Retirer")
                }
            }
        }

        OutlinedButton(
            enabled = enabled && horaires.size < 100,
            onClick = { ouvrirHorloge(null) }
        ) {
            Text("+ Ajouter un départ")
        }
    }
}