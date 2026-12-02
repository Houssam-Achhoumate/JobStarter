package com.example.jobstarter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.text.HtmlCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jobstarter.model.*
import com.example.jobstarter.viewmodel.*

@Composable
fun RechercheEcran(vm: OffresViewModel, ouvrirOffre: (Offre) -> Unit, ouvrirFavoris: () -> Unit) {
    Page("Trouver une opportunité", "Stages et emplois au Maroc.") {
        OutlinedButton(onClick = ouvrirFavoris, modifier = Modifier.fillMaxWidth()) { Text("Mes offres favorites") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Offres de démonstration")
            Switch(checked = vm.demonstration, onCheckedChange = vm::changerMode)
        }
        Information(if (vm.demonstration) "DÉMONSTRATION : offres fictives, aucun appel à une API réelle." else "Source : Jooble Maroc. Le domaine complète les mots-clés ; le type filtre les résultats chargés.")
        Champ("Mot-clé ou métier", vm.criteres.motCle) { vm.criteres = vm.criteres.copy(motCle = it) }
        Champ("Ville au Maroc", vm.criteres.ville) { vm.criteres = vm.criteres.copy(ville = it) }
        Choix("Domaine d'activité", vm.criteres.domaine, DOMAINES) { vm.criteres = vm.criteres.copy(domaine = it) }
        Choix("Type de contrat", vm.criteres.typeContrat, TYPES_CONTRAT) { vm.criteres = vm.criteres.copy(typeContrat = it) }
        Button(onClick = vm::rechercher, enabled = !vm.chargement, modifier = Modifier.fillMaxWidth()) { Text("Rechercher") }
        if (vm.chargement) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.message?.let { Information(it, erreur = true) }
        if (vm.dejaRecherche && !vm.chargement && vm.offres.isEmpty() && vm.message == null) Information("Aucune offre dans les résultats chargés. Modifiez les critères ou chargez la page suivante.")
        if (vm.offres.isNotEmpty()) Text("${vm.offres.size} offre(s) affichée(s)", style = MaterialTheme.typography.titleMedium)
        for (offre in vm.offres) CarteOffre(offre) { ouvrirOffre(offre) }
        if (vm.plusDisponible) OutlinedButton(onClick = vm::chargerPlus, enabled = !vm.chargement, modifier = Modifier.fillMaxWidth()) { Text("Charger plus") }
        if (vm.recentes.isNotEmpty()) {
            HorizontalDivider()
            Text("Recherches récentes", style = MaterialTheme.typography.titleLarge)
            for (recherche in vm.recentes) Carte {
                Text("${recherche.motCle.ifBlank { "Tous les métiers" }} · ${recherche.ville.ifBlank { "Maroc" }}")
                Text("${recherche.domaine} · ${recherche.typeContrat}", style = MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(onClick = { vm.criteres = recherche; vm.rechercher() }) { Text("Relancer") }
                    TextButton(onClick = { vm.supprimerRecherche(recherche.id) }) { Text("Effacer") }
                }
            }
        }
    }
}

@Composable
fun FavorisEcran(vm: FavorisViewModel, ouvrirOffre: (Offre) -> Unit) {
    val favoris by vm.favoris.collectAsStateWithLifecycle()
    var domaine by rememberSaveable { mutableStateOf("Tous") }
    Page("Mes favoris", "Vos offres sont conservées sur cet appareil, y compris sans connexion.") {
        Choix("Filtrer par domaine", domaine, DOMAINES) { domaine = it }
        val affiches = favoris.filter { domaine == "Tous" || it.domaine == domaine }
        if (affiches.isEmpty()) Information("Aucune offre favorite pour ce domaine.")
        for (favori in affiches) {
            CarteOffre(favori.enOffre()) { ouvrirOffre(favori.enOffre()) }
            Choix("Classer cette offre", favori.domaine, DOMAINES.drop(1)) { vm.classer(favori.offreId, it) }
            TextButton(onClick = { vm.supprimer(favori.offreId) }) { Text("Supprimer ce favori") }
        }
    }
}

@Composable
fun DetailOffreEcran(offre: Offre, vm: FavorisViewModel, candidature: () -> Unit) {
    val favoris by vm.favoris.collectAsStateWithLifecycle()
    val enregistre = favoris.any { it.offreId == offre.id }
    var domaine by rememberSaveable(offre.id) { mutableStateOf(offre.domaine) }
    val context = LocalContext.current
    Page(offre.titre, offre.entreprise) {
        if (offre.demonstration) Information("Offre fictive de démonstration.")
        Carte {
            Text(offre.localisation, style = MaterialTheme.typography.titleMedium)
            Text("Contrat : ${offre.typeContrat}")
            Text("Domaine de classement : $domaine")
        }
        Text(if (offre.demonstration) "Description" else "Description abrégée", style = MaterialTheme.typography.titleLarge)
        Text(HtmlCompat.fromHtml(offre.description, HtmlCompat.FROM_HTML_MODE_LEGACY).toString())
        if (offre.lien.isNotBlank()) OutlinedButton(onClick = { ouvrirLien(context, offre.lien) }, modifier = Modifier.fillMaxWidth()) { Text("Voir l'annonce sur le site source") }
        Choix("Domaine pour vos favoris", domaine, DOMAINES.drop(1)) { domaine = it }
        OutlinedButton(onClick = { if (enregistre) vm.supprimer(offre.id) else vm.ajouter(offre, domaine) }, modifier = Modifier.fillMaxWidth()) { Text(if (enregistre) "Retirer des favoris" else "Ajouter aux favoris") }
        Button(onClick = candidature, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer une candidature") }
    }
}
