package com.example.jobstarter

import android.content.Intent
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.jobstarter.api.ClientJooble
import com.example.jobstarter.receiver.Rappels
import com.example.jobstarter.repository.*
import com.example.jobstarter.ui.JobStarterNavigation
import com.example.jobstarter.ui.theme.JobStarterTheme
import com.example.jobstarter.viewmodel.*
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    override fun attachBaseContext(base: Context) {
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(java.util.Locale.FRENCH)
        super.attachBaseContext(base.createConfigurationContext(configuration))
    }
    // Injection manuelle : chaque ViewModel reçoit son Repository par la Factory.
    private val factory by lazy {
        val app = application as JobStarterApplication
        val dao = app.database.dao()
        viewModelFactory {
            initializer { ProfilViewModel(ProfilRepository(dao, app)) }
            initializer { OffresViewModel(OffreRepository(ClientJooble.api, app.historique)) }
            initializer { FavorisViewModel(FavoriRepository(dao)) }
            initializer { CandidaturesViewModel(CandidatureRepository(dao, app)) }
        }
    }
    private val profil: ProfilViewModel by viewModels { factory }
    private val offres: OffresViewModel by viewModels { factory }
    private val favoris: FavorisViewModel by viewModels { factory }
    private val candidatures: CandidaturesViewModel by viewModels { factory }
    private var candidatureDemandee by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lireDemande(intent)
        setContent {
            JobStarterTheme {
                JobStarterNavigation(profil, offres, favoris, candidatures, candidatureDemandee) { candidatureDemandee = null }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lireDemande(intent)
    }
    private fun lireDemande(intent: Intent) {
        if (intent.hasExtra("candidatureId")) {
            candidatureDemandee = intent.getLongExtra("candidatureId", -1).takeIf { it > 0 }
            intent.removeExtra("candidatureId")
        }
    }
    override fun onResume() {
        super.onResume()
        (application as JobStarterApplication).applicationScope.launch { Rappels.reprogrammer(this@MainActivity) }
    }
}
