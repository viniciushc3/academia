package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.viniciushc3.treino.ui.components.StatRow
import com.viniciushc3.treino.util.estimated1Rm
import com.viniciushc3.treino.util.formatDay
import com.viniciushc3.treino.util.formatDuration
import com.viniciushc3.treino.util.formatKg
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.formatTime

@Composable
fun WorkoutDetailScreen(nav: NavController, workoutId: Long) {
    val repo = LocalContext.current.treinoApp.repo
    val workout by remember { repo.workouts.observe(workoutId) }.collectAsState(initial = null)
    val sets by remember { repo.workouts.observeSets(workoutId) }.collectAsState(initial = emptyList())
    val exercises by remember { repo.exercises.observeAll() }.collectAsState(initial = emptyList())
    val exById = remember(exercises) { exercises.associateBy { it.id } }
    var confirmDelete by remember { mutableStateOf(false) }
    val w = workout

    Screen(
        title = w?.name ?: "Treino",
        onBack = { nav.popBackStack() },
        actions = { IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir") } },
    ) { padding ->
        if (w == null) return@Screen
        val done = sets.filter { it.done }
        val volume = done.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
        val groups = done.groupBy { it.exerciseOrder }.toSortedMap().values.toList()
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item {
                Text(
                    "${formatDay(w.startedAt)} · ${formatTime(w.startedAt)}–${w.endedAt?.let { formatTime(it) } ?: ""}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                StatRow(
                    "Duração" to formatDuration(((w.endedAt ?: w.startedAt) - w.startedAt) / 1000),
                    "Séries" to done.size.toString(),
                    "Volume" to "${formatNumber(volume, 0)} kg",
                )
                Spacer(Modifier.height(8.dp))
                if (w.avgHr != null || w.calories != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Icon(Icons.Filled.Watch, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(6.dp))
                        Text("Dados do relógio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    StatRow(
                        "FC média" to (w.avgHr?.let { "$it bpm" } ?: "–"),
                        "FC máx." to (w.maxHr?.let { "$it bpm" } ?: "–"),
                        "Calorias" to (w.calories?.let { "$it kcal" } ?: "–"),
                    )
                } else {
                    Text(
                        "Se você gravou um treino de força no relógio neste horário, a frequência cardíaca e as calorias aparecem aqui depois que o Mi Fitness sincronizar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            items(groups) { group ->
                val ex = exById[group.first().exerciseId]
                Card(
                    onClick = { ex?.let { nav.navigate(Routes.exercise(it.id)) } },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(ex?.name ?: "Exercício", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        group.forEach { s ->
                            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Text("${s.setIndex + 1}", Modifier.width(28.dp), fontWeight = FontWeight.SemiBold)
                                Text("${formatKg(s.weightKg)} kg × ${s.reps ?: "–"}", Modifier.weight(1f))
                                if (s.weightKg != null && s.reps != null && s.weightKg > 0) {
                                    Text(
                                        "1RM ≈ ${formatNumber(estimated1Rm(s.weightKg, s.reps), 0)} kg",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir treino?") },
            text = { Text("Este treino e suas séries serão apagados do histórico.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    w?.let { wk -> repo.launch { workouts.delete(wk) } }
                    nav.popBackStack()
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
