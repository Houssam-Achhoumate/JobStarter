package com.example.jobstarter

import android.app.Application
import com.example.jobstarter.database.DatabaseHelper
import com.example.jobstarter.database.JobStarterDatabase

class JobStarterApplication : Application() {
    val database by lazy { JobStarterDatabase.obtenir(this) }
    val historique by lazy { DatabaseHelper(this) }
}
