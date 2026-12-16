package com.example.jobstarter.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jobstarter.model.Entretien
import com.example.jobstarter.receiver.Rappels
import com.example.jobstarter.viewmodel.CandidaturesViewModel
import java.time.*

@Composable
fun PermissionsRappel() {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(Rappels.notificationsAutorisees(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = it }
    // Depuis Android 13, l'application doit demander l'autorisation d'afficher des notifications.
    if (!notifications && Build.VERSION.SDK_INT >= 33) {
        Information("Autorisez les notifications pour recevoir le rappel avant l'entretien.")
        OutlinedButton(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Autoriser les notifications") }
    }
}

@Composable
fun CalendrierEcran(vm: CandidaturesViewModel, ouvrirCandidature: (Long) -> Unit, modifier: (Long) -> Unit) {
    val entretiens by vm.entretiens.collectAsStateWithLifecycle()
    val candidatures by vm.candidatures.collectAsStateWithLifecycle()
    var filtre by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    Page("Mes entretiens", "Une chronologie simple, avec un rappel une heure avant chaque entretien.") {
        PermissionsRappel()
        OutlinedButton(onClick = { choisirDate(context, filtre?.let { LocalDate.parse(it) } ?: LocalDate.now()) { filtre = it.toString() } }) { Text(if (filtre == null) "Choisir une date" else "Date : ${dateLisible(debutJour(LocalDate.parse(filtre)))}") }
        if (filtre != null) TextButton(onClick = { filtre = null }) { Text("Afficher toutes les dates") }
        val affiches = entretiens.filter { filtre == null || Instant.ofEpochMilli(it.dateHeure).atZone(ZoneId.systemDefault()).toLocalDate().toString() == filtre }
        if (affiches.isEmpty()) Information("Aucun entretien pour cette sélection. Programmez un entretien depuis une candidature.")
        for (e in affiches) Carte {
            Text("${dateLisible(e.dateHeure)} à ${heureLisible(e.dateHeure)}", style = MaterialTheme.typography.titleMedium)
            Text(candidatures.firstOrNull { it.id == e.candidatureId }?.titre.orEmpty())
            Text(e.lieu)
            if (e.dateHeure < System.currentTimeMillis()) Text("Entretien passé", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                TextButton(onClick = { ouvrirCandidature(e.candidatureId) }) { Text("Candidature") }
                TextButton(onClick = { modifier(e.id) }) { Text("Modifier") }
            }
        }
    }
}

@Composable
fun EntretienEcran(candidatureId: Long, entretienId: Long, vm: CandidaturesViewModel, apres: () -> Unit) {
    val entretiens by vm.entretiens.collectAsStateWithLifecycle()
    val candidatures by vm.candidatures.collectAsStateWithLifecycle()
    val ancien = entretiens.firstOrNull { it.id == entretienId }
    if (entretienId != 0L && ancien == null) { Page("Entretien") { Information("Chargement ou entretien indisponible.") }; return }
    val dateInitiale = ancien?.dateHeure?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()) } ?: LocalDate.now().plusDays(1).atTime(9, 0).atZone(ZoneId.systemDefault())
    var date by rememberSaveable(ancien?.id) { mutableStateOf(dateInitiale.toLocalDate().toString()) }
    var heure by rememberSaveable(ancien?.id) { mutableStateOf(dateInitiale.toLocalTime().withSecond(0).withNano(0).toString()) }
    var lieu by rememberSaveable(ancien?.id) { mutableStateOf(ancien?.lieu.orEmpty()) }
    var notes by rememberSaveable(ancien?.id) { mutableStateOf(ancien?.notes.orEmpty()) }
    val association = ancien?.candidatureId ?: candidatureId
    val context = LocalContext.current
    Page(if (ancien == null) "Programmer un entretien" else "Modifier l'entretien", candidatures.firstOrNull { it.id == association }?.titre.orEmpty()) {
        OutlinedButton(onClick = { choisirDate(context, LocalDate.parse(date)) { date = it.toString() } }, modifier = Modifier.fillMaxWidth()) { Text("Date : ${dateLisible(debutJour(LocalDate.parse(date)))}") }
        OutlinedButton(onClick = { choisirHeure(context, LocalTime.parse(heure)) { heure = it.toString() } }, modifier = Modifier.fillMaxWidth()) { Text("Heure : $heure") }
        Champ("Lieu ou lien de visioconférence", lieu) { lieu = it }
        Champ("Notes de préparation", notes, lignes = 4) { notes = it }
        PermissionsRappel()
        Information("Rappel une heure avant. Si l'entretien commence dans moins d'une heure, le rappel est immédiat.")
        Button(onClick = {
            val instant = LocalDate.parse(date).atTime(LocalTime.parse(heure)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            vm.enregistrerEntretien(Entretien(id = entretienId, candidatureId = association, dateHeure = instant, lieu = lieu.trim(), notes = notes.trim()), apres)
        }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer l'entretien") }
    }
}
