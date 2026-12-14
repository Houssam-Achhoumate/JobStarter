package com.example.jobstarter.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.BuildConfig
import com.example.jobstarter.api.*
import com.example.jobstarter.model.*
import com.example.jobstarter.repository.OffreRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import java.io.IOException

class OffresViewModel(private val repo: OffreRepository) : ViewModel() {
    private val _criteres = MutableStateFlow(RechercheRecente())
    val criteres = _criteres.asStateFlow()
    private val _demonstration = MutableStateFlow(BuildConfig.JOOBLE_API_KEY.isBlank())
    val demonstration = _demonstration.asStateFlow()
    private val _offres = MutableStateFlow<List<Offre>>(emptyList())
    val offres = _offres.asStateFlow()
    private val _recentes = MutableStateFlow<List<RechercheRecente>>(emptyList())
    val recentes = _recentes.asStateFlow()
    private val _chargement = MutableStateFlow(false)
    val chargement = _chargement.asStateFlow()
    private val _dejaRecherche = MutableStateFlow(false)
    val dejaRecherche = _dejaRecherche.asStateFlow()
    private val _plusDisponible = MutableStateFlow(false)
    val plusDisponible = _plusDisponible.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private var page = 1
    private var derniereRecherche = RechercheRecente()
    private var travail: Job? = null
    init { actualiserHistorique() }

    private fun actualiserHistorique() {
        viewModelScope.launch { _recentes.value = repo.recentes() }
    }
    fun changerCriteres(criteres: RechercheRecente) { _criteres.value = criteres }
    fun supprimerRecherche(id: Long) {
        viewModelScope.launch {
            repo.supprimerRecherche(id)
            actualiserHistorique()
        }
    }
    fun changerMode(demo: Boolean) {
        travail?.cancel()
        _demonstration.value = demo
        _offres.value = emptyList(); _message.value = null; _chargement.value = false; _dejaRecherche.value = false; _plusDisponible.value = false
    }
    fun rechercher() {
        travail?.cancel()
        val criteres = _criteres.value
        derniereRecherche = criteres.copy(motCle = criteres.motCle.trim(), ville = criteres.ville.trim(), dateRecherche = System.currentTimeMillis())
        page = 1
        _offres.value = emptyList()
        _plusDisponible.value = false
        _chargement.value = true
        _dejaRecherche.value = false
        _message.value = null
        travail = viewModelScope.launch {
            try {
                repo.insererRecherche(derniereRecherche)
                actualiserHistorique()
                chargerPage()
            } catch (annulation: CancellationException) { throw annulation }
            catch (_: Exception) {
                _chargement.value = false
                _dejaRecherche.value = true
                _message.value = "Impossible d'enregistrer la recherche récente. Réessayez."
            }
        }
    }
    fun chargerPlus() {
        if (!_chargement.value && _plusDisponible.value) {
            page++
            travail = viewModelScope.launch { chargerPage() }
        }
    }
    private suspend fun chargerPage() {
        _chargement.value = true; _message.value = null; _dejaRecherche.value = true
        val recherche = derniereRecherche
        try {
            val nouveaux: List<Offre>
            if (_demonstration.value) {
                nouveaux = OffresDemonstration.offres.filter {
                    texteNormalise("${it.titre} ${it.description}").contains(texteNormalise(recherche.motCle)) &&
                        texteNormalise(it.localisation).contains(texteNormalise(recherche.ville)) &&
                        (recherche.domaine == "Tous" || it.domaine == recherche.domaine) && correspondType(it, recherche.typeContrat)
                }
                _plusDisponible.value = false
            } else {
                if (BuildConfig.JOOBLE_API_KEY.isBlank()) { _message.value = "Les offres réelles ne sont pas configurées. Consultez le README ou activez la démonstration."; return }
                val mots = mutableListOf<String>()
                if (recherche.motCle.isNotBlank()) mots.add(recherche.motCle)
                if (recherche.domaine != "Tous" && recherche.domaine != "Autre") mots.add(recherche.domaine)
                if (recherche.typeContrat == "Stage") mots.add("stage")
                val reponse = repo.rechercher(BuildConfig.JOOBLE_API_KEY,
                    RechercheJooble(mots.joinToString(" ").ifBlank { "emploi" }, recherche.ville.ifBlank { "Maroc" }, page))
                val distantes = reponse.jobs.orEmpty()
                nouveaux = distantes.mapNotNull { it.enOffre(recherche.domaine) }.filter { correspondType(it, recherche.typeContrat) }
                _plusDisponible.value = distantes.isNotEmpty() && page * 20 < reponse.totalCount
            }
            _offres.value = (_offres.value + nouveaux).distinctBy { it.id }
        } catch (annulation: CancellationException) { throw annulation }
        catch (erreur: HttpException) {
            _message.value = when (erreur.code()) {
                403 -> "Clé Jooble refusée. Vérifiez qu'elle concerne le Maroc."
                429 -> "Quota Jooble atteint. Réessayez plus tard."
                else -> "Le service d'offres est indisponible (${erreur.code()})."
            }
            if (page > 1) page--
        } catch (_: IOException) { _message.value = "Connexion impossible. Vérifiez Internet et réessayez."; if (page > 1) page-- }
        catch (_: Exception) { _message.value = "Impossible de lire les offres reçues."; if (page > 1) page-- }
        finally { _chargement.value = false }
    }
}
