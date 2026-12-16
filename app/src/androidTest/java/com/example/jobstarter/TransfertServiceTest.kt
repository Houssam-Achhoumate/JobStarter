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
import com.example.jobstarter.service.TransfertCVService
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

    @Test fun serviceReelAvecServeurPythonPuisServeurIndisponible() {
        assumeTrue("Le serveur Python local doit être lancé explicitement pour ce test.", InstrumentationRegistry.getArguments().getString("serveurCVDisponible") == "true")
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val fichier = File(app.cacheDir, "cv_fictif_service.pdf")
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawText("CV FICTIF - JOBSTARTER", 40f, 70f, Paint().apply { textSize = 18f })
        pdf.finishPage(page)
        fichier.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        val uri = Uri.fromFile(fichier).toString()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity {
                    ContextCompat.startForegroundService(it, Intent(it, TransfertCVService::class.java)
                        .putExtra("candidatureId", 9001L).putExtra("uri", uri).putExtra("url", BuildConfig.CV_UPLOAD_URL))
                }
                assertTrue("Le vrai Service doit recevoir la réponse du serveur Python", attendre {
                    TransfertCVService.etat.value.let { it != null && !it.enCours && it.candidatureId == 9001L }
                })
                assertEquals(100, TransfertCVService.etat.value!!.pourcentage)
                assertTrue(TransfertCVService.etat.value!!.message.startsWith("CV reçu"))
                scenario.onActivity {
                    ContextCompat.startForegroundService(it, Intent(it, TransfertCVService::class.java)
                        .putExtra("candidatureId", 9002L).putExtra("uri", uri).putExtra("url", "http://127.0.0.1:1/cv"))
                }
                assertTrue("Un serveur indisponible doit être signalé sans planter l'application", attendre {
                    TransfertCVService.etat.value.let { it != null && !it.enCours && it.candidatureId == 9002L }
                })
                assertTrue(TransfertCVService.etat.value!!.message.startsWith("Échec"))
            }
        } finally { fichier.delete() }
    }
}
