package com.example.jobstarter.viewmodel

import android.app.Application
import android.net.Uri
import android.content.Intent
import android.provider.OpenableColumns
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfilViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = (application as JobStarterApplication).database.dao()
    val profil = dao.observerProfil().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val cvs = dao.observerCV().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var message by mutableStateOf<String?>(null)
        private set
    var importEnCours by mutableStateOf(false)
        private set
    fun effacerMessage() { message = null }

    fun enregistrer(profil: Profil) {
        if (profil.nom.isBlank() || profil.prenom.isBlank()) { message = "Indiquez votre nom et votre prénom."; return }
        if (profil.email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(profil.email).matches()) {
            message = "L'adresse e-mail n'est pas valide."; return
        }
        viewModelScope.launch {
            try { dao.enregistrerProfil(profil); message = "Profil enregistré." }
            catch (_: Exception) { message = "Impossible d'enregistrer le profil." }
        }
    }

    fun importerCV(uri: Uri) {
        if (importEnCours) return
        importEnCours = true
        viewModelScope.launch {
            try {
                val cv = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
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
                message = "Nouvelle version du CV importée. Les anciennes versions sont conservées."
            } catch (erreur: IllegalArgumentException) { message = erreur.message ?: "Document non valide." }
            catch (_: Exception) { message = "Document inaccessible ou autorisation non conservable. Choisissez un autre PDF." }
            finally { importEnCours = false }
        }
    }
}
