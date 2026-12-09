package com.viniciushc3.treino.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RestState(val endAt: Long, val totalSec: Int) {
    fun remainingSec(now: Long = System.currentTimeMillis()): Int = ((endAt - now + 999) / 1000).toInt().coerceAtLeast(0)
}

/** Estado global do cronômetro de descanso. O serviço em primeiro plano garante o aviso com a tela bloqueada. */
object RestTimer {
    private val _state = MutableStateFlow<RestState?>(null)
    val state: StateFlow<RestState?> = _state.asStateFlow()

    fun start(context: Context, seconds: Int) {
        _state.value = RestState(System.currentTimeMillis() + seconds * 1000L, seconds)
        kick(context)
    }

    fun add(context: Context, deltaSec: Int) {
        val s = _state.value ?: return
        val newEnd = (s.endAt + deltaSec * 1000L).coerceAtLeast(System.currentTimeMillis())
        _state.value = s.copy(endAt = newEnd, totalSec = (s.totalSec + deltaSec).coerceAtLeast(1))
        kick(context)
    }

    fun stop(context: Context) {
        if (_state.value == null) return
        _state.value = null
        kick(context)
    }

    internal fun clear() {
        _state.value = null
    }

    private fun kick(context: Context) {
        val intent = Intent(context, RestTimerService::class.java)
        try {
            if (_state.value != null) ContextCompat.startForegroundService(context, intent)
            else context.startService(intent)
        } catch (_: Exception) {
            // App em segundo plano sem permissão de iniciar serviço: o cronômetro na tela continua funcionando.
        }
    }
}
