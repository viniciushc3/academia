package com.viniciushc3.treino.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.viniciushc3.treino.timer.RestTimer
import com.viniciushc3.treino.util.formatClock
import kotlinx.coroutines.delay

@Composable
fun RestTimerBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by RestTimer.state.collectAsState()
    val s = state ?: return
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s) {
        while (true) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }
    val remaining = s.remainingSec(now)
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer, tonalElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            LinearProgressIndicator(
                progress = { (remaining.toFloat() / s.totalSec).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Descanso", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
                Text(
                    formatClock(remaining.toLong()),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { RestTimer.add(context, -15) }) { Text("−15s") }
                TextButton(onClick = { RestTimer.add(context, 15) }) { Text("+15s") }
                FilledTonalButton(onClick = { RestTimer.stop(context) }) { Text("Pular") }
            }
        }
    }
}
