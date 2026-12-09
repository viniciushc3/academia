package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.RoutineItem
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.ExercisePickerDialog
import com.viniciushc3.treino.ui.components.Screen
import kotlinx.coroutines.launch

@Composable
fun RoutineEditorScreen(nav: NavController, routineId: Long) {
    val repo = LocalContext.current.treinoApp.repo
    val scope = rememberCoroutineScope()
    val routine by remember { repo.routines.observe(routineId) }.collectAsState(initial = null)
    val items by remember { repo.routines.observeItems(routineId) }.collectAsState(initial = emptyList())
    val exercises by remember { repo.exercises.observeAll() }.collectAsState(initial = emptyList())
    val active by remember { repo.workouts.observeActive() }.collectAsState(initial = null)
    var picker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(routine) {
        if (name == null && routine != null) name = routine!!.name
    }

    Screen(
        title = "Editar ficha",
        onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir ficha") }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp).imePadding()) {
            item {
                OutlinedTextField(
                    value = name ?: "",
                    onValueChange = { v ->
                        name = v
                        routine?.let { r -> repo.launch { routines.update(r.copy(name = v)) } }
                    },
                    label = { Text("Nome da ficha") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
            }
            itemsIndexed(items, key = { _, it -> it.item.id }) { index, it ->
                RoutineItemCard(
                    item = it,
                    isFirst = index == 0,
                    isLast = index == items.lastIndex,
                    onChange = { updated -> repo.launch { routines.updateItem(updated) } },
                    onMove = { delta -> repo.launch { moveRoutineItem(routineId, it.item.id, delta) } },
                    onDelete = { repo.launch { routines.deleteItem(it.item) } },
                )
            }
            item {
                OutlinedButton(onClick = { picker = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Adicionar exercício")
                }
                Button(
                    onClick = {
                        scope.launch {
                            repo.startWorkout(routineId)
                            nav.navigate(Routes.WORKOUT) { popUpTo("home") }
                        }
                    },
                    enabled = items.isNotEmpty() && active == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Começar este treino")
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (picker) {
        ExercisePickerDialog(
            exercises = exercises,
            onDismiss = { picker = false },
            onPick = { e ->
                picker = false
                repo.launch { addExerciseToRoutine(routineId, e.id) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir ficha?") },
            text = { Text("Os treinos já feitos com ela continuam no histórico.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    routine?.let { r -> repo.launch { routines.delete(r) } }
                    nav.popBackStack()
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun RoutineItemCard(
    item: RoutineItem,
    isFirst: Boolean,
    isLast: Boolean,
    onChange: (com.viniciushc3.treino.data.RoutineExercise) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    var sets by remember(item.item.id) { mutableStateOf(item.item.targetSets.toString()) }
    var reps by remember(item.item.id) { mutableStateOf(item.item.targetReps) }
    var rest by remember(item.item.id) { mutableStateOf(item.item.restSeconds.toString()) }
    fun save() = onChange(
        item.item.copy(
            targetSets = sets.toIntOrNull()?.coerceIn(1, 20) ?: item.item.targetSets,
            targetReps = reps,
            restSeconds = rest.toIntOrNull() ?: item.item.restSeconds,
        )
    )
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.exercise.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(item.exercise.muscle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onMove(-1) }, enabled = !isFirst) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir") }
                IconButton(onClick = { onMove(1) }, enabled = !isLast) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Descer") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Remover") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 8.dp)) {
                OutlinedTextField(
                    value = sets,
                    onValueChange = { v ->
                        sets = v.filter { it.isDigit() }.take(2)
                        save()
                    },
                    label = { Text("Séries") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = reps,
                    onValueChange = { v ->
                        reps = v.take(7)
                        save()
                    },
                    label = { Text("Reps") },
                    placeholder = { Text("8-12") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = rest,
                    onValueChange = { v ->
                        rest = v.filter { it.isDigit() }.take(3)
                        save()
                    },
                    label = { Text("Descanso (s)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1.2f),
                )
            }
        }
    }
}
