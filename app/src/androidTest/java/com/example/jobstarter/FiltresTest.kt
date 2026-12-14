package com.example.jobstarter

import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jobstarter.api.ClientJooble
import com.example.jobstarter.model.RechercheRecente
import com.example.jobstarter.repository.OffreRepository
import com.example.jobstarter.viewmodel.OffresViewModel
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FiltresTest {
    @Test fun motCleVilleDomaineContratEtHistorique() {
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var vm: OffresViewModel
        instrumentation.runOnMainSync { vm = OffresViewModel(OffreRepository(ClientJooble.api, app.historique)); vm.changerMode(true) }
        fun rechercher(criteres: RechercheRecente) {
            instrumentation.runOnMainSync { vm.changerCriteres(criteres); vm.rechercher() }
            val limite = SystemClock.elapsedRealtime() + 10000
            var termine = false
            while (!termine && SystemClock.elapsedRealtime() < limite) {
                instrumentation.runOnMainSync { termine = vm.dejaRecherche.value && !vm.chargement.value }
                if (!termine) SystemClock.sleep(100)
            }
            assertTrue("La recherche doit se terminer", termine)
        }
        try {
            rechercher(RechercheRecente(ville = "rabat", domaine = "Informatique", typeContrat = "Temps plein"))
            assertEquals("Développeur Java débutant", vm.offres.value.single().titre)
            rechercher(RechercheRecente(motCle = "KOTLIN", ville = "casablanca", domaine = "Informatique", typeContrat = "Stage"))
            assertEquals("Stage développeur Android Kotlin", vm.offres.value.single().titre)
            rechercher(RechercheRecente(ville = "Rabat", domaine = "Industrie"))
            assertTrue(vm.offres.value.isEmpty())
            assertTrue(app.historique.getAllRecherches().any { it.motCle == "KOTLIN" && it.typeContrat == "Stage" })
        } finally { instrumentation.runOnMainSync { vm.viewModelScope.cancel() } }
    }
}
