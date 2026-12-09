package com.example.jobstarter.database

import android.content.Context
import androidx.room.*
import com.example.jobstarter.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface JobStarterDao {
    @Query("SELECT * FROM Profil WHERE id = 1") fun observerProfil(): Flow<Profil?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun enregistrerProfil(profil: Profil)
    @Query("SELECT * FROM CV ORDER BY dateImportation DESC, id DESC") fun observerCV(): Flow<List<CV>>
    @Query("SELECT * FROM CV WHERE id = :id") suspend fun trouverCV(id: Long): CV?
    @Insert suspend fun insererCV(cv: CV): Long
    @Delete suspend fun supprimerCV(cv: CV)
    @Query("SELECT * FROM Favori ORDER BY domaine, titre") fun observerFavoris(): Flow<List<Favori>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun ajouterFavori(favori: Favori)
    @Query("DELETE FROM Favori WHERE offreId = :id") suspend fun supprimerFavori(id: String)
    @Query("UPDATE Favori SET domaine = :domaine WHERE offreId = :id") suspend fun classerFavori(id: String, domaine: String)
    @Query("SELECT * FROM Candidature ORDER BY dateEnvoi DESC, id DESC") fun observerCandidatures(): Flow<List<Candidature>>
    @Query("SELECT * FROM Candidature WHERE id = :id") suspend fun trouverCandidature(id: Long): Candidature?
    @Transaction
    @Query("SELECT * FROM Candidature WHERE id = :id")
    fun observerCandidatureAvecEntretiens(id: Long): Flow<CandidatureAvecEntretiens?>
    @Insert suspend fun insererCandidature(candidature: Candidature): Long
    @Query("UPDATE Candidature SET statut = :statut, commentaire = :commentaire WHERE id = :id")
    suspend fun modifierCandidature(id: Long, statut: String, commentaire: String)
    @Query("UPDATE Candidature SET etatTransfert = :etat, progressionTransfert = :progression, messageTransfert = :message WHERE id = :id")
    suspend fun modifierTransfert(id: Long, etat: String, progression: Int, message: String)
    @Query("UPDATE Candidature SET etatTransfert = 'INTERROMPU', messageTransfert = 'Transfert interrompu. Vous pouvez réessayer.' WHERE etatTransfert = 'EN_COURS'")
    suspend fun marquerTransfertsInterrompus()
    @Delete suspend fun supprimerCandidature(candidature: Candidature)
    @Query("SELECT * FROM Entretien ORDER BY dateHeure") fun observerEntretiens(): Flow<List<Entretien>>
    @Query("SELECT * FROM Entretien WHERE id = :id") suspend fun trouverEntretien(id: Long): Entretien?
    @Query("SELECT * FROM Entretien WHERE candidatureId = :id") suspend fun entretiensCandidature(id: Long): List<Entretien>
    @Query("SELECT * FROM Entretien WHERE dateHeure > :maintenant AND rappelEnvoye = 0")
    suspend fun entretiensARappeler(maintenant: Long): List<Entretien>
    @Insert suspend fun insererEntretien(entretien: Entretien): Long
    @Update suspend fun modifierEntretien(entretien: Entretien)
    @Delete suspend fun supprimerEntretien(entretien: Entretien)
    @Query("UPDATE Entretien SET rappelEnvoye = 1 WHERE id = :id") suspend fun marquerRappelEnvoye(id: Long)
}

@Database(entities = [Profil::class, CV::class, Favori::class, Candidature::class, Entretien::class], version = 1, exportSchema = true)
abstract class JobStarterDatabase : RoomDatabase() {
    abstract fun dao(): JobStarterDao

    companion object {
        @Volatile private var instance: JobStarterDatabase? = null

        fun obtenir(context: Context): JobStarterDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, JobStarterDatabase::class.java, "jobstarter.db")
                    .build().also { instance = it }
            }
        }
    }
}
