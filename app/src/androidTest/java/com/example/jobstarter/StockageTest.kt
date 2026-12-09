package com.example.jobstarter

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.jobstarter.api.OffresDemonstration
import com.example.jobstarter.database.*
import com.example.jobstarter.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StockageTest {
    @Test fun profilFavorisVersionsCandidatureEntretienEtPersistance() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nom = "verification-room.db"
        context.deleteDatabase(nom)
        var db = Room.databaseBuilder(context, JobStarterDatabase::class.java, nom).build()
        try {
            var dao = db.dao()
            dao.enregistrerProfil(Profil(nom = "Test", prenom = "Étudiant", ville = "Rabat"))
            dao.enregistrerProfil(Profil(nom = "Test", prenom = "Étudiant", ville = "Fès"))
            assertEquals("Fès", dao.observerProfil().first()!!.ville)
            val cv1 = dao.insererCV(CV(nomFichier = "cv-fictif.pdf", uri = "content://test/cv1"))
            dao.insererCV(CV(nomFichier = "cv-fictif-v2.pdf", uri = "content://test/cv2"))
            val offre = OffresDemonstration.offres.first()
            dao.ajouterFavori(offre.enFavori("Informatique"))
            dao.ajouterFavori(offre.enFavori("Informatique"))
            assertEquals(1, dao.observerFavoris().first().size)
            dao.classerFavori(offre.id, "Autre")
            assertEquals("Autre", dao.observerFavoris().first().single().domaine)
            val id = dao.insererCandidature(Candidature(offreId = offre.id, titre = offre.titre, entreprise = offre.entreprise, localisation = offre.localisation, description = offre.description, lien = "", demonstration = true, cvId = cv1, dateEnvoi = 1))
            dao.modifierCandidature(id, StatutCandidature.ENTRETIEN.name, "Préparer la présentation")
            val entretien = dao.insererEntretien(Entretien(candidatureId = id, dateHeure = System.currentTimeMillis() + 7200000, lieu = "Rabat"))
            val avec = dao.observerCandidatureAvecEntretiens(id).first()!!
            assertEquals(id, avec.candidature.id)
            assertEquals(1, avec.entretiens.size)
            dao.supprimerFavori(offre.id)
            assertEquals(cv1, dao.trouverCandidature(id)!!.cvId)
            assertEquals(2, dao.observerCV().first().size)
            db.close()
            db = Room.databaseBuilder(context, JobStarterDatabase::class.java, nom).build()
            dao = db.dao()
            assertEquals(StatutCandidature.ENTRETIEN.name, dao.trouverCandidature(id)!!.statut)
            assertEquals("Rabat", dao.trouverEntretien(entretien)!!.lieu)
            assertEquals(2, dao.observerCV().first().size)
            dao.modifierEntretien(dao.trouverEntretien(entretien)!!.copy(lieu = "Visioconférence"))
            assertEquals("Visioconférence", dao.trouverEntretien(entretien)!!.lieu)
            dao.supprimerCandidature(dao.trouverCandidature(id)!!)
            assertTrue(dao.observerEntretiens().first().isEmpty())
        } finally { db.close(); context.deleteDatabase(nom) }
    }

    @Test fun historiqueSQLiteLimiteDedoublonnageEtReouverture() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nom = "verification-recherches.db"
        context.deleteDatabase(nom)
        var helper = DatabaseHelper(context, nom)
        try {
            for (index in 1..25) helper.insererRecherche(RechercheRecente(motCle = "Kotlin $index", ville = "Rabat", dateRecherche = index.toLong()))
            assertEquals(20, helper.getAllRecherches().size)
            helper.insererRecherche(RechercheRecente(motCle = "Kotlin 25", ville = "Rabat", dateRecherche = 100))
            assertEquals(20, helper.getAllRecherches().size)
            helper.close()
            helper = DatabaseHelper(context, nom)
            assertEquals("Kotlin 25", helper.getAllRecherches().first().motCle)
            helper.supprimerRecherche(helper.getAllRecherches().first().id)
            assertEquals(19, helper.getAllRecherches().size)
        } finally { helper.close(); context.deleteDatabase(nom) }
    }
}
