package com.example.jobstarter.viewmodel

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.BuildConfig
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.api.*
import com.example.jobstarter.model.*
import kotlinx.coroutines.*
import retrofit2.HttpException
import java.io.IOException

class OffresViewModel(application: Application) : AndroidViewModel(application) {
    private val historique = (application as JobStarterApplication).historique
    var criteres by mutableStateOf(RechercheRecente())
    var demonstration by mutableStateOf(BuildConfig.JOOBLE_API_KEY.isBlank())
        private set
    var offres by mutableStateOf<List<Offre>>(emptyList())
        private set
    var recentes by mutableStateOf<List<RechercheRecente>>(emptyList())
        private set
    var chargement by mutableStateOf(false)
        private set
    var dejaRecherche by mutableStateOf(false)
        private set
    var plusDisponible by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    private var page = 1
    private var derniereRecherche = RechercheRecente()
    private var travail: Job? = null
    init { actualiserHistorique() }

    private fun actualiserHistorique() {
        viewModelScope.launch { recentes = withContext(Dispatchers.IO) { historique.getAllRecherches() } }
    }
    fun supprimerRecherche(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { historique.supprimerRecherche(id) }
            actualiserHistorique()
        }
    }
    fun changerMode(demo: Boolean) {
        travail?.cancel()
        demonstration = demo
        offres = emptyList(); message = null; chargement = false; dejaRecherche = false; plusDisponible = false
    }
    fun rechercher() {
        travail?.cancel()
        derniereRecherche = criteres.copy(motCle = criteres.motCle.trim(), ville = criteres.ville.trim(), dateRecherche = System.currentTimeMillis())
        page = 1
        offres = emptyList()
        plusDisponible = false
        chargement = true
        dejaRecherche = false
        message = null
        travail = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { historique.insererRecherche(derniereRecherche) }
                actualiserHistorique()
                chargerPage()
            } catch (annulation: CancellationException) { throw annulation }
            catch (_: Exception) {
                chargement = false
                dejaRecherche = true
                message = "Impossible d'enregistrer la recherche récente. Réessayez."
            }
        }
    }
    fun chargerPlus() {
        if (!chargement && plusDisponible) {
            page++
            travail = viewModelScope.launch { chargerPage() }
        }
    }
    private suspend fun chargerPage() {
        chargement = true; message = null; dejaRecherche = true
        val recherche = derniereRecherche
        try {
            val nouveaux: List<Offre>
            if (demonstration) {
                nouveaux = OffresDemonstration.offres.filter {
                    texteNormalise("${it.titre} ${it.description}").contains(texteNormalise(recherche.motCle)) &&
                        texteNormalise(it.localisation).contains(texteNormalise(recherche.ville)) &&
                        (recherche.domaine == "Tous" || it.domaine == recherche.domaine) && correspondType(it, recherche.typeContrat)
                }
                plusDisponible = false
            } else {
                if (BuildConfig.JOOBLE_API_KEY.isBlank()) { message = "Les offres réelles ne sont pas configurées. Consultez le README ou activez la démonstration."; return }
                val mots = mutableListOf<String>()
                if (recherche.motCle.isNotBlank()) mots.add(recherche.motCle)
                if (recherche.domaine != "Tous" && recherche.domaine != "Autre") mots.add(recherche.domaine)
                if (recherche.typeContrat == "Stage") mots.add("stage")
                val reponse = ClientJooble.api.rechercher(BuildConfig.JOOBLE_API_KEY,
                    RechercheJooble(mots.joinToString(" ").ifBlank { "emploi" }, recherche.ville.ifBlank { "Maroc" }, page))
                val distantes = reponse.jobs.orEmpty()
                nouveaux = distantes.mapNotNull { it.enOffre(recherche.domaine) }.filter { correspondType(it, recherche.typeContrat) }
                plusDisponible = distantes.isNotEmpty() && page * 20 < reponse.totalCount
            }
            offres = (offres + nouveaux).distinctBy { it.id }
        } catch (annulation: CancellationException) { throw annulation }
        catch (erreur: HttpException) {
            message = when (erreur.code()) {
                403 -> "Clé Jooble refusée. Vérifiez qu'elle concerne le Maroc."
                429 -> "Quota Jooble atteint. Réessayez plus tard."
                else -> "Le service d'offres est indisponible (${erreur.code()})."
            }
            if (page > 1) page--
        } catch (_: IOException) { message = "Connexion impossible. Vérifiez Internet et réessayez."; if (page > 1) page-- }
        catch (_: Exception) { message = "Impossible de lire les offres reçues."; if (page > 1) page-- }
        finally { chargement = false }
    }
}
