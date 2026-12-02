package com.example.jobstarter

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jobstarter.receiver.Rappels
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class PersistanceProcessusTest {
    @Test fun donneesEtAccesPDFConservesApresArretDuProcessus() = runBlocking {
        assumeTrue("Ce contrôle se lance après le parcours conservant ses données et un arrêt du processus.", InstrumentationRegistry.getArguments().getString("verifierPersistance") == "true")
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val dao = app.database.dao()
        val cvs = dao.observerCV().first()
        try {
            assertEquals("Etudiant", dao.observerProfil().first()!!.prenom)
            assertTrue(cvs.isNotEmpty())
            val cv = cvs.first { it.nomFichier.startsWith("CV_FICTIF_JobStarter") }
            assertTrue(app.contentResolver.persistedUriPermissions.any { it.uri.toString() == cv.uri && it.isReadPermission })
            app.contentResolver.openInputStream(Uri.parse(cv.uri))!!.use {
                val debut = ByteArray(5)
                java.io.DataInputStream(it).readFully(debut)
                assertEquals("%PDF-", debut.toString(Charsets.US_ASCII))
            }
            assertTrue(dao.observerCandidatures().first().isNotEmpty())
            assertTrue(dao.observerEntretiens().first().isNotEmpty())
        } finally {
            for (e in dao.observerEntretiens().first()) Rappels.annuler(app, e.id)
            app.database.clearAllTables()
            for (cv in cvs) {
                try { app.contentResolver.releasePersistableUriPermission(Uri.parse(cv.uri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                catch (_: SecurityException) { }
            }
            app.contentResolver.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?", arrayOf("CV_FICTIF_JobStarter%"))
        }
    }
}
