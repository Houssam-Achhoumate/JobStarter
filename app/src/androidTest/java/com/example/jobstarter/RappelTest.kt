package com.example.jobstarter

import android.Manifest
import android.app.NotificationManager
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.jobstarter.model.*
import com.example.jobstarter.receiver.Rappels
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 33)
class RappelTest {
    private fun attendre(condition: () -> Boolean): Boolean {
        val limite = SystemClock.elapsedRealtime() + 30000
        while (SystemClock.elapsedRealtime() < limite) {
            if (condition()) return true
            SystemClock.sleep(200)
        }
        return false
    }

    @Test fun alarmeReelleAfficheNotification() {
        val app = ApplicationProvider.getApplicationContext<JobStarterApplication>()
        val manager = app.getSystemService(NotificationManager::class.java)
        val refus = InstrumentationRegistry.getArguments().getString("notificationsRefusees") == "true"
        if (!refus) InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        // Entretien dans 10 minutes : le rappel « une heure avant » se déclenche tout de suite.
        val entretien = Entretien(id = 987654, candidatureId = 1, dateHeure = System.currentTimeMillis() + 600000, lieu = "Salle fictive")
        try {
            Rappels.programmer(app, entretien, "Entretien fictif")
            if (refus) {
                assertFalse(Rappels.notificationsAutorisees(app))
                SystemClock.sleep(5000)
                assertFalse(manager.activeNotifications.any { it.id == entretien.id.toInt() })
            } else {
                assertTrue("Une véritable alarme doit produire une notification", attendre { manager.activeNotifications.any { it.id == entretien.id.toInt() } })
            }
        } finally { Rappels.annuler(app, entretien.id) }
    }
}
