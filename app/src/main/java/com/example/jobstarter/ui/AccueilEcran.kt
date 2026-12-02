package com.example.jobstarter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jobstarter.model.StatutCandidature
import com.example.jobstarter.viewmodel.*
import kotlinx.coroutines.delay

@Composable
private fun Compteur(nombre: Int, libelle: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(18.dp)) {
            Text(nombre.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(libelle, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AccueilEcran(profilVM: ProfilViewModel, favorisVM: FavorisViewModel, candidaturesVM: CandidaturesViewModel, rechercher: () -> Unit, ouvrirCandidature: (Long) -> Unit, calendrier: () -> Unit) {
    val profil by profilVM.profil.collectAsStateWithLifecycle()
    val favoris by favorisVM.favoris.collectAsStateWithLifecycle()
    val candidatures by candidaturesVM.candidatures.collectAsStateWithLifecycle()
    val entretiens by candidaturesVM.entretiens.collectAsStateWithLifecycle()
    var maintenant by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { maintenant = System.currentTimeMillis(); delay(60_000) } }
    Page(if (profil?.prenom.isNullOrBlank()) "Votre prochain départ" else "Bonjour ${profil?.prenom}", "Votre recherche professionnelle en un coup d'œil.") {
        Button(onClick = rechercher, modifier = Modifier.fillMaxWidth()) { Text("Explorer les offres") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Compteur(favoris.size, "Offres favorites", Modifier.weight(1f))
            Compteur(candidatures.size, "Candidatures suivies", Modifier.weight(1f))
        }
        Text("Répartition par statut", style = MaterialTheme.typography.titleLarge)
        if (candidatures.isEmpty()) Information("Vos statistiques apparaîtront après l'enregistrement de vos premières candidatures.")
        for (statut in StatutCandidature.entries) {
            val nombre = candidatures.count { it.statut == statut.name }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(statut.libelle); Text(nombre.toString()) }
            LinearProgressIndicator(progress = { if (candidatures.isEmpty()) 0f else nombre.toFloat() / candidatures.size }, modifier = Modifier.fillMaxWidth())
        }
        Text("Prochains entretiens", style = MaterialTheme.typography.titleLarge)
        val prochains = entretiens.filter { it.dateHeure > maintenant }.take(3)
        if (prochains.isEmpty()) Text("Aucun entretien à venir.")
        for (e in prochains) Carte {
            Text("${dateLisible(e.dateHeure)} à ${heureLisible(e.dateHeure)}", style = MaterialTheme.typography.titleMedium)
            Text(candidatures.firstOrNull { it.id == e.candidatureId }?.titre.orEmpty())
            Text(e.lieu)
            TextButton(onClick = { ouvrirCandidature(e.candidatureId) }) { Text("Consulter la candidature") }
        }
        OutlinedButton(onClick = calendrier, modifier = Modifier.fillMaxWidth()) { Text("Tous mes entretiens") }
        Text("Les statuts sont déclarés par vous. JobStarter ne transmet aucune candidature à une entreprise.", style = MaterialTheme.typography.bodySmall)
    }
}
