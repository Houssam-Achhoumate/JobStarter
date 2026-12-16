package com.example.jobstarter

import android.content.ContentValues
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.provider.MediaStore
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.jobstarter.fragment.OffreDetailFragment
import com.example.jobstarter.receiver.Rappels
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class ParcoursTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = ApplicationProvider.getApplicationContext<JobStarterApplication>()
    private var document: android.net.Uri? = null

    @Before fun preparer() = runBlocking {
        for (e in app.database.dao().observerEntretiens().first()) Rappels.annuler(app, e.id)
        app.database.clearAllTables()
    }
    @After fun nettoyer() = runBlocking<Unit> {
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot(java.io.File(app.getExternalFilesDir(null), "verification-ecran.png"))
        val sortie = java.io.File(app.externalMediaDirs.first(), "additional_test_output/verification-ecran.png")
        sortie.parentFile!!.mkdirs()
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot(sortie)
        if (InstrumentationRegistry.getArguments().getString("conserverDonnees") == "true") return@runBlocking
        for (e in app.database.dao().observerEntretiens().first()) Rappels.annuler(app, e.id)
        app.database.clearAllTables()
        document?.let { app.contentResolver.delete(it, null, null) }
        Unit
    }
    private fun cliquer(texte: String) {
        if (compose.onAllNodesWithText("Fermer").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Fermer").performClick()
        compose.onNodeWithText(texte).performScrollTo().performClick()
        compose.waitForIdle()
    }
    private fun attendre(texte: String) {
        compose.waitUntil(10000) { compose.onAllNodesWithText(texte).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun creerPDF(): String {
        val nom = "CV_FICTIF_JobStarter_${System.currentTimeMillis()}.pdf"
        val valeurs = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, nom)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/")
        }
        document = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valeurs)!!
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawText("CV FICTIF - TEST JOBSTARTER", 40f, 70f, Paint().apply { textSize = 18f })
        pdf.finishPage(page)
        app.contentResolver.openOutputStream(document!!)!!.use { pdf.writeTo(it) }
        pdf.close()
        return nom
    }

    @Test fun parcoursCompletAvecImportSAFEtFragment() {
        compose.onNodeWithText("Profil").performClick()
        compose.onNodeWithText("Nom").performTextInput("Test")
        compose.onNodeWithText("Prénom").performTextInput("Etudiant")
        cliquer("Enregistrer le profil")
        compose.waitUntil(5000) { runBlocking { app.database.dao().observerProfil().first()?.nom == "Test" } }
        cliquer("Gérer mes CV")
        val fichier = creerPDF()
        cliquer("Importer un PDF")
        val appareil = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        var element = appareil.wait(Until.findObject(By.text(fichier)), 10000)
        if (element == null) {
            val racines = appareil.findObject(By.desc(java.util.regex.Pattern.compile("(?i).*(show roots|afficher les racines|open navigation).*")))
            racines?.click()
            appareil.wait(Until.findObject(By.text(java.util.regex.Pattern.compile("(?i)(Downloads|Téléchargements)"))), 3000)?.click()
            element = appareil.wait(Until.findObject(By.text(fichier)), 10000)
        }
        assertNotNull("Le PDF fictif doit être visible dans le sélecteur Android", element)
        element!!.click()
        attendre(fichier)
        val cv = runBlocking { app.database.dao().observerCV().first().single() }
        assertTrue(app.contentResolver.persistedUriPermissions.any { it.uri.toString() == cv.uri && it.isReadPermission })
        compose.onNodeWithText("Offres").performClick()
        cliquer("Rechercher")
        // Fonctionne avec les offres de démonstration comme avec l'API réelle : on ouvre la première offre.
        compose.waitUntil(30000) { compose.onAllNodes(carteOffre).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(carteOffre).onFirst().performScrollTo().performClick()
        attendre("Description")
        compose.runOnIdle { assertTrue(compose.activity.supportFragmentManager.fragments.any { it is OffreDetailFragment }) }
        cliquer("Ajouter aux favoris")
        attendre("Retirer des favoris")
        cliquer("Enregistrer une candidature")
        cliquer("Enregistrer le suivi local")
        attendre("Enregistrer les modifications")
        cliquer("Envoyée")
        compose.onNodeWithText("Entretien").performClick()
        cliquer("Enregistrer les modifications")
        cliquer("Programmer un entretien")
        compose.onNodeWithText("Lieu ou lien de visioconférence").performTextInput("Rabat - entretien fictif")
        cliquer("Enregistrer l'entretien")
        attendre("Entretiens associés")
        compose.onNodeWithText("Candidatures").performClick()
        cliquer("Calendrier des entretiens")
        attendre("Rabat - entretien fictif")
        compose.onNodeWithText("Accueil").performClick()
        attendre("Bonjour Etudiant")
        appareil.takeScreenshot(java.io.File(app.getExternalFilesDir(null), "verification-accueil.png"))
        assertEquals(1, runBlocking { app.database.dao().observerFavoris().first().size })
        assertEquals(StatutEntretien, runBlocking { app.database.dao().observerCandidatures().first().single().statut })
        compose.activityRule.scenario.recreate()
        attendre("Bonjour Etudiant")
        app.contentResolver.openInputStream(android.net.Uri.parse(cv.uri))!!.use { assertEquals('%'.code, it.read()) }
        compose.onNodeWithText("Offres").performClick()
        cliquer("Mes offres favorites")
        compose.onAllNodes(carteOffre).onFirst().performScrollTo().performClick()
        attendre("Retirer des favoris")
        compose.activityRule.scenario.recreate()
        attendre("Retirer des favoris")
        cliquer("Retirer des favoris")
        attendre("Ajouter aux favoris")
        assertTrue(runBlocking { app.database.dao().observerFavoris().first().isEmpty() })
    }

    // Une carte d'offre est cliquable et affiche « ville · type de contrat ».
    private val carteOffre = hasClickAction() and hasText(" · ", substring = true)

    companion object { private const val StatutEntretien = "ENTRETIEN" }
}
