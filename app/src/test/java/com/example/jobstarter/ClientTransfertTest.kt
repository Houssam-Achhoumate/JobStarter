package com.example.jobstarter

import com.example.jobstarter.api.ClientTransfert
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class ClientTransfertTest {
    @Test fun octetsPDFEtProgressionTransmis() {
        val serveur = MockWebServer()
        serveur.start()
        try {
            val contenu = "%PDF-1.4\n" + "Donnees fictives\n".repeat(5000)
            serveur.enqueue(MockResponse().setResponseCode(201))
            val progressions = mutableListOf<Int>()
            ClientTransfert().envoyer(contenu.toByteArray(), serveur.url("/cv").toString()) { progressions.add(it) }
            val requete = serveur.takeRequest()
            assertEquals("application/pdf", requete.getHeader("Content-Type"))
            assertEquals(contenu.length.toString(), requete.getHeader("Content-Length"))
            assertEquals(contenu, requete.body.readUtf8())
            assertTrue(progressions.size > 1)
            assertEquals(100, progressions.last())
            assertEquals(progressions.sorted(), progressions)
        } finally { serveur.shutdown() }
    }

    @Test fun erreurServeurSignalee() {
        val serveur = MockWebServer()
        serveur.start()
        try {
            serveur.enqueue(MockResponse().setResponseCode(500))
            try { ClientTransfert().envoyer("%PDF-1.4\nFictif".toByteArray(), serveur.url("/cv").toString()) { }; fail("Le transfert ne doit pas être déclaré réussi") }
            catch (_: IOException) { }
        } finally { serveur.shutdown() }
    }
}
