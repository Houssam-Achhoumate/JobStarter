package com.example.jobstarter.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobstarter.model.*
import com.example.jobstarter.repository.ProfilRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfilViewModel(private val repo: ProfilRepository) : ViewModel() {
    val profil = repo.profil.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val cvs = repo.cvs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _importEnCours = MutableStateFlow(false)
    val importEnCours = _importEnCours.asStateFlow()

    fun effacerMessage() { _message.value = null }

    fun enregistrer(profil: Profil) {
        if (profil.nom.isBlank() || profil.prenom.isBlank()) { _message.value = "Indiquez votre nom et votre prénom."; return }
        if (profil.email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(profil.email).matches()) {
            _message.value = "L'adresse e-mail n'est pas valide."; return
        }
        viewModelScope.launch {
            try { repo.enregistrerProfil(profil); _message.value = "Profil enregistré." }
            catch (_: Exception) { _message.value = "Impossible d'enregistrer le profil." }
        }
    }

    fun importerCV(uri: Uri) {
        if (_importEnCours.value) return
        _importEnCours.value = true
        viewModelScope.launch {
            try {
                repo.importerCV(uri)
                _message.value = "Nouvelle version du CV importée."
            } catch (erreur: IllegalArgumentException) { _message.value = erreur.message ?: "Document non valide." }
            catch (_: Exception) { _message.value = "Document inaccessible ou autorisation non conservable. Choisissez un autre PDF." }
            finally { _importEnCours.value = false }
        }
    }
}
