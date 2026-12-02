package com.example.jobstarter

import com.example.jobstarter.api.ClientTransfert
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.IOException

class ClientTransfertTest {
    @Test fun octetsPDFEtProgressionTransmis() {
        val fichier = File.createTempFile("cv_fictif", ".pdf")
        val serveur = MockWebServer()
        serveur.start()
        try {
            val contenu = "%PDF-1.4\n" + "Donnees fictives\n".repeat(5000)
            fichier.writeText(contenu)
            serveur.enqueue(MockResponse().setResponseCode(201).setBody("""{"recu":true,"taille":${fichier.length()}}"""))
            val progressions = mutableListOf<Int>()
            ClientTransfert().envoyer(fichier, serveur.url("/cv").toString()) { progressions.add(it) }
            val requete = serveur.takeRequest()
            assertEquals("application/pdf", requete.getHeader("Content-Type"))
            assertEquals(fichier.length().toString(), requete.getHeader("Content-Length"))
            assertEquals(contenu, requete.body.readUtf8())
            assertTrue(progressions.size > 1)
            assertEquals(100, progressions.last())
            assertEquals(progressions.sorted(), progressions)
        } finally { serveur.shutdown(); fichier.delete() }
    }

    @Test fun receptionNonConfirmeeEtErreurServeur() {
        val fichier = File.createTempFile("cv_fictif", ".pdf")
        fichier.writeText("%PDF-1.4\nFictif")
        val serveur = MockWebServer()
        serveur.start()
        try {
            for (reponse in listOf(MockResponse().setResponseCode(500), MockResponse().setBody("""{"recu":true,"taille":0}"""))) {
                serveur.enqueue(reponse)
                try { ClientTransfert().envoyer(fichier, serveur.url("/cv").toString()) { }; fail("Le transfert ne doit pas être déclaré réussi") }
                catch (_: IOException) { }
            }
        } finally { serveur.shutdown(); fichier.delete() }
    }
}
