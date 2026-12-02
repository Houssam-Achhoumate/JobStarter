package com.example.jobstarter

import com.example.jobstarter.api.*
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException

class JoobleApiTest {
    @Test fun rechercheMarocaineEtConversion() = runBlocking {
        val serveur = MockWebServer()
        serveur.start()
        try {
            serveur.enqueue(MockResponse().setBody("""{"totalCount":1,"jobs":[{"id":1234567890123,"title":"Stage Kotlin","company":"Exemple","location":"Rabat","snippet":"Développer une application","type":"Full-time","link":"https://ma.jooble.org/jdp/1"}]}"""))
            val resultat = ClientJooble.creer(serveur.url("/").toString()).rechercher("cle-test", RechercheJooble("Kotlin", "Rabat"))
            val requete = serveur.takeRequest()
            assertEquals("POST", requete.method)
            assertEquals("/api/cle-test", requete.path)
            assertTrue(requete.body.readUtf8().contains("Rabat"))
            val offre = resultat.jobs!!.first().enOffre("Informatique")!!
            assertEquals("jooble-ma:1234567890123", offre.id)
            assertEquals("Stage", offre.typeContrat)
            assertFalse(offre.demonstration)
        } finally { serveur.shutdown() }
    }

    @Test fun champsManquantsEtResultatVide() = runBlocking {
        val serveur = MockWebServer()
        serveur.start()
        try {
            serveur.enqueue(MockResponse().setBody("""{"totalCount":0,"jobs":[]}"""))
            assertTrue(ClientJooble.creer(serveur.url("/").toString()).rechercher("test", RechercheJooble("emploi", "Maroc")).jobs!!.isEmpty())
            val offre = OffreJooble(id = "7", title = "Développeur").enOffre("Tous")!!
            assertEquals("Entreprise non précisée", offre.entreprise)
            assertEquals("Non précisé", offre.typeContrat)
            assertNull(OffreJooble(title = "Sans identifiant").enOffre("Tous"))
        } finally { serveur.shutdown() }
    }

    @Test fun erreursAuthentificationEtQuota() = runBlocking {
        val serveur = MockWebServer()
        serveur.start()
        try {
            val api = ClientJooble.creer(serveur.url("/").toString())
            for (code in listOf(403, 429)) {
                serveur.enqueue(MockResponse().setResponseCode(code))
                try { api.rechercher("test", RechercheJooble("emploi", "Maroc")); fail("Une erreur HTTP était attendue") }
                catch (erreur: HttpException) { assertEquals(code, erreur.code()) }
            }
        } finally { serveur.shutdown() }
    }

    @Test fun filtresSansInventerDeContrat() {
        val stage = OffresDemonstration.offres.first()
        assertTrue(correspondType(stage, "Stage"))
        assertFalse(correspondType(stage, "Temps plein"))
        assertEquals("Non précisé", typeFrancais("", "Ingénieur"))
        assertEquals("CDI", typeFrancais("CDI", "Ingénieur"))
        assertEquals("fes", texteNormalise("Fès"))
    }

    @Test fun connexionIndisponible() = runBlocking {
        val serveur = MockWebServer()
        serveur.start()
        val api = ClientJooble.creer(serveur.url("/").toString())
        serveur.shutdown()
        try { api.rechercher("test", RechercheJooble("emploi", "Maroc")); fail("Une erreur réseau était attendue") }
        catch (_: java.io.IOException) { }
    }
}
