package com.example.buscampus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.buscampus.data.remote.DetailApi
import com.example.buscampus.data.remote.LoginRequest
import java.io.IOException
import kotlinx.coroutines.launch
import retrofit2.HttpException

private val formatIdentifiant = Regex("[a-zA-Z0-9._-]{3,40}")

@Composable
fun BoutonConnexion(
    autoriserInscription: Boolean = true,
    onToken: (String) -> Unit
) {
    var inscription by rememberSaveable(autoriserInscription) { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var erreur by remember { mutableStateOf<String?>(null) }
    var enCours by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (inscription) "Créer un compte étudiant" else "Connexion à BusCampus",
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                erreur = null
            },
            label = { Text("Identifiant") },
            singleLine = true,
            enabled = !enCours,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                erreur = null
            },
            label = { Text("Mot de passe") },
            singleLine = true,
            enabled = !enCours,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        if (inscription) {
            OutlinedTextField(
                value = confirmation,
                onValueChange = {
                    confirmation = it
                    erreur = null
                },
                label = { Text("Confirmer le mot de passe") },
                singleLine = true,
                enabled = !enCours,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
        }

        erreur?.let { message ->
            Text(text = message, color = MaterialTheme.colorScheme.error)
        }

        Button(
            enabled = !enCours && username.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val identifiant = username.trim()

                if (inscription) {
                    erreur = when {
                        !formatIdentifiant.matches(identifiant) ->
                            "Choisis un identifiant de 3 à 40 caractères : lettres, chiffres, point, tiret ou _."

                        password.length < 8 ->
                            "Choisis un mot de passe d’au moins 8 caractères."

                        password.toByteArray(Charsets.UTF_8).size > 72 ->
                            "Le mot de passe est trop long."

                        password != confirmation ->
                            "Les deux mots de passe sont différents."

                        else -> null
                    }

                    if (erreur != null) return@Button
                }

                val demande = LoginRequest(username = identifiant, password = password)
                erreur = null
                enCours = true

                scope.launch {
                    try {
                        val reponse = if (inscription) {
                            DetailApi.service.register(demande)
                        } else {
                            DetailApi.service.login(demande)
                        }

                        password = ""
                        confirmation = ""
                        onToken(reponse.token)
                    } catch (e: HttpException) {
                        erreur = when (e.code()) {
                            400 -> "Vérifie l’identifiant et le mot de passe."
                            401 -> "Identifiant ou mot de passe incorrect."
                            409 -> "Cet identifiant est déjà utilisé."
                            else -> "Erreur du serveur (${e.code()})."
                        }
                    } catch (e: IOException) {
                        erreur = "Impossible de joindre Spring. Vérifie le serveur et la connexion USB."
                    } finally {
                        enCours = false
                    }
                }
            }
        ) {
            Text(
                when {
                    enCours -> "Veuillez patienter…"
                    inscription -> "Créer mon compte"
                    else -> "Se connecter"
                }
            )
        }

        if (autoriserInscription) {
            TextButton(
                enabled = !enCours,
                onClick = {
                    inscription = !inscription
                    password = ""
                    confirmation = ""
                    erreur = null
                }
            ) {
                Text(
                    if (inscription) "Déjà inscrit ? Se connecter"
                    else "Créer un compte étudiant"
                )
            }
        }
    }
}