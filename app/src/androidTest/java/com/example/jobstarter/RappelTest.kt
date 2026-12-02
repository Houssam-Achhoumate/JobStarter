package com.example.jobstarter

import android.Manifest
import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jobstarter.model.*
import com.example.jobstarter.receiver.Rappels
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 33)
class RappelTest {
    private fun commande(texte: String) {
        val resultat = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(texte)
        FileInputStream(resultat.fileDescriptor).use { it.readBytes() }
        resultat.close()
    }
    private fun attendre(condition: () -> Boolean): Boolean {
        val limite = SystemClock.elapsedRealtime() + 20000
        while (SystemClock.elapsedRealtime() < limite) {
            if (condition()) return true
            SystemClock.sleep(200)
        }
        return false
    }
    @Test fun alarmeReelleNotificationRefusEtReactivation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val dao = app.database.dao()
        val manager = app.getSystemService(NotificationManager::class.java)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        commande("appops set ${app.packageName} SCHEDULE_EXACT_ALARM allow")
        commande("appops set ${app.packageName} POST_NOTIFICATION allow")
        val cvId = dao.insererCV(CV(nomFichier = "rappel-fictif.pdf", uri = "content://test/rappel"))
        val candidatureId = dao.insererCandidature(Candidature(offreId = "demo:rappel", titre = "Entretien fictif", entreprise = "Entreprise fictive", localisation = "Rabat", description = "Test", lien = "", demonstration = true, cvId = cvId, dateEnvoi = System.currentTimeMillis()))
        val entretien = Entretien(candidatureId = candidatureId, dateHeure = System.currentTimeMillis() + 600000, lieu = "Salle fictive")
        val id = dao.insererEntretien(entretien)
        try {
            Rappels.programmer(app, entretien.copy(id = id))
            assertTrue("Une véritable alarme doit produire une notification", attendre { manager.activeNotifications.any { it.id == id.toInt() } })
            assertTrue(dao.trouverEntretien(id)!!.rappelEnvoye)
            Rappels.annuler(app, id)
            dao.modifierEntretien(entretien.copy(id = id, rappelEnvoye = false))
            commande("appops set ${app.packageName} POST_NOTIFICATION ignore")
            assertFalse(Rappels.notificationsAutorisees(app))
            Rappels.programmer(app, entretien.copy(id = id))
            SystemClock.sleep(3000)
            assertFalse(manager.activeNotifications.any { it.id == id.toInt() })
            assertFalse(dao.trouverEntretien(id)!!.rappelEnvoye)
            commande("appops set ${app.packageName} POST_NOTIFICATION allow")
            Rappels.reprogrammer(app)
            assertTrue(attendre { manager.activeNotifications.any { it.id == id.toInt() } })
        } finally {
            commande("appops set ${app.packageName} POST_NOTIFICATION allow")
            Rappels.annuler(app, id)
            dao.supprimerCandidature(dao.trouverCandidature(candidatureId)!!)
            dao.supprimerCV(dao.trouverCV(cvId)!!)
        }
    }
}
