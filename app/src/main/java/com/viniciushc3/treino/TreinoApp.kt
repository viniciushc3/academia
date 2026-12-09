package com.viniciushc3.treino

import android.app.Application
import android.content.Context
import com.viniciushc3.treino.data.AppDatabase
import com.viniciushc3.treino.data.Repo
import com.viniciushc3.treino.health.HealthConnectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TreinoApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var db: AppDatabase
        private set
    lateinit var repo: Repo
        private set
    lateinit var health: HealthConnectManager
        private set

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.build(this)
        repo = Repo(this, db, appScope)
        health = HealthConnectManager(this, db)
        appScope.launch { db.seedIfEmpty() }
    }
}

val Context.treinoApp: TreinoApp get() = applicationContext as TreinoApp
