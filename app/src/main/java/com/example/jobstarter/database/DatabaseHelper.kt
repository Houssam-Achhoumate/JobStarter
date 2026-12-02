package com.example.jobstarter.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.jobstarter.model.RechercheRecente

class DatabaseHelper(context: Context, nom: String = "recherches.db") : SQLiteOpenHelper(context, nom, null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE RechercheRecente (id INTEGER PRIMARY KEY AUTOINCREMENT, motCle TEXT NOT NULL, ville TEXT NOT NULL, domaine TEXT NOT NULL, typeContrat TEXT NOT NULL, dateRecherche INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Ajouter ici les migrations si la structure évolue, sans effacer l'historique.
    }

    @Synchronized fun insererRecherche(recherche: RechercheRecente) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("RechercheRecente", "motCle = ? AND ville = ? AND domaine = ? AND typeContrat = ?",
                arrayOf(recherche.motCle, recherche.ville, recherche.domaine, recherche.typeContrat))
            val valeurs = ContentValues()
            valeurs.put("motCle", recherche.motCle)
            valeurs.put("ville", recherche.ville)
            valeurs.put("domaine", recherche.domaine)
            valeurs.put("typeContrat", recherche.typeContrat)
            valeurs.put("dateRecherche", recherche.dateRecherche)
            db.insertOrThrow("RechercheRecente", null, valeurs)
            db.execSQL("DELETE FROM RechercheRecente WHERE id NOT IN (SELECT id FROM RechercheRecente ORDER BY dateRecherche DESC, id DESC LIMIT 20)")
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun getAllRecherches(): List<RechercheRecente> {
        val recherches = mutableListOf<RechercheRecente>()
        val cursor = readableDatabase.query("RechercheRecente", null, null, null, null, null, "dateRecherche DESC, id DESC")
        cursor.use {
            while (it.moveToNext()) {
                recherches.add(RechercheRecente(
                    it.getLong(it.getColumnIndexOrThrow("id")),
                    it.getString(it.getColumnIndexOrThrow("motCle")),
                    it.getString(it.getColumnIndexOrThrow("ville")),
                    it.getString(it.getColumnIndexOrThrow("domaine")),
                    it.getString(it.getColumnIndexOrThrow("typeContrat")),
                    it.getLong(it.getColumnIndexOrThrow("dateRecherche"))
                ))
            }
        }
        return recherches
    }

    @Synchronized fun supprimerRecherche(id: Long) {
        writableDatabase.delete("RechercheRecente", "id = ?", arrayOf(id.toString()))
    }
}
