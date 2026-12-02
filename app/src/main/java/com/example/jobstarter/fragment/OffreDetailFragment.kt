package com.example.jobstarter.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.jobstarter.model.Offre
import com.example.jobstarter.ui.DetailOffreEcran
import com.example.jobstarter.ui.theme.JobStarterTheme
import com.example.jobstarter.viewmodel.FavorisViewModel

fun Offre.versArguments(): Bundle = Bundle().also {
    it.putString("id", id); it.putString("titre", titre); it.putString("entreprise", entreprise)
    it.putString("localisation", localisation); it.putString("description", description)
    it.putString("typeContrat", typeContrat); it.putString("domaine", domaine)
    it.putString("lien", lien); it.putBoolean("demonstration", demonstration)
}
fun Bundle.versOffre(): Offre = Offre(
    getString("id").orEmpty(), getString("titre").orEmpty(), getString("entreprise").orEmpty(),
    getString("localisation").orEmpty(), getString("description").orEmpty(), getString("typeContrat").orEmpty(),
    getString("domaine") ?: "Autre", getString("lien").orEmpty(), getBoolean("demonstration")
)

class OffreDetailFragment : Fragment() {
    private val favoris: FavorisViewModel by activityViewModels()
    var creerCandidature: (() -> Unit)? = null
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val offre = requireArguments().versOffre()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { JobStarterTheme { DetailOffreEcran(offre, favoris) { creerCandidature?.invoke() } } }
        }
    }
}
