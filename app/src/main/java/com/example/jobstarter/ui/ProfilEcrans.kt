package com.example.jobstarter.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jobstarter.model.Profil
import com.example.jobstarter.viewmodel.ProfilViewModel

@Composable
fun ProfilEcran(vm: ProfilViewModel, ouvrirCVs: () -> Unit) {
    val profil by vm.profil.collectAsStateWithLifecycle()
    val p = profil ?: Profil()
    var nom by rememberSaveable(profil?.id) { mutableStateOf(p.nom) }
    var prenom by rememberSaveable(profil?.id) { mutableStateOf(p.prenom) }
    var email by rememberSaveable(profil?.id) { mutableStateOf(p.email) }
    var telephone by rememberSaveable(profil?.id) { mutableStateOf(p.telephone) }
    var ville by rememberSaveable(profil?.id) { mutableStateOf(p.ville) }
    var competences by rememberSaveable(profil?.id) { mutableStateOf(p.competences) }
    var diplomes by rememberSaveable(profil?.id) { mutableStateOf(p.diplomes) }
    var formations by rememberSaveable(profil?.id) { mutableStateOf(p.formations) }
    Page("Mon profil", "Un profil professionnel local, sans compte ni connexion.") {
        Button(onClick = ouvrirCVs, modifier = Modifier.fillMaxWidth()) { Text("Gérer mes CV") }
        Champ("Nom", nom) { nom = it }
        Champ("Prénom", prenom) { prenom = it }
        Champ("E-mail", email) { email = it }
        Champ("Téléphone", telephone) { telephone = it }
        Champ("Ville", ville) { ville = it }
        Champ("Compétences techniques", competences, lignes = 3) { competences = it }
        Champ("Diplômes", diplomes, lignes = 3) { diplomes = it }
        Champ("Formations", formations, lignes = 3) { formations = it }
        Button(onClick = { vm.enregistrer(Profil(nom = nom.trim(), prenom = prenom.trim(), email = email.trim(), telephone = telephone.trim(), ville = ville.trim(), competences = competences.trim(), diplomes = diplomes.trim(), formations = formations.trim())) }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le profil") }
    }
}

@Composable
fun CVEcran(vm: ProfilViewModel) {
    val cvs by vm.cvs.collectAsStateWithLifecycle()
    val importEnCours by vm.importEnCours.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val selecteur = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importerCV(uri) }
    Page("Mes CV", "Vos PDF restent à l'emplacement choisi. Chaque import ajoute une version à votre liste et conserve les précédentes.") {
        Button(onClick = { selecteur.launch(arrayOf("application/pdf")) }, enabled = !importEnCours, modifier = Modifier.fillMaxWidth()) { Text("Importer un PDF") }
        if (importEnCours) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (cvs.isEmpty()) Information("Aucun CV importé. Ajoutez un PDF pour pouvoir suivre une candidature.")
        for ((index, cv) in cvs.withIndex()) Carte {
            Text(cv.nomFichier, style = MaterialTheme.typography.titleMedium)
            if (index == 0) Text("Dernière version importée", color = MaterialTheme.colorScheme.primary)
            Text("Importé le ${dateLisible(cv.dateImportation)} à ${heureLisible(cv.dateImportation)}")
            Text("Version n° ${cv.id}", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { ouvrirCV(context, cv.uri) }) { Text("Ouvrir le PDF") }
            TextButton(onClick = { selecteur.launch(arrayOf("application/pdf")) }, enabled = !importEnCours) { Text("Remplacer en conservant cette version") }
        }
    }
}
