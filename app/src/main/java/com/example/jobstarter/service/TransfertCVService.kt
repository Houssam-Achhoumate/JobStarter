package com.example.jobstarter.service

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.jobstarter.R
import com.example.jobstarter.api.ClientTransfert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EtatTransfert(val candidatureId: Long, val pourcentage: Int, val message: String, val enCours: Boolean)

// Service de premier plan : envoie le CV d'une candidature au serveur avec une notification de progression.
class TransfertCVService : Service() {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val client = ClientTransfert()
    private var enCours = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Un service lancé avec startForegroundService() doit appeler startForeground() rapidement.
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL, "Transfert du CV", NotificationManager.IMPORTANCE_LOW))
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(0),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)

        val candidatureId = intent?.getLongExtra("candidatureId", -1) ?: -1
        val uri = intent?.getStringExtra("uri").orEmpty()
        val url = intent?.getStringExtra("url").orEmpty()
        if (enCours) return START_NOT_STICKY
        if (candidatureId <= 0 || uri.isBlank() || url.isBlank()) { stopSelf(startId); return START_NOT_STICKY }

        enCours = true
        scope.launch {
            try {
                mettreAJour(EtatTransfert(candidatureId, 0, "Transfert du CV en cours…", true))
                val octets = contentResolver.openInputStream(Uri.parse(uri))!!.use { it.readBytes() }
                client.envoyer(octets, url) { pourcentage ->
                    mettreAJour(EtatTransfert(candidatureId, pourcentage, "Transfert du CV en cours…", true))
                }
                mettreAJour(EtatTransfert(candidatureId, 100, "CV reçu par le serveur de démonstration.", false))
            } catch (_: Exception) {
                mettreAJour(EtatTransfert(candidatureId, 0, "Échec du transfert. Vérifiez que le serveur est lancé, puis réessayez.", false))
            } finally {
                enCours = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                // Arrête le Service seulement si aucune nouvelle demande n'est arrivée entre-temps.
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    private fun mettreAJour(etat: EtatTransfert) {
        _etat.value = etat
        if (etat.enCours) getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(etat.pourcentage))
    }

    private fun notification(pourcentage: Int): Notification =
        NotificationCompat.Builder(this, CANAL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Transfert du CV").setContentText("$pourcentage % transférés")
            .setProgress(100, pourcentage, false).setOngoing(true).setOnlyAlertOnce(true).build()

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    companion object {
        private const val CANAL = "transfert_cv"
        private const val NOTIFICATION_ID = 40000
        // L'écran observe cet état pour afficher la progression et le résultat.
        private val _etat = MutableStateFlow<EtatTransfert?>(null)
        val etat = _etat.asStateFlow()
    }
}
