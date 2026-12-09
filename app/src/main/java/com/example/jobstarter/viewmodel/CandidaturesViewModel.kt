package com.example.jobstarter.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.BuildConfig
import com.example.jobstarter.model.*
import com.example.jobstarter.receiver.Rappels
import com.example.jobstarter.service.TransfertCVService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CandidaturesViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as JobStarterApplication).database.dao()
    val candidatures = dao.observerCandidatures().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entretiens = dao.observerEntretiens().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun candidatureAvecEntretiens(id: Long) = dao.observerCandidatureAvecEntretiens(id)
    val progressionTransfert = TransfertCVService.progression
    val transfertDisponible = BuildConfig.CV_UPLOAD_URL.isNotBlank()
    var message by mutableStateOf<String?>(null)
        private set
    var enregistrement by mutableStateOf(false)
        private set
    fun effacerMessage() { message = null }

    fun transfererCV(id: Long) {
        if (!transfertDisponible) { message = "Aucun serveur de transfert configuré."; return }
        if (progressionTransfert.value != null) { message = "Attendez la fin du transfert en cours."; return }
        try {
            val contexte = getApplication<Application>()
            val intent = Intent(contexte, TransfertCVService::class.java).putExtra("candidatureId", id).putExtra("url", BuildConfig.CV_UPLOAD_URL)
            ContextCompat.startForegroundService(contexte, intent)
        } catch (_: Exception) { message = "Impossible de démarrer le transfert. Gardez l'application ouverte et réessayez." }
    }

    fun ajouter(offre: Offre, cvId: Long, date: Long, statut: String, commentaire: String, apres: (Long) -> Unit) {
        if (enregistrement) return
        enregistrement = true
        viewModelScope.launch {
            try {
                if (dao.trouverCV(cvId) == null) { message = "Importez et sélectionnez un CV avant d'enregistrer."; return@launch }
                val candidature = Candidature(offreId = offre.id, titre = offre.titre, entreprise = offre.entreprise,
                    localisation = offre.localisation, description = offre.description, lien = offre.lien,
                    demonstration = offre.demonstration, cvId = cvId, dateEnvoi = date, statut = statut, commentaire = commentaire.trim())
                val id = dao.insererCandidature(candidature)
                message = "Suivi local enregistré. Aucun dossier n'a été envoyé à une entreprise."
                apres(id)
            } catch (_: Exception) { message = "Impossible d'enregistrer la candidature." }
            finally { enregistrement = false }
        }
    }

    fun modifier(id: Long, statut: String, commentaire: String) {
        viewModelScope.launch {
            try { dao.modifierCandidature(id, statut, commentaire.trim()); message = "Candidature mise à jour." }
            catch (_: Exception) { message = "Impossible de modifier cette candidature." }
        }
    }
    fun supprimer(candidature: Candidature, apres: () -> Unit) {
        viewModelScope.launch {
            try {
                for (entretien in dao.entretiensCandidature(candidature.id)) Rappels.annuler(getApplication(), entretien.id)
                dao.supprimerCandidature(candidature)
                message = "Candidature et entretiens associés supprimés."
                apres()
            } catch (_: Exception) { message = "Impossible de supprimer cette candidature." }
        }
    }
    fun enregistrerEntretien(entretien: Entretien, apres: () -> Unit) {
        if (entretien.dateHeure <= System.currentTimeMillis()) { message = "Choisissez une date et une heure futures."; return }
        if (entretien.lieu.isBlank()) { message = "Indiquez un lieu ou un lien."; return }
        viewModelScope.launch {
            try {
                val ancien = if (entretien.id != 0L) dao.trouverEntretien(entretien.id) else null
                val nouveau = entretien.copy(rappelEnvoye = ancien != null && ancien.dateHeure == entretien.dateHeure && ancien.rappelEnvoye)
                val id = if (nouveau.id == 0L) dao.insererEntretien(nouveau) else { dao.modifierEntretien(nouveau); nouveau.id }
                Rappels.programmer(getApplication(), nouveau.copy(id = id))
                message = if (Rappels.notificationsAutorisees(getApplication())) "Entretien enregistré. Rappel prévu une heure avant." else "Entretien enregistré. Autorisez les notifications pour recevoir le rappel."
                apres()
            } catch (_: Exception) { message = "Impossible d'enregistrer cet entretien." }
        }
    }
    fun supprimerEntretien(entretien: Entretien) {
        viewModelScope.launch {
            try { dao.supprimerEntretien(entretien); Rappels.annuler(getApplication(), entretien.id) }
            catch (_: Exception) { message = "Impossible de supprimer cet entretien." }
        }
    }
}
