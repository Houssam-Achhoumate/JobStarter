package com.example.jobstarter.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.model.*
import com.example.jobstarter.repository.OffreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OffresViewModel(private val repo: OffreRepository) : ViewModel() {
    val demonstration = repo.demonstration
    private val _criteres = MutableStateFlow(RechercheRecente())
    val criteres = _criteres.asStateFlow()
    private val _offres = MutableStateFlow<List<Offre>>(emptyList())
    val offres = _offres.asStateFlow()
    private val _recentes = MutableStateFlow<List<RechercheRecente>>(emptyList())
    val recentes = _recentes.asStateFlow()
    private val _chargement = MutableStateFlow(false)
    val chargement = _chargement.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init { viewModelScope.launch { _recentes.value = repo.recentes() } }

    fun changerCriteres(criteres: RechercheRecente) { _criteres.value = criteres }

    fun supprimerRecherche(id: Long) {
        viewModelScope.launch {
            repo.supprimerRecherche(id)
            _recentes.value = repo.recentes()
        }
    }

    fun rechercher() {
        if (_chargement.value) return
        val recherche = _criteres.value.copy(motCle = _criteres.value.motCle.trim(), ville = _criteres.value.ville.trim(), dateRecherche = System.currentTimeMillis())
        _chargement.value = true
        _message.value = null
        _offres.value = emptyList()
        viewModelScope.launch {
            try {
                // La recherche est d'abord ajoutée à l'historique (SQLiteOpenHelper).
                repo.insererRecherche(recherche)
                _recentes.value = repo.recentes()
                _offres.value = repo.rechercher(recherche)
                if (_offres.value.isEmpty()) _message.value = "Aucune offre ne correspond à vos critères."
            } catch (_: Exception) {
                _message.value = "Impossible de charger les offres. Vérifiez votre connexion et réessayez."
            } finally {
                _chargement.value = false
            }
        }
    }
}
