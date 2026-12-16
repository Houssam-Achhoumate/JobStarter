package com.example.jobstarter.api

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException

// Envoie les octets du PDF au serveur en indiquant la progression (0 à 100).
class ClientTransfert {
    private val client = OkHttpClient()

    fun envoyer(octets: ByteArray, url: String, progression: (Int) -> Unit) {
        val corps = object : RequestBody() {
            override fun contentType() = "application/pdf".toMediaType()
            override fun contentLength() = octets.size.toLong()
            override fun writeTo(sink: BufferedSink) {
                var envoye = 0
                var dernierPourcentage = -1
                while (envoye < octets.size) {
                    val taillePaquet = minOf(16 * 1024, octets.size - envoye)
                    sink.write(octets, envoye, taillePaquet)
                    envoye += taillePaquet
                    val pourcentage = (envoye * 100L / octets.size).toInt()
                    if (pourcentage != dernierPourcentage) { progression(pourcentage); dernierPourcentage = pourcentage }
                }
            }
        }
        val requete = Request.Builder().url(url).post(corps).build()
        client.newCall(requete).execute().use { reponse ->
            if (!reponse.isSuccessful) throw IOException("Le serveur a refusé le PDF (HTTP ${reponse.code}).")
        }
    }
}
