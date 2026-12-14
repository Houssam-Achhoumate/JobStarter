package com.example.jobstarter.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.model.*
import com.example.jobstarter.repository.FavoriRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavorisViewModel(private val repo: FavoriRepository) : ViewModel() {
    val favoris = repo.favoris.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun effacerMessage() { _message.value = null }
    fun ajouter(offre: Offre, domaine: String) {
        viewModelScope.launch {
            try { repo.ajouter(offre, domaine); _message.value = "Offre enregistrée dans vos favoris." }
            catch (_: Exception) { _message.value = "Impossible d'enregistrer ce favori." }
        }
    }
    fun supprimer(id: String) {
        viewModelScope.launch {
            try { repo.supprimer(id); _message.value = "Favori supprimé." }
            catch (_: Exception) { _message.value = "Impossible de supprimer ce favori." }
        }
    }
    fun classer(id: String, domaine: String) {
        viewModelScope.launch {
            try { repo.classer(id, domaine) }
            catch (_: Exception) { _message.value = "Impossible de modifier le domaine." }
        }
    }
}
