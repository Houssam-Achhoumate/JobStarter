package com.example.jobstarter

import android.app.Application
import com.example.jobstarter.database.DatabaseHelper
import com.example.jobstarter.database.JobStarterDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JobStarterApplication : Application() {
    val database by lazy { JobStarterDatabase.obtenir(this) }
    val historique by lazy { DatabaseHelper(this) }
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            for (fichier in cacheDir.listFiles().orEmpty()) {
                if (fichier.name.startsWith("transfert_cv_")) fichier.delete()
            }
            database.dao().marquerTransfertsInterrompus()
        }
    }
}
