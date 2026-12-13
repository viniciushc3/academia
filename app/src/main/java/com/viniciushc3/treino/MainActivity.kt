package com.viniciushc3.treino

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.viniciushc3.treino.timer.RestTimerService
import com.viniciushc3.treino.ui.AppNav
import com.viniciushc3.treino.ui.TreinoTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RestTimerService.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            TreinoTheme { AppNav() }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = treinoApp
        // Busca treinos novos do relógio ao abrir o app (no máximo a cada 5 minutos)
        if (System.currentTimeMillis() - app.health.lastSyncAt > 5 * 60_000) {
            app.appScope.launch { app.health.sync() }
        }
        // Reenvia os sensores ao Home Assistant (eles somem quando o HA reinicia)
        app.homeAssistant.refresh()
    }
}
