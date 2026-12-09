package com.example.jobstarter.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity
data class Profil(
    @PrimaryKey val id: Int = 1,
    val nom: String = "",
    val prenom: String = "",
    val email: String = "",
    val telephone: String = "",
    val ville: String = "",
    val competences: String = "",
    val diplomes: String = "",
    val formations: String = ""
)

@Entity
data class CV(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nomFichier: String,
    val uri: String,
    val dateImportation: Long = System.currentTimeMillis()
)

// Une offre distante reste en mémoire, sauf si elle est enregistrée ou suivie.
data class Offre(
    val id: String,
    val titre: String,
    val entreprise: String,
    val localisation: String,
    val description: String,
    val typeContrat: String,
    val domaine: String = "Autre",
    val lien: String = "",
    val demonstration: Boolean = false
)

@Entity
data class Favori(
    @PrimaryKey val offreId: String,
    val titre: String,
    val entreprise: String,
    val localisation: String,
    val description: String,
    val typeContrat: String,
    val domaine: String,
    val lien: String,
    val demonstration: Boolean
) {
    fun enOffre() = Offre(offreId, titre, entreprise, localisation, description, typeContrat, domaine, lien, demonstration)
}

fun Offre.enFavori(domaineChoisi: String) = Favori(
    id, titre, entreprise, localisation, description, typeContrat, domaineChoisi, lien, demonstration
)

enum class StatutCandidature(val libelle: String) {
    ENVOYEE("Envoyée"), EN_ATTENTE("En attente"), ENTRETIEN("Entretien"), ACCEPTEE("Acceptée"), REFUSEE("Refusée")
}

@Entity(
    foreignKeys = [ForeignKey(entity = CV::class, parentColumns = ["id"], childColumns = ["cvId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("cvId")]
)
data class Candidature(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val offreId: String,
    val titre: String,
    val entreprise: String,
    val localisation: String,
    val description: String,
    val lien: String,
    val demonstration: Boolean,
    val cvId: Long,
    val dateEnvoi: Long,
    val statut: String = StatutCandidature.ENVOYEE.name,
    val commentaire: String = "",
    val etatTransfert: String = "NON_DEMANDE",
    val progressionTransfert: Int = 0,
    val messageTransfert: String = ""
)

@Entity(
    foreignKeys = [ForeignKey(entity = Candidature::class, parentColumns = ["id"], childColumns = ["candidatureId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("candidatureId")]
)
data class Entretien(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val candidatureId: Long,
    val dateHeure: Long,
    val lieu: String,
    val notes: String = "",
    val rappelEnvoye: Boolean = false
)

// Résultat de lecture (pas une table) : une candidature avec tous ses entretiens.
data class CandidatureAvecEntretiens(
    @Embedded val candidature: Candidature,
    @Relation(parentColumn = "id", entityColumn = "candidatureId")
    val entretiens: List<Entretien>
)

data class RechercheRecente(
    val id: Long = 0,
    val motCle: String = "",
    val ville: String = "",
    val domaine: String = "Tous",
    val typeContrat: String = "Tous",
    val dateRecherche: Long = System.currentTimeMillis()
)

val DOMAINES = listOf("Tous", "Informatique", "Industrie", "Commerce", "Finance", "Ressources humaines", "Autre")
val TYPES_CONTRAT = listOf("Tous", "Stage", "Temps plein", "Temps partiel", "Contrat")
