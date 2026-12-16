package com.example.jobstarter.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.jobstarter.api.*
import com.example.jobstarter.database.DatabaseHelper
import com.example.jobstarter.database.JobStarterDao
import com.example.jobstarter.model.*
import com.example.jobstarter.receiver.Rappels
import com.example.jobstarter.service.TransfertCVService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Les Repositories centralisent l'accès aux données : les ViewModels ne connaissent ni Room, ni Retrofit, ni le Context.

class ProfilRepository(private val dao: JobStarterDao, private val context: Context) {
    val profil = dao.observerProfil()
    val cvs = dao.observerCV()

    suspend fun enregistrerProfil(profil: Profil) = dao.enregistrerProfil(profil)

    // Vérifie que le fichier est un PDF, garde l'autorisation de lecture puis enregistre une nouvelle version du CV.
    suspend fun importerCV(uri: Uri) {
        val cv = withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val debut = resolver.openInputStream(uri)?.use {
                val octets = ByteArray(5)
                java.io.DataInputStream(it).readFully(octets)
                octets
            }
            require(debut?.toString(Charsets.US_ASCII) == "%PDF-") { "Choisissez un fichier PDF valide." }
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            var nom = "CV.pdf"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) nom = it.getString(0) ?: nom
            }
            CV(nomFichier = nom, uri = uri.toString())
        }
        dao.insererCV(cv)
    }
}

class FavoriRepository(private val dao: JobStarterDao) {
    val favoris = dao.observerFavoris()

    suspend fun ajouter(offre: Offre, domaine: String) = dao.ajouterFavori(offre.enFavori(domaine))
    suspend fun supprimer(id: String) = dao.supprimerFavori(id)
    suspend fun classer(id: String, domaine: String) = dao.classerFavori(id, domaine)
}

class CandidatureRepository(private val dao: JobStarterDao, private val context: Context) {
    val candidatures = dao.observerCandidatures()
    val entretiens = dao.observerEntretiens()

    fun candidatureAvecEntretiens(id: Long) = dao.observerCandidatureAvecEntretiens(id)
    suspend fun cvExiste(id: Long) = dao.trouverCV(id) != null
    suspend fun inserer(candidature: Candidature) = dao.insererCandidature(candidature)
    suspend fun modifier(id: Long, statut: String, commentaire: String) = dao.modifierCandidature(id, statut, commentaire)

    suspend fun supprimer(candidature: Candidature) {
        for (entretien in dao.entretiensCandidature(candidature.id)) Rappels.annuler(context, entretien.id)
        dao.supprimerCandidature(candidature)
    }

    // Enregistre l'entretien, programme son rappel et indique si les notifications sont autorisées.
    suspend fun enregistrerEntretien(entretien: Entretien): Boolean {
        val id = if (entretien.id == 0L) dao.insererEntretien(entretien) else { dao.modifierEntretien(entretien); entretien.id }
        val titre = dao.trouverCandidature(entretien.candidatureId)?.titre.orEmpty()
        Rappels.programmer(context, entretien.copy(id = id), titre)
        return Rappels.notificationsAutorisees(context)
    }

    suspend fun supprimerEntretien(entretien: Entretien) {
        dao.supprimerEntretien(entretien)
        Rappels.annuler(context, entretien.id)
    }

    // Retrouve l'adresse du CV puis démarre le Service de transfert.
    suspend fun demarrerTransfert(candidatureId: Long, cvId: Long, url: String) {
        val cv = dao.trouverCV(cvId) ?: return
        val intent = Intent(context, TransfertCVService::class.java)
            .putExtra("candidatureId", candidatureId).putExtra("uri", cv.uri).putExtra("url", url)
        ContextCompat.startForegroundService(context, intent)
    }
}

// Sans clé API, les offres viennent de la liste de démonstration ; sinon de l'API Jooble.
class OffreRepository(private val api: JoobleApi, private val historique: DatabaseHelper, private val cleApi: String) {
    val demonstration = cleApi.isBlank()

    suspend fun rechercher(recherche: RechercheRecente): List<Offre> {
        if (demonstration) {
            return OffresDemonstration.offres.filter {
                texteNormalise("${it.titre} ${it.description}").contains(texteNormalise(recherche.motCle)) &&
                    texteNormalise(it.localisation).contains(texteNormalise(recherche.ville)) &&
                    (recherche.domaine == "Tous" || it.domaine == recherche.domaine) && correspondType(it, recherche.typeContrat)
            }
        }
        // Jooble n'a pas de filtre « domaine » : le domaine est ajouté aux mots-clés.
        val mots = mutableListOf<String>()
        if (recherche.motCle.isNotBlank()) mots.add(recherche.motCle)
        if (recherche.domaine != "Tous" && recherche.domaine != "Autre") mots.add(recherche.domaine)
        if (recherche.typeContrat == "Stage") mots.add("stage")
        val reponse = api.rechercher(cleApi, RechercheJooble(mots.joinToString(" ").ifBlank { "emploi" }, recherche.ville.ifBlank { "Maroc" }))
        return reponse.jobs.orEmpty().mapNotNull { it.enOffre(recherche.domaine) }.filter { correspondType(it, recherche.typeContrat) }
    }

    suspend fun recentes() = withContext(Dispatchers.IO) { historique.getAllRecherches() }
    suspend fun insererRecherche(recherche: RechercheRecente) = withContext(Dispatchers.IO) { historique.insererRecherche(recherche) }
    suspend fun supprimerRecherche(id: Long) = withContext(Dispatchers.IO) { historique.supprimerRecherche(id) }
}
