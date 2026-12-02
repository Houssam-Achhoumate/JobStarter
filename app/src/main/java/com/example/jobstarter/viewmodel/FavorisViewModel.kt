package com.example.jobstarter.viewmodel

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.model.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavorisViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as JobStarterApplication).database.dao()
    val favoris = dao.observerFavoris().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var message by mutableStateOf<String?>(null)
        private set
    fun effacerMessage() { message = null }
    fun ajouter(offre: Offre, domaine: String) {
        viewModelScope.launch {
            try { dao.ajouterFavori(offre.enFavori(domaine)); message = "Offre enregistrée dans vos favoris." }
            catch (_: Exception) { message = "Impossible d'enregistrer ce favori." }
        }
    }
    fun supprimer(id: String) {
        viewModelScope.launch {
            try { dao.supprimerFavori(id); message = "Favori supprimé." }
            catch (_: Exception) { message = "Impossible de supprimer ce favori." }
        }
    }
    fun classer(id: String, domaine: String) {
        viewModelScope.launch {
            try { dao.classerFavori(id, domaine) }
            catch (_: Exception) { message = "Impossible de modifier le domaine." }
        }
    }
}
