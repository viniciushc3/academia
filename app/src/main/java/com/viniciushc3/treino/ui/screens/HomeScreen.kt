package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.ui.components.SectionTitle
import com.viniciushc3.treino.ui.components.StatRow
import com.viniciushc3.treino.util.formatClock
import com.viniciushc3.treino.util.formatKm
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.startMillis
import com.viniciushc3.treino.util.startOfWeek
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(nav: NavController) {
    val repo = LocalContext.current.treinoApp.repo
    val scope = rememberCoroutineScope()
    val active by remember { repo.workouts.observeActive() }.collectAsState(initial = null)
    val routines by remember { repo.routines.observeRoutines() }.collectAsState(initial = emptyList())
    val finished by remember { repo.workouts.observeFinished() }.collectAsState(initial = emptyList())
    val runs by remember { repo.runs.observeAll() }.collectAsState(initial = emptyList())
    var newRoutineDialog by remember { mutableStateOf(false) }

    val weekStart = LocalDate.now().startOfWeek().startMillis()
    val weekWorkouts = finished.filter { it.workout.startedAt >= weekStart }
    val weekRuns = runs.filter { it.startTime >= weekStart }

    fun start(routineId: Long?) {
        scope.launch {
            repo.startWorkout(routineId)
            nav.navigate(Routes.WORKOUT)
        }
    }

    Screen(
        title = "Treino",
        actions = {
            IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) { Icon(Icons.Filled.Settings, contentDescription = "Ajustes") }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item {
                SectionTitle("Esta semana")
                StatRow(
                    "Treinos" to weekWorkouts.size.toString(),
                    "Corridas" to weekRuns.size.toString(),
                    "Km" to formatKm(weekRuns.sumOf { it.distanceMeters }).removeSuffix(" km"),
                    "Volume (t)" to formatNumber(weekWorkouts.sumOf { it.volume } / 1000.0),
                )
            }
            item {
                Spacer(Modifier.padding(top = 16.dp))
                val w = active
                if (w != null) {
                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(w.id) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
                    Card(
                        onClick = { nav.navigate(Routes.WORKOUT) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Treino em andamento", style = MaterialTheme.typography.labelLarge)
                                Text(w.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                Text(formatClock((now - w.startedAt) / 1000), style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(onClick = { nav.navigate(Routes.WORKOUT) }) { Text("Continuar") }
                        }
                    }
                } else {
                    Button(onClick = { start(null) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Começar treino livre")
                    }
                }
            }
            item {
                SectionTitle("Minhas fichas") {
                    TextButton(onClick = { newRoutineDialog = true }) {
                        Icon(Icons.Filled.Add, null); Text("Nova ficha")
                    }
                }
                if (routines.isEmpty()) {
                    Text(
                        "Monte suas fichas (ex.: Treino A, B, C) com exercícios, séries e repetições. Depois é só tocar em Começar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(routines, key = { it.routine.id }) { r ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { nav.navigate(Routes.routine(r.routine.id)) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.routine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${r.exerciseCount} exercício" + if (r.exerciseCount == 1) "" else "s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { nav.navigate(Routes.routine(r.routine.id)) }) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
                        FilledTonalButton(onClick = { start(r.routine.id) }, enabled = active == null) { Text("Começar") }
                    }
                }
            }
            item { Spacer(Modifier.padding(bottom = 24.dp)) }
        }
    }

    if (newRoutineDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newRoutineDialog = false },
            title = { Text("Nova ficha") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome (ex.: Treino A - Peito e tríceps)") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    newRoutineDialog = false
                    scope.launch {
                        val id = repo.createRoutine(name)
                        nav.navigate(Routes.routine(id))
                    }
                }) { Text("Criar") }
            },
            dismissButton = { TextButton(onClick = { newRoutineDialog = false }) { Text("Cancelar") } },
        )
    }
}
