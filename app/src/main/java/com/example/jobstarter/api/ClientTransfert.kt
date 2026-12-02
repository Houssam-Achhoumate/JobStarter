package com.example.jobstarter.api

import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okio.BufferedSink
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class ClientTransfert {
    private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS).retryOnConnectionFailure(false).build()
    @Volatile private var appel: Call? = null

    fun envoyer(fichier: File, url: String, progression: (Int) -> Unit) {
        val corps = object : RequestBody() {
            override fun contentType() = "application/pdf".toMediaType()
            override fun contentLength() = fichier.length()
            override fun writeTo(sink: BufferedSink) {
                val tampon = ByteArray(16 * 1024)
                var total = 0L
                var derniereProgression = -1
                fichier.inputStream().use { entree ->
                    var nombre = entree.read(tampon)
                    while (nombre != -1) {
                        sink.write(tampon, 0, nombre)
                        total += nombre
                        val pourcentage = (total * 100 / fichier.length()).toInt()
                        if (pourcentage != derniereProgression) { progression(pourcentage); derniereProgression = pourcentage }
                        nombre = entree.read(tampon)
                    }
                }
            }
        }
        val requete = Request.Builder().url(url).post(corps).build()
        val transfert = client.newCall(requete)
        appel = transfert
        try {
            transfert.execute().use { reponse ->
                if (!reponse.isSuccessful) throw IOException("Le serveur a refusé le PDF (HTTP ${reponse.code}).")
                val recu = Gson().fromJson(reponse.body?.string().orEmpty(), RecuCV::class.java)
                if (recu == null || !recu.recu || recu.taille != fichier.length()) throw IOException("La réception du PDF n'a pas été confirmée.")
            }
        } finally { appel = null }
    }

    fun annuler() { appel?.cancel() }
    private data class RecuCV(val recu: Boolean = false, val taille: Long = 0)
}
