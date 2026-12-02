package com.example.jobstarter.service

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.MainActivity
import com.example.jobstarter.R
import com.example.jobstarter.api.ClientTransfert
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

data class ProgressionTransfert(val candidatureId: Long, val pourcentage: Int)

class TransfertCVService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = ClientTransfert()
    private var travail: Job? = null
    private val dao get() = (application as JobStarterApplication).database.dao()

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL, "Transfert du CV", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(texte: String, pourcentage: Int): Notification {
        val ouvrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CANAL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Transfert du CV · serveur de démonstration").setContentText(texte)
            .setContentIntent(ouvrir).setOngoing(true).setOnlyAlertOnce(true)
            .setProgress(100, maxOf(0, pourcentage), pourcentage < 0).build()
    }

    private fun afficherProgression(id: Long, pourcentage: Int) {
        _progression.value = ProgressionTransfert(id, pourcentage)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification("$pourcentage % transférés", pourcentage))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra("candidatureId", -1) ?: -1
        val url = intent?.getStringExtra("url").orEmpty()
        if (id <= 0 || url.isBlank()) { stopSelf(); return START_NOT_STICKY }
        if (travail?.isActive == true) return START_NOT_STICKY
        _progression.value = ProgressionTransfert(id, 0)
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification("Préparation du PDF…", -1),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)
        travail = scope.launch {
            var copie: File? = null
            try {
                val candidature = dao.trouverCandidature(id) ?: throw IllegalArgumentException("Candidature introuvable.")
                val cv = dao.trouverCV(candidature.cvId) ?: throw IllegalArgumentException("CV introuvable.")
                dao.modifierTransfert(id, "EN_COURS", 0, "Préparation du document.")
                val fichier = File.createTempFile("transfert_cv_", ".pdf", cacheDir)
                copie = fichier
                // La copie temporaire permet de connaître la taille avant le transfert HTTP.
                val entree = contentResolver.openInputStream(Uri.parse(cv.uri)) ?: throw IOException("Document inaccessible.")
                entree.use { source ->
                    fichier.outputStream().use { sortie ->
                        val tampon = ByteArray(16 * 1024)
                        var taille = 0L
                        var nombre = source.read(tampon)
                        while (nombre != -1) {
                            ensureActive()
                            taille += nombre
                            require(taille <= TAILLE_MAX) { "Le PDF dépasse la limite de 20 Mo du serveur de démonstration." }
                            sortie.write(tampon, 0, nombre)
                            nombre = source.read(tampon)
                        }
                    }
                }
                require(fichier.length() >= 5) { "Le document est vide ou incomplet." }
                client.envoyer(fichier, url) { afficherProgression(id, it) }
                dao.modifierTransfert(id, "REUSSI", 100, "PDF reçu par le serveur de démonstration. Aucun envoi à une entreprise.")
            } catch (_: CancellationException) {
                withContext(NonCancellable) { dao.modifierTransfert(id, "INTERROMPU", _progression.value?.pourcentage ?: 0, "Transfert interrompu. Vous pouvez réessayer.") }
            } catch (erreur: IllegalArgumentException) {
                dao.modifierTransfert(id, "ECHEC", 0, erreur.message ?: "Configuration du transfert non valide.")
            } catch (_: Exception) {
                dao.modifierTransfert(id, "ECHEC", _progression.value?.pourcentage ?: 0, "Transfert impossible. Vérifiez le serveur local, la connexion et l'accès au PDF, puis réessayez.")
            } finally {
                copie?.delete()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onTimeout(startId: Int, fgsType: Int) { client.annuler(); stopSelf() }
    override fun onDestroy() { client.annuler(); scope.cancel(); _progression.value = null; super.onDestroy() }

    companion object {
        private const val CANAL = "transfert_cv"
        private const val NOTIFICATION_ID = 40000
        const val TAILLE_MAX = 20 * 1024 * 1024L
        private val _progression = MutableStateFlow<ProgressionTransfert?>(null)
        val progression = _progression.asStateFlow()
    }
}
