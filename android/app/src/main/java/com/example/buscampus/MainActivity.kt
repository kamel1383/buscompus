package com.example.buscampus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.buscampus.data.DefaultAppContainer
import com.example.buscampus.data.model.LigneResume
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
@kotlinx.serialization.Serializable
data class LigneBus(
    val id: Int,
    val numero: String,
    val trajet: String,
    val arrets: List<String>,
    val departs: List<String>
)



class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val couleurs = if (isSystemInDarkTheme()) {
                darkColorScheme(
                    primary = Color(0xFF79D8CC),
                    secondary = Color(0xFFA6C9ED),
                    primaryContainer = Color(0xFF00504B),
                    onPrimaryContainer = Color(0xFFB0FFF3)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF006B62),
                    secondary = Color(0xFF24587A),
                    background = Color(0xFFF4F8F7),
                    surface = Color(0xFFF4F8F7),
                    primaryContainer = Color(0xFFC6F4EC),
                    onPrimaryContainer = Color(0xFF003B36)
                )
            }

            MaterialTheme(colorScheme = couleurs) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BusCampusApp()
                }
            }
        } // ferme setContent
    } // ferme onCreate
} // ferme MainActivity

@Composable
fun BusCampusApp() {
    val navigation = rememberNavController()
    val context = LocalContext.current
    val store = remember(context) { FavorisStore(context) }
    val favoris by store.favoris.collectAsState(initial = emptySet())
    val scope = rememberCoroutineScope()
    var favorisSeulement by rememberSaveable { mutableStateOf(false) }
    val lignesViewModel = viewModel<LignesViewModel> {
        LignesViewModel(DefaultAppContainer().lignesRepository)
    }
    var token by remember { mutableStateOf<String?>(null) }
    NavHost(
        navController = navigation,
        startDestination = "lignes",
        modifier = Modifier.safeDrawingPadding()
    ) {
        composable("admin") {
            EcranAdmin(
                token = token,
                connecter = { token = it },
                changerCompte = { token = null },
                publie = {
                    favorisSeulement = false
                    lignesViewModel.chargerLignes()
                    navigation.popBackStack()
                },
                retour = { navigation.popBackStack() },
                listeModifiee = { lignesViewModel.chargerLignes() }
            )
        }
        composable(
            route = "lignes/{ligneId}",
            arguments = listOf(navArgument("ligneId") { type = NavType.IntType })
        ) { destination ->
            val id = requireNotNull(destination.arguments).getInt("ligneId")

            DetailProtege(
                id = id,
                token = token,
                connecter = { nouveauToken -> token = nouveauToken },
                sessionExpiree = { token = null },
                estFavorite = id.toString() in favoris,
                basculerFavori = { ligneId ->
                    scope.launch { store.basculerFavori(ligneId) }
                },
                retour = { navigation.popBackStack() }
            )
        }

        composable("lignes") {
            when (val etat = lignesViewModel.uiState) {
                LignesUiState.Chargement -> {
                    Text("Chargement des lignes…", modifier = Modifier.padding(20.dp))
                }

                LignesUiState.Erreur -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Impossible de charger les lignes de bus.")
                        Button(onClick = lignesViewModel::chargerLignes) {
                            Text("Réessayer")
                        }
                    }
                }

                is LignesUiState.Succes -> {
                    val lignesAffichees = if (favorisSeulement) {
                        etat.lignes.filter { ligne -> ligne.id.toString() in favoris }
                    } else {
                        etat.lignes
                    }

                    EcranLignes(
                        lignes = lignesAffichees,
                        favorisSeulement = favorisSeulement,
                        changerFiltre = { favorisSeulement = it },
                        ouvrirLigne = { id -> navigation.navigate("lignes/$id") },
                        ouvrirAdmin = { navigation.navigate("admin") },
                        actualiser = { lignesViewModel.chargerLignes() } ,
                        estConnecte = token != null,
                        deconnecter = {
                            token = null
                            favorisSeulement = false
                            android.widget.Toast.makeText(
                                context,
                                "Vous êtes déconnecté.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }

                        )
                }
            }
        }
    }
}

@Composable
fun EcranLignes(
    lignes: List<LigneResume>,
    favorisSeulement: Boolean,
    changerFiltre: (Boolean) -> Unit,
    ouvrirLigne: (Int) -> Unit,
    ouvrirAdmin: () -> Unit,
    actualiser: () -> Unit,
    estConnecte: Boolean,
    deconnecter: () -> Unit
) {
    var menuOuvert by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF073F46)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.buscampus_logo),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().padding(5.dp)
                        )
                    }

                    Text(
                        text = "BusCampus",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box {
                    TextButton(onClick = { menuOuvert = true }) {
                        Text("Menu ⋮")
                    }

                    DropdownMenu(
                        expanded = menuOuvert,
                        onDismissRequest = { menuOuvert = false }
                    )

                    {
                        DropdownMenuItem(
                            text = { Text("Toutes les lignes") },
                            onClick = {
                                changerFiltre(false)
                                menuOuvert = false
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Mes favoris") },
                            onClick = {
                                changerFiltre(true)
                                menuOuvert = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Actualiser les lignes") },
                            onClick = {
                                menuOuvert = false
                                actualiser()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Espace administration") },
                            onClick = {
                                menuOuvert = false
                                ouvrirAdmin()
                            }
                        )
                        if (estConnecte) {
                            HorizontalDivider()

                            DropdownMenuItem(
                                text = { Text("Se déconnecter") },
                                onClick = {
                                    menuOuvert = false
                                    deconnecter()
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = if (favorisSeulement) "Mes favoris" else "Toutes les lignes",
                style = MaterialTheme.typography.titleMedium
            )
        }
        item(key = "meteo_bizerte") {
            CarteMeteo()
        }
        if (favorisSeulement && lignes.isEmpty()) {
            item {
                Text("Aucune ligne favorite. Ouvre une ligne pour ajouter une étoile.")
            }
        }

        items(lignes, key = { it.id }) { ligne ->
            ElevatedCard(
                onClick = { ouvrirLigne(ligne.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text(
                            text = ligne.numero,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = ligne.trajet,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Voir les arrêts et les départs  →",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun EcranDetail(
    ligne: LigneBus?,
    estFavorite: Boolean,
    basculerFavori: (Int) -> Unit,
    retour: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = retour) { Text("← Retour") }
        }

        if (ligne == null) {
            item { Text("Ligne introuvable") }
        } else {
            item {
                Text(ligne.numero, style = MaterialTheme.typography.headlineLarge)
                Text(ligne.trajet, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { basculerFavori(ligne.id) }) {
                    Text(
                        if (estFavorite) "★ Retirer des favoris"
                        else "☆ Ajouter aux favoris"
                    )
                }
                OutlinedButton(
                    onClick = {
                        val intent =
                            android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "${ligne.numero} — ${ligne.trajet}"
                                )
                            }
                        context.startActivity(
                            android.content.Intent.createChooser(intent, "Partager le trajet")
                        )
                    }
                ) {
                    Text("Partager le trajet")
                }
            }

            item { Text("Arrêts", style = MaterialTheme.typography.titleLarge) }
            items(ligne.arrets) { arret -> Text(arret) }

            item {
                Text(
                    "Départs depuis ${ligne.arrets.first()}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(ligne.departs) { heure -> Text(heure) }
        }
    }
}
