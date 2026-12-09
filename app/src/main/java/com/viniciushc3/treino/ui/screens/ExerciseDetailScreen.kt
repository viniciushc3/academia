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
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.components.BarChart
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.ui.components.SectionTitle
import com.viniciushc3.treino.ui.components.StatRow
import com.viniciushc3.treino.util.estimated1Rm
import com.viniciushc3.treino.util.formatDay
import com.viniciushc3.treino.util.formatKg
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.toLocalDate
import kotlinx.coroutines.flow.map

@Composable
fun ExerciseDetailScreen(nav: NavController, exerciseId: Long) {
    val repo = LocalContext.current.treinoApp.repo
    val exercise by remember { repo.exercises.observeAll().map { l -> l.firstOrNull { it.id == exerciseId } } }.collectAsState(initial = null)
    val history by remember { repo.workouts.observeHistory(exerciseId) }.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val e = exercise

    Screen(
        title = e?.name ?: "Exercício",
        onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = { editing = true }) { Icon(Icons.Filled.Edit, contentDescription = "Editar") }
            if (e?.custom == true) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir") }
        },
    ) { padding ->
        if (e == null) return@Screen
        val sessions = history.groupBy { it.set.workoutId }.values.toList() // mais recente primeiro
        val valid = history.filter { it.set.weightKg != null && it.set.reps != null }
        val maxWeight = valid.maxOfOrNull { it.set.weightKg!! }
        val best1Rm = valid.maxOfOrNull { estimated1Rm(it.set.weightKg!!, it.set.reps!!) }
        val maxReps = history.maxOfOrNull { it.set.reps ?: 0 }
        val chartSessions = sessions.take(8).reversed()
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item {
                Text("${e.muscle} · ${e.equipment}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (e.instructions.isNotBlank()) {
                    Text(e.instructions, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
                Text("Descanso padrão: ${e.restSeconds}s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                SectionTitle("Recordes")
                StatRow(
                    "Maior carga" to (maxWeight?.let { "${formatKg(it)} kg" } ?: "–"),
                    "1RM estimado" to (best1Rm?.let { "${formatNumber(it, 0)} kg" } ?: "–"),
                    "Mais reps" to (maxReps?.takeIf { it > 0 }?.toString() ?: "–"),
                )
                if (chartSessions.size >= 2) {
                    SectionTitle("Maior carga por treino")
                    BarChart(
                        values = chartSessions.map { s -> s.maxOf { it.set.weightKg ?: 0.0 } },
                        labels = chartSessions.map { s -> s.first().startedAt.toLocalDate().let { "${it.dayOfMonth}/${it.monthValue}" } },
                        valueLabel = { formatKg(it) },
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                SectionTitle("Histórico")
                if (sessions.isEmpty()) Text("Ainda não há séries registradas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(sessions.take(30)) { rows ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(formatDay(rows.first().startedAt), fontWeight = FontWeight.SemiBold)
                        rows.forEach { r ->
                            Row(Modifier.padding(top = 2.dp)) {
                                Text("${r.set.setIndex + 1}", Modifier.width(24.dp))
                                Text("${formatKg(r.set.weightKg)} kg × ${r.set.reps ?: "–"}")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (editing && e != null) {
        ExerciseFormDialog(e, onDismiss = { editing = false }) { updated ->
            editing = false
            repo.launch { exercises.update(updated) }
        }
    }
    if (confirmDelete && e != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir exercício?") },
            text = { Text("As séries dele nos treinos antigos e nas fichas também serão apagadas.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    repo.launch { exercises.delete(e) }
                    nav.popBackStack()
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
