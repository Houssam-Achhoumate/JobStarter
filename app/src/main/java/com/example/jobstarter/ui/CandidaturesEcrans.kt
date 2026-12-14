package com.example.jobstarter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jobstarter.model.*
import com.example.jobstarter.viewmodel.*
import java.time.LocalDate

@Composable
fun CandidaturesEcran(vm: CandidaturesViewModel, ouvrir: (Long) -> Unit, calendrier: () -> Unit) {
    val candidatures by vm.candidatures.collectAsStateWithLifecycle()
    var filtre by rememberSaveable { mutableStateOf("Tous") }
    Page("Mes candidatures", "Le suivi de vos démarches, enregistré uniquement sur cet appareil.") {
        Button(onClick = calendrier, modifier = Modifier.fillMaxWidth()) { Text("Calendrier des entretiens") }
        Choix("Statut", filtre, listOf("Tous") + StatutCandidature.entries.map { it.libelle }) { filtre = it }
        val affichees = candidatures.filter { filtre == "Tous" || StatutCandidature.valueOf(it.statut).libelle == filtre }
        if (affichees.isEmpty()) Information("Aucune candidature pour ce statut. Ouvrez une offre pour enregistrer un suivi.")
        for (c in affichees) Card(onClick = { ouvrir(c.id) }, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.demonstration) Text("OFFRE FICTIVE", style = MaterialTheme.typography.labelSmall)
                Text(c.titre, style = MaterialTheme.typography.titleMedium)
                Text(c.entreprise)
                Text("${StatutCandidature.valueOf(c.statut).libelle} · ${dateLisible(c.dateEnvoi)}", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun NouvelleCandidatureEcran(offre: Offre, profilVM: ProfilViewModel, vm: CandidaturesViewModel, ouvrirCVs: () -> Unit, apres: (Long) -> Unit) {
    val cvs by profilVM.cvs.collectAsStateWithLifecycle()
    val enregistrement by vm.enregistrement.collectAsStateWithLifecycle()
    var cvId by rememberSaveable { mutableLongStateOf(0L) }
    var statut by rememberSaveable { mutableStateOf(StatutCandidature.ENVOYEE.libelle) }
    var commentaire by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val context = LocalContext.current
    LaunchedEffect(cvs) { if (cvId == 0L && cvs.isNotEmpty()) cvId = cvs.first().id }
    Page("Nouvelle candidature", "${offre.titre} · ${offre.entreprise}") {
        Information("Vous enregistrez un suivi local. Aucun dossier ne sera envoyé à une entreprise.")
        if (offre.demonstration) Information("Cette candidature concerne une offre fictive.")
        if (cvs.isEmpty()) {
            Information("Importez d'abord un CV PDF.")
            Button(onClick = ouvrirCVs) { Text("Gérer mes CV") }
        } else {
            val options = cvs.map { "Version ${it.id} · ${it.nomFichier}" }
            val selection = cvs.firstOrNull { it.id == cvId }
            Choix("CV associé", selection?.let { "Version ${it.id} · ${it.nomFichier}" } ?: "Choisir un CV", options) { choix -> cvId = cvs[options.indexOf(choix)].id }
            OutlinedButton(onClick = { choisirDate(context, LocalDate.parse(date)) { date = it.toString() } }) { Text("Date déclarée d'envoi : ${dateLisible(debutJour(LocalDate.parse(date)))}") }
            Choix("Statut", statut, StatutCandidature.entries.map { it.libelle }) { statut = it }
            Champ("Commentaire", commentaire, lignes = 3) { commentaire = it }
            Button(onClick = { vm.ajouter(offre, cvId, debutJour(LocalDate.parse(date)), StatutCandidature.entries.first { it.libelle == statut }.name, commentaire, apres) }, enabled = cvId != 0L && !enregistrement, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le suivi local") }
        }
    }
}

@Composable
fun DetailCandidatureEcran(id: Long, vm: CandidaturesViewModel, profilVM: ProfilViewModel, entretien: (Long) -> Unit, modifierEntretien: (Long) -> Unit, supprimer: () -> Unit) {
    val detail by remember(id) { vm.candidatureAvecEntretiens(id) }.collectAsStateWithLifecycle(initialValue = null)
    val cvs by profilVM.cvs.collectAsStateWithLifecycle()
    val c = detail?.candidature
    val progression by vm.progressionTransfert.collectAsStateWithLifecycle()
    if (c == null) { Page("Candidature") { Information("Chargement ou candidature indisponible.") }; return }
    var statut by rememberSaveable(id) { mutableStateOf(StatutCandidature.valueOf(c.statut).libelle) }
    var commentaire by rememberSaveable(id) { mutableStateOf(c.commentaire) }
    var confirmation by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Page(c.titre, c.entreprise) {
        if (c.demonstration) Information("Suivi d'une offre fictive de démonstration.")
        Text("${c.localisation} · Date déclarée : ${dateLisible(c.dateEnvoi)}")
        val cv = cvs.firstOrNull { it.id == c.cvId }
        Text("CV : ${cv?.nomFichier ?: "Chargement…"} · version ${c.cvId}")
        if (cv != null) OutlinedButton(onClick = { ouvrirCV(context, cv.uri) }) { Text("Ouvrir le CV associé") }
        if (c.lien.isNotBlank()) TextButton(onClick = { ouvrirLien(context, c.lien) }) { Text("Ouvrir l'offre d'origine") }
        Choix("Statut de la candidature", statut, StatutCandidature.entries.map { it.libelle }) { statut = it }
        Champ("Commentaire", commentaire, lignes = 3) { commentaire = it }
        Button(onClick = { vm.modifier(id, StatutCandidature.entries.first { it.libelle == statut }.name, commentaire) }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer les modifications") }
        HorizontalDivider()
        Text("Transfert du CV", style = MaterialTheme.typography.titleLarge)
        Text("Ce transfert envoie le PDF au serveur local de démonstration. Il ne transmet pas votre candidature à une entreprise.", style = MaterialTheme.typography.bodyMedium)
        if (c.messageTransfert.isNotBlank()) Information(c.messageTransfert, erreur = c.etatTransfert == "ECHEC")
        val transfert = progression
        if (transfert?.candidatureId == id) {
            LinearProgressIndicator(progress = { transfert.pourcentage / 100f }, modifier = Modifier.fillMaxWidth())
            Text("${transfert.pourcentage} % transférés · confirmation du serveur attendue")
        }
        if (!vm.transfertDisponible) Text("Aucun serveur de transfert configuré.")
        OutlinedButton(onClick = { vm.transfererCV(id) }, enabled = vm.transfertDisponible && progression == null, modifier = Modifier.fillMaxWidth()) { Text("Transférer le CV vers le serveur de démonstration") }
        HorizontalDivider()
        Text("Entretiens associés", style = MaterialTheme.typography.titleLarge)
        Button(onClick = { entretien(id) }) { Text("Programmer un entretien") }
        val associes = detail?.entretiens.orEmpty().sortedBy { it.dateHeure }
        if (associes.isEmpty()) Text("Aucun entretien programmé.")
        for (e in associes) Carte {
            Text("${dateLisible(e.dateHeure)} à ${heureLisible(e.dateHeure)}")
            Text(e.lieu)
            if (e.notes.isNotBlank()) Text(e.notes)
            TextButton(onClick = { modifierEntretien(e.id) }) { Text("Modifier l'entretien") }
            TextButton(onClick = { vm.supprimerEntretien(e) }) { Text("Supprimer l'entretien") }
        }
        TextButton(onClick = { confirmation = true }, enabled = c.etatTransfert != "EN_COURS") { Text("Supprimer la candidature") }
    }
    if (confirmation) AlertDialog(onDismissRequest = { confirmation = false }, title = { Text("Supprimer ce suivi ?") }, text = { Text("Les entretiens associés et leurs rappels seront également supprimés.") }, confirmButton = { TextButton(onClick = { confirmation = false; vm.supprimer(c, supprimer) }) { Text("Supprimer") } }, dismissButton = { TextButton(onClick = { confirmation = false }) { Text("Annuler") } })
}
