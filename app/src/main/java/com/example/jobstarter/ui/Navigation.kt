package com.example.jobstarter.ui

import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.jobstarter.R
import com.example.jobstarter.fragment.*
import com.example.jobstarter.model.Offre
import com.example.jobstarter.viewmodel.*

private data class Onglet(val route: String, val titre: String, val icone: Int)
private val onglets = listOf(Onglet("accueil", "Accueil", R.drawable.ic_accueil), Onglet("offres", "Offres", R.drawable.ic_notification), Onglet("candidatures", "Candidatures", R.drawable.ic_candidatures), Onglet("profil", "Profil", R.drawable.ic_profil))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobStarterNavigation(profil: ProfilViewModel, offres: OffresViewModel, favoris: FavorisViewModel, candidatures: CandidaturesViewModel, candidatureDemandee: Long?, demandeTraitee: () -> Unit) {
    val nav = rememberNavController()
    val entree by nav.currentBackStackEntryAsState()
    val route = entree?.destination?.route ?: "accueil"
    var selection by rememberSaveable { mutableStateOf<Bundle?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val messageProfil = profil.message.collectAsStateWithLifecycle().value
    val messageFavoris = favoris.message.collectAsStateWithLifecycle().value
    val messageCandidatures = candidatures.message.collectAsStateWithLifecycle().value
    LaunchedEffect(messageProfil) { if (messageProfil != null) { snackbar.showSnackbar(messageProfil, actionLabel = "Fermer", duration = SnackbarDuration.Short); profil.effacerMessage() } }
    LaunchedEffect(messageFavoris) { if (messageFavoris != null) { snackbar.showSnackbar(messageFavoris, actionLabel = "Fermer", duration = SnackbarDuration.Short); favoris.effacerMessage() } }
    LaunchedEffect(messageCandidatures) { if (messageCandidatures != null) { snackbar.showSnackbar(messageCandidatures, actionLabel = "Fermer", duration = SnackbarDuration.Short); candidatures.effacerMessage() } }
    LaunchedEffect(candidatureDemandee) {
        if (candidatureDemandee != null) { nav.navigate("candidature/$candidatureDemandee") { launchSingleTop = true }; demandeTraitee() }
    }
    fun ouvrirOffre(offre: Offre) { selection = offre.versArguments(); nav.navigate("detail-offre") }
    fun ouvrirCandidature(id: Long) { nav.navigate("candidature/$id") }
    fun modifierEntretien(id: Long) { nav.navigate("entretien/0/$id") }
    val ongletActif = when {
        route == "profil" || route == "cv" -> "profil"
        route.contains("candidature") || route.startsWith("entretien") || route == "calendrier" -> "candidatures"
        route == "offres" || route == "favoris" || route == "detail-offre" -> "offres"
        else -> "accueil"
    }
    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = { TopAppBar(title = { Text("JobStarter") }, navigationIcon = { if (route !in onglets.map { it.route }) TextButton(onClick = { nav.popBackStack() }) { Text("Retour") } }) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                for (onglet in onglets) NavigationBarItem(selected = ongletActif == onglet.route, onClick = {
                    nav.navigate(onglet.route) {
                        popUpTo(nav.graph.findStartDestination().id)
                        launchSingleTop = true
                    }
                }, icon = { Icon(painterResource(onglet.icone), contentDescription = null) }, label = { Text(onglet.titre) })
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { marges ->
        NavHost(nav, startDestination = "accueil", modifier = Modifier.padding(marges)) {
            composable("accueil") { AccueilEcran(profil, favoris, candidatures, { nav.navigate("offres") }, ::ouvrirCandidature, { nav.navigate("calendrier") }) }
            composable("offres") { RechercheEcran(offres, ::ouvrirOffre) { nav.navigate("favoris") } }
            composable("profil") { ProfilEcran(profil) { nav.navigate("cv") } }
            composable("cv") { CVEcran(profil) }
            composable("favoris") { FavorisEcran(favoris, ::ouvrirOffre) }
            composable("detail-offre") {
                val arguments = selection
                if (arguments != null) AndroidFragment<OffreDetailFragment>(arguments = arguments, modifier = Modifier.fillMaxSize(), onUpdate = { fragment -> fragment.creerCandidature = { nav.navigate("nouvelle-candidature") } })
                else Page("Offre indisponible") { Information("Relancez une recherche pour retrouver cette offre.") }
            }
            composable("nouvelle-candidature") {
                val arguments = selection
                if (arguments != null) NouvelleCandidatureEcran(arguments.versOffre(), profil, candidatures, { nav.navigate("cv") }) { id ->
                    nav.navigate("candidature/$id") { popUpTo("nouvelle-candidature") { inclusive = true } }
                }
            }
            composable("candidatures") { CandidaturesEcran(candidatures, ::ouvrirCandidature) { nav.navigate("calendrier") } }
            composable("candidature/{id}") { destination ->
                DetailCandidatureEcran(destination.arguments?.getString("id")?.toLongOrNull() ?: -1, candidatures, profil,
                    { id -> nav.navigate("entretien/$id/0") }, ::modifierEntretien) { nav.popBackStack(); nav.navigate("candidatures") { launchSingleTop = true } }
            }
            composable("calendrier") { CalendrierEcran(candidatures, ::ouvrirCandidature, ::modifierEntretien) }
            composable("entretien/{candidatureId}/{entretienId}") { destination ->
                EntretienEcran(destination.arguments?.getString("candidatureId")?.toLongOrNull() ?: -1,
                    destination.arguments?.getString("entretienId")?.toLongOrNull() ?: 0, candidatures) { nav.popBackStack() }
            }
        }
    }
}
