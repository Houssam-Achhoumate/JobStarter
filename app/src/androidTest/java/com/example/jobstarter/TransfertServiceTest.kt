package com.example.jobstarter

import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jobstarter.model.*
import com.example.jobstarter.service.TransfertCVService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TransfertServiceTest {
    private fun attendre(condition: () -> Boolean): Boolean {
        val limite = SystemClock.elapsedRealtime() + 65000
        while (SystemClock.elapsedRealtime() < limite) {
            if (condition()) return true
            SystemClock.sleep(100)
        }
        return false
    }

    @Test fun serviceReelAvecServeurPythonPuisServeurIndisponible() = runBlocking {
        assumeTrue("Le serveur Python local doit être lancé explicitement pour ce test.", InstrumentationRegistry.getArguments().getString("serveurCVDisponible") == "true")
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val dao = app.database.dao()
        val fichier = File(app.cacheDir, "cv_fictif_service.pdf")
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawText("CV FICTIF - JOBSTARTER", 40f, 70f, Paint().apply { textSize = 18f })
        page.canvas.drawText("Document de test sans information personnelle.", 40f, 105f, Paint().apply { textSize = 12f })
        pdf.finishPage(page)
        fichier.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        val empreinte = java.security.MessageDigest.getInstance("SHA-256").digest(fichier.readBytes()).joinToString("") { "%02x".format(it) }
        val preuve = File(app.externalMediaDirs.first(), "additional_test_output/transfert-sha256.txt")
        preuve.parentFile!!.mkdirs()
        preuve.writeText(empreinte)
        val cvId = dao.insererCV(CV(nomFichier = fichier.name, uri = Uri.fromFile(fichier).toString()))
        val id = dao.insererCandidature(Candidature(offreId = "demo:service", titre = "Offre fictive", entreprise = "Entreprise fictive", localisation = "Rabat", description = "Test", lien = "", demonstration = true, cvId = cvId, dateEnvoi = System.currentTimeMillis(), statut = StatutCandidature.EN_ATTENTE.name))
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity {
                    ContextCompat.startForegroundService(it, Intent(it, TransfertCVService::class.java).putExtra("candidatureId", id).putExtra("url", BuildConfig.CV_UPLOAD_URL))
                }
                assertTrue("Le vrai Service doit recevoir la confirmation du serveur Python", attendre { runBlocking { dao.trouverCandidature(id)?.etatTransfert == "REUSSI" } })
                assertEquals(100, dao.trouverCandidature(id)!!.progressionTransfert)
                assertEquals(StatutCandidature.EN_ATTENTE.name, dao.trouverCandidature(id)!!.statut)
                assertTrue(attendre { TransfertCVService.progression.value == null })
                scenario.onActivity {
                    ContextCompat.startForegroundService(it, Intent(it, TransfertCVService::class.java).putExtra("candidatureId", id).putExtra("url", "http://127.0.0.1:1/cv"))
                }
                assertTrue("Un serveur indisponible doit être signalé sans planter l'application", attendre { runBlocking { dao.trouverCandidature(id)?.etatTransfert == "ECHEC" } })
                assertTrue(attendre { TransfertCVService.progression.value == null })
            }
        } finally {
            dao.trouverCandidature(id)?.let { dao.supprimerCandidature(it) }
            dao.trouverCV(cvId)?.let { dao.supprimerCV(it) }
            fichier.delete()
        }
    }
}
