package com.example.jobstarter.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.BuildConfig
import com.example.jobstarter.model.*
import com.example.jobstarter.repository.CandidatureRepository
import com.example.jobstarter.service.TransfertCVService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CandidaturesViewModel(private val repo: CandidatureRepository) : ViewModel() {
    val candidatures = repo.candidatures.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entretiens = repo.entretiens.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun candidatureAvecEntretiens(id: Long) = repo.candidatureAvecEntretiens(id)
    val etatTransfert = TransfertCVService.etat
    val transfertDisponible = BuildConfig.CV_UPLOAD_URL.isNotBlank()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _enregistrement = MutableStateFlow(false)
    val enregistrement = _enregistrement.asStateFlow()

    fun effacerMessage() { _message.value = null }

    // Démarre le Service qui envoie le CV de la candidature au serveur.
    fun transfererCV(candidatureId: Long, cvId: Long) {
        if (!transfertDisponible || etatTransfert.value?.enCours == true) return
        viewModelScope.launch {
            try { repo.demarrerTransfert(candidatureId, cvId, BuildConfig.CV_UPLOAD_URL) }
            catch (_: Exception) { _message.value = "Impossible de démarrer le transfert du CV." }
        }
    }

    fun ajouter(offre: Offre, cvId: Long, date: Long, statut: String, commentaire: String, apres: (Long) -> Unit) {
        if (_enregistrement.value) return
        _enregistrement.value = true
        viewModelScope.launch {
            try {
                if (!repo.cvExiste(cvId)) { _message.value = "Importez et sélectionnez un CV avant d'enregistrer."; return@launch }
                val candidature = Candidature(offreId = offre.id, titre = offre.titre, entreprise = offre.entreprise,
                    localisation = offre.localisation, description = offre.description, lien = offre.lien,
                    cvId = cvId, dateEnvoi = date, statut = statut, commentaire = commentaire.trim())
                val id = repo.inserer(candidature)
                _message.value = "Candidature enregistrée."
                // Le sujet demande le transfert du CV lorsqu'une candidature est envoyée.
                transfererCV(id, cvId)
                apres(id)
            } catch (_: Exception) { _message.value = "Impossible d'enregistrer la candidature." }
            finally { _enregistrement.value = false }
        }
    }

    fun modifier(id: Long, statut: String, commentaire: String) {
        viewModelScope.launch {
            try { repo.modifier(id, statut, commentaire.trim()); _message.value = "Candidature mise à jour." }
            catch (_: Exception) { _message.value = "Impossible de modifier cette candidature." }
        }
    }
    fun supprimer(candidature: Candidature, apres: () -> Unit) {
        viewModelScope.launch {
            try {
                repo.supprimer(candidature)
                _message.value = "Candidature et entretiens associés supprimés."
                apres()
            } catch (_: Exception) { _message.value = "Impossible de supprimer cette candidature." }
        }
    }
    fun enregistrerEntretien(entretien: Entretien, apres: () -> Unit) {
        if (entretien.dateHeure <= System.currentTimeMillis()) { _message.value = "Choisissez une date et une heure futures."; return }
        if (entretien.lieu.isBlank()) { _message.value = "Indiquez un lieu ou un lien."; return }
        viewModelScope.launch {
            try {
                val notifications = repo.enregistrerEntretien(entretien)
                _message.value = if (notifications) "Entretien enregistré. Rappel prévu une heure avant." else "Entretien enregistré. Autorisez les notifications pour recevoir le rappel."
                apres()
            } catch (_: Exception) { _message.value = "Impossible d'enregistrer cet entretien." }
        }
    }
    fun supprimerEntretien(entretien: Entretien) {
        viewModelScope.launch {
            try { repo.supprimerEntretien(entretien) }
            catch (_: Exception) { _message.value = "Impossible de supprimer cet entretien." }
        }
    }
}
