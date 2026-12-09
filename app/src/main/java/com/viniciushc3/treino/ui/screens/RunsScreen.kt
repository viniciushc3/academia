package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.Run
import com.viniciushc3.treino.data.durationSec
import com.viniciushc3.treino.health.SyncStatus
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.BarChart
import com.viniciushc3.treino.ui.components.EmptyState
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.ui.components.SectionTitle
import com.viniciushc3.treino.ui.components.StatRow
import com.viniciushc3.treino.util.formatDuration
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.formatPace
import com.viniciushc3.treino.util.parseDecimal
import com.viniciushc3.treino.util.startMillis
import com.viniciushc3.treino.util.startOfWeek
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RunsScreen(nav: NavController) {
    val app = LocalContext.current.treinoApp
    val repo = app.repo
    val scope = rememberCoroutineScope()
    val runs by remember { repo.runs.observeAll() }.collectAsState(initial = emptyList())
    val status by app.health.status.collectAsState()
    val hasPermission by produceState(initialValue = true, status) { value = app.health.hasCorePermissions() }
    var manual by remember { mutableStateOf(false) }

    val thisWeek = LocalDate.now().startOfWeek()
    val weeks = (7 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }
    val kmPerWeek = weeks.map { ws ->
        val a = ws.startMillis(); val b = ws.plusWeeks(1).startMillis()
        runs.filter { it.startTime in a until b }.sumOf { it.distanceMeters } / 1000.0
    }
    val monthStart = LocalDate.now().withDayOfMonth(1).startMillis()
    val monthRuns = runs.filter { it.startTime >= monthStart }

    Screen(title = "Corridas") { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item {
                SectionTitle("Km por semana")
                BarChart(
                    values = kmPerWeek,
                    labels = weeks.map { "${it.dayOfMonth}/${it.monthValue}" },
                    valueLabel = { formatNumber(it, 1) },
                )
                Spacer(Modifier.height(12.dp))
                StatRow(
                    "Mês (km)" to formatNumber(monthRuns.sumOf { it.distanceMeters } / 1000.0, 1),
                    "Corridas" to monthRuns.size.toString(),
                    "Tempo" to formatDuration(monthRuns.sumOf { it.durationSec() }),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (hasPermission) scope.launch { app.health.sync() } else nav.navigate(Routes.SETTINGS)
                        },
                        enabled = status !is SyncStatus.Running,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Sync, null); Spacer(Modifier.width(6.dp))
                        Text(if (status is SyncStatus.Running) "Buscando…" else "Importar do relógio")
                    }
                    OutlinedButton(onClick = { manual = true }) { Icon(Icons.Filled.Add, null); Text("Manual") }
                }
                when (val s = status) {
                    is SyncStatus.Done -> Text(
                        "Última busca: ${s.result.newRuns} corrida(s) nova(s), ${s.result.matchedWorkouts} treino(s) de academia com dados do relógio.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    is SyncStatus.Failed -> Text("Erro ao ler o Health Connect: ${s.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
                    else -> if (!hasPermission) Text(
                        "Conecte o Health Connect em Ajustes para importar as corridas do Redmi Watch.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                SectionTitle("Todas as corridas")
            }
            if (runs.isEmpty()) item { EmptyState("Nenhuma corrida ainda", "Importe do relógio ou lance uma corrida manualmente.") }
            items(runs, key = { it.id }) { r ->
                ActivityCard(Activity.Running(r)) { nav.navigate(Routes.run(r.id)) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (manual) ManualRunDialog(onDismiss = { manual = false }) { run ->
        manual = false
        repo.launch { this.runs.insert(run) }
    }
}

private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** "45" -> 45 min; "45:30" -> 45min30s; "1:05:00" -> 1h05 */
private fun parseDurationSec(text: String): Long? {
    val parts = text.trim().split(":").map { it.toLongOrNull() ?: return null }
    return when (parts.size) {
        1 -> parts[0] * 60
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> null
    }?.takeIf { it > 0 }
}

@Composable
private fun ManualRunDialog(onDismiss: () -> Unit, onSave: (Run) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now().format(dateFmt)) }
    var time by remember { mutableStateOf(LocalTime.now().withSecond(0).withNano(0).toString().take(5)) }
    var km by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var treadmill by remember { mutableStateOf(false) }
    val dist = parseDecimal(km)
    val dur = parseDurationSec(duration)
    val parsedDate = runCatching { LocalDate.parse(date, dateFmt) }.getOrNull()
    val parsedTime = runCatching { LocalTime.parse(time) }.getOrNull()
    val valid = dist != null && dist > 0 && dur != null && parsedDate != null && parsedTime != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lançar corrida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text("Data") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(time, { time = it }, label = { Text("Hora") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    km, { km = it }, label = { Text("Distância (km)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    duration, { duration = it }, label = { Text("Tempo (min ou h:mm:ss)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                if (dist != null && dur != null) Text("Ritmo: ${formatPace(dist * 1000, dur)}", style = MaterialTheme.typography.bodySmall)
                Row {
                    androidx.compose.material3.Checkbox(checked = treadmill, onCheckedChange = { treadmill = it })
                    Text("Na esteira", modifier = Modifier.padding(top = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val start = parsedDate!!.atTime(parsedTime!!).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                onSave(
                    Run(
                        title = if (treadmill) "Corrida na esteira" else "Corrida",
                        startTime = start,
                        endTime = start + dur!! * 1000,
                        distanceMeters = dist!! * 1000,
                        source = Run.SOURCE_MANUAL,
                    )
                )
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

