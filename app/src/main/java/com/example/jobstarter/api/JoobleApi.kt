package com.example.jobstarter.api

import com.example.jobstarter.model.Offre
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import java.text.Normalizer
import java.util.concurrent.TimeUnit

data class RechercheJooble(val keywords: String, val location: String, val page: Int = 1, val ResultOnPage: Int = 20)
data class ReponseJooble(val totalCount: Int = 0, val jobs: List<OffreJooble>? = null)
data class OffreJooble(
    val id: String? = null, val title: String? = null, val company: String? = null,
    val location: String? = null, val snippet: String? = null, val type: String? = null, val link: String? = null
)

interface JoobleApi {
    @POST("api/{cle}") suspend fun rechercher(@Path("cle") cle: String, @Body recherche: RechercheJooble): ReponseJooble
}

object ClientJooble {
    fun creer(baseUrl: String = "https://ma.jooble.org/"): JoobleApi {
        val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
        return Retrofit.Builder().baseUrl(baseUrl).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build().create(JoobleApi::class.java)
    }
    val api: JoobleApi by lazy { creer() }
}

fun texteNormalise(texte: String): String {
    return Normalizer.normalize(texte, Normalizer.Form.NFD).replace("\\p{M}".toRegex(), "").lowercase().trim()
}

fun typeFrancais(type: String, titre: String): String {
    val valeur = texteNormalise(type)
    val nom = texteNormalise(titre)
    if (Regex("\\b(stage|stagiaire|intern|internship)\\b").containsMatchIn("$valeur $nom")) return "Stage"
    return when (valeur) {
        "full-time", "full time", "temps plein" -> "Temps plein"
        "part-time", "part time", "temps partiel" -> "Temps partiel"
        "contract", "contractor", "contrat" -> "Contrat"
        "" -> "Non précisé"
        else -> type
    }
}

fun OffreJooble.enOffre(domaine: String): Offre? {
    if (id.isNullOrBlank() || title.isNullOrBlank()) return null
    return Offre("jooble-ma:$id", title, company.orEmpty().ifBlank { "Entreprise non précisée" },
        location.orEmpty().ifBlank { "Lieu non précisé" }, snippet.orEmpty().ifBlank { "Description non fournie." },
        typeFrancais(type.orEmpty(), title), if (domaine == "Tous") "Autre" else domaine, link.orEmpty())
}

fun correspondType(offre: Offre, type: String): Boolean {
    if (type == "Tous") return true
    if (type == "Contrat") return texteNormalise(offre.typeContrat) in listOf("contrat", "cdi", "cdd", "freelance", "interim", "temporary")
    return offre.typeContrat == type
}

object OffresDemonstration {
    val offres = listOf(
        Offre("demo:1", "Stage développeur Android Kotlin", "Atlas Numérique (fictif)", "Casablanca", "Offre fictive : participer à une application Android en Kotlin, travailler avec une équipe et découvrir les tests. Stage de 4 à 6 mois.", "Stage", "Informatique", demonstration = true),
        Offre("demo:2", "Développeur Java débutant", "Rabat Logiciels (fictif)", "Rabat", "Offre fictive : développement Java et Spring Boot, bases de données relationnelles et maintenance d'applications.", "Temps plein", "Informatique", demonstration = true),
        Offre("demo:3", "Stage ingénieur méthodes", "Industrie Tanger (fictif)", "Tanger", "Offre fictive : analyse des processus industriels, amélioration continue et suivi des indicateurs.", "Stage", "Industrie", demonstration = true),
        Offre("demo:4", "Assistant commercial", "Commerce Agadir (fictif)", "Agadir", "Offre fictive : suivi des clients et préparation des propositions commerciales.", "Contrat", "Commerce", demonstration = true),
        Offre("demo:5", "Stage analyste financier", "Finance Marrakech (fictif)", "Marrakech", "Offre fictive : analyse financière et préparation de tableaux de bord.", "Stage", "Finance", demonstration = true),
        Offre("demo:6", "Assistant ressources humaines", "Talents Fès (fictif)", "Fès", "Offre fictive : suivi administratif et accompagnement des collaborateurs.", "Temps partiel", "Ressources humaines", demonstration = true)
    )
}
