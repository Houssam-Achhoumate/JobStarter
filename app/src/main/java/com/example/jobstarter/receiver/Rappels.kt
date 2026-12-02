package com.example.jobstarter.receiver

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.jobstarter.JobStarterApplication
import com.example.jobstarter.MainActivity
import com.example.jobstarter.R
import com.example.jobstarter.model.Entretien
import kotlinx.coroutines.launch

object Rappels {
    const val CANAL = "entretiens"
    const val DELAI = 60 * 60 * 1000L

    fun notificationsAutorisees(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun alarmesExactesAutorisees(context: Context): Boolean {
        val alarmes = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || alarmes.canScheduleExactAlarms()
    }

    private fun intention(context: Context, id: Long): PendingIntent {
        val intent = Intent(context, RappelReceiver::class.java)
        intent.data = Uri.parse("jobstarter://rappel/$id")
        intent.putExtra("entretienId", id)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun programmer(context: Context, entretien: Entretien) {
        annuler(context, entretien.id)
        val maintenant = System.currentTimeMillis()
        if (entretien.rappelEnvoye || entretien.dateHeure <= maintenant) return
        val alarmes = context.getSystemService(AlarmManager::class.java)
        val declenchement = maxOf(maintenant + 1000, entretien.dateHeure - DELAI)
        val action = intention(context, entretien.id)
        try {
            if (alarmesExactesAutorisees(context)) alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, declenchement, action)
            else alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, declenchement, action)
        } catch (_: SecurityException) { alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, declenchement, action) }
    }

    fun annuler(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(intention(context, id))
        NotificationManagerCompat.from(context).cancel(id.toInt())
    }

    suspend fun reprogrammer(context: Context) {
        val app = context.applicationContext as JobStarterApplication
        for (entretien in app.database.dao().entretiensARappeler(System.currentTimeMillis())) programmer(context, entretien)
    }
}

class RappelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val resultat = goAsync()
        val app = context.applicationContext as JobStarterApplication
        app.applicationScope.launch {
            try {
                val dao = app.database.dao()
                val entretien = dao.trouverEntretien(intent.getLongExtra("entretienId", -1)) ?: return@launch
                if (entretien.rappelEnvoye || entretien.dateHeure <= System.currentTimeMillis() || !Rappels.notificationsAutorisees(context)) return@launch
                val candidature = dao.trouverCandidature(entretien.candidatureId) ?: return@launch
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(NotificationChannel(Rappels.CANAL, "Rappels d'entretiens", NotificationManager.IMPORTANCE_HIGH))
                val ouvrir = Intent(context, MainActivity::class.java).putExtra("candidatureId", candidature.id)
                    .setData(Uri.parse("jobstarter://candidature/${candidature.id}"))
                val action = PendingIntent.getActivity(context, 0, ouvrir, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification = NotificationCompat.Builder(context, Rappels.CANAL)
                    .setSmallIcon(R.drawable.ic_notification).setContentTitle("Entretien à venir")
                    .setContentText("${candidature.titre} — ${entretien.lieu}")
                    .setContentIntent(action).setAutoCancel(true).build()
                if (Rappels.notificationsAutorisees(context)) {
                    manager.notify(entretien.id.toInt(), notification)
                    dao.marquerRappelEnvoye(entretien.id)
                }
            } finally { resultat.finish() }
        }
    }
}

class ReplanificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val resultat = goAsync()
        val app = context.applicationContext as JobStarterApplication
        app.applicationScope.launch {
            try { Rappels.reprogrammer(context) }
            finally { resultat.finish() }
        }
    }
}
