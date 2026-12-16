package com.example.jobstarter.receiver

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.jobstarter.MainActivity
import com.example.jobstarter.R
import com.example.jobstarter.model.Entretien

// Programme une alarme Android une heure avant chaque entretien.
object Rappels {
    private const val UNE_HEURE = 60 * 60 * 1000L

    fun notificationsAutorisees(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    // Le même numéro (id de l'entretien) permet de retrouver l'alarme pour la remplacer ou l'annuler.
    private fun intention(context: Context, id: Long, titre: String = "", lieu: String = ""): PendingIntent {
        val intent = Intent(context, RappelReceiver::class.java)
            .putExtra("id", id).putExtra("titre", titre).putExtra("lieu", lieu)
        return PendingIntent.getBroadcast(context, id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun programmer(context: Context, entretien: Entretien, titre: String) {
        annuler(context, entretien.id)
        val maintenant = System.currentTimeMillis()
        if (entretien.dateHeure <= maintenant) return
        // Une heure avant, ou tout de suite si l'entretien commence dans moins d'une heure.
        val declenchement = maxOf(maintenant + 1000, entretien.dateHeure - UNE_HEURE)
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, declenchement, intention(context, entretien.id, titre, entretien.lieu))
    }

    fun annuler(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(intention(context, id))
        context.getSystemService(NotificationManager::class.java).cancel(id.toInt())
    }
}

// Reçoit l'alarme et affiche la notification de rappel.
class RappelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Rappels.notificationsAutorisees(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CANAL, "Rappels d'entretiens", NotificationManager.IMPORTANCE_HIGH))
        val ouvrir = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("Entretien dans moins d'une heure")
            .setContentText("${intent.getStringExtra("titre")} — ${intent.getStringExtra("lieu")}")
            .setContentIntent(ouvrir).setAutoCancel(true).build()
        manager.notify(intent.getLongExtra("id", 0).toInt(), notification)
    }

    companion object { const val CANAL = "entretiens" }
}
