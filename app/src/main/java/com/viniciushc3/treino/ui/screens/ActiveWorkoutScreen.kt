package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.Exercise
import com.viniciushc3.treino.data.Workout
import com.viniciushc3.treino.data.WorkoutSet
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.ExercisePickerDialog
import com.viniciushc3.treino.ui.components.RestTimerBar
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.util.formatClock
import com.viniciushc3.treino.util.formatKg
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.parseDecimal
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private class Loaded<T>(val value: T)

@Composable
fun ActiveWorkoutScreen(nav: NavController) {
    val repo = LocalContext.current.treinoApp.repo
    val activeState by remember { repo.workouts.observeActive().map { Loaded(it) } }.collectAsState(initial = null)
    val loaded = activeState ?: return
    val workout = loaded.value
    if (workout == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    ActiveWorkoutContent(nav, workout)
}

@Composable
private fun ActiveWorkoutContent(nav: NavController, workout: Workout) {
    val repo = LocalContext.current.treinoApp.repo
    val scope = rememberCoroutineScope()
    val sets by remember(workout.id) { repo.workouts.observeSets(workout.id) }.collectAsState(initial = emptyList())
    val exercises by remember { repo.exercises.observeAll() }.collectAsState(initial = emptyList())
    val exById = remember(exercises) { exercises.associateBy { it.id } }
    val groups = remember(sets) { sets.groupBy { it.exerciseOrder }.toSortedMap().values.toList() }
    val exerciseIds = remember(groups) { groups.map { it.first().exerciseId }.toSet() }
    val previous by produceState(initialValue = emptyMap<Long, List<WorkoutSet>>(), workout.id, exerciseIds) {
        value = repo.previousByExercise(workout.id, exerciseIds)
    }
    val targets by produceState(initialValue = emptyMap<Long, Int?>(), workout.routineId) {
        value = repo.targetRepsFor(workout.routineId)
    }
    var picker by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }

    val doneSets = sets.filter { it.done }
    val volume = doneSets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }

    Screen(
        title = workout.name,
        onBack = { nav.popBackStack() },
        actions = {
            Button(onClick = { confirmFinish = true }, modifier = Modifier.padding(end = 8.dp)) { Text("Finalizar") }
        },
        bottomBar = { Box(Modifier.navigationBarsPadding()) { RestTimerBar() } },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 12.dp).imePadding()) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Duração ${formatClock((now - workout.startedAt) / 1000)}", style = MaterialTheme.typography.bodyMedium)
                    Text("${doneSets.size} séries · ${formatNumber(volume, 0)} kg", style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(groups, key = { it.first().exerciseOrder }) { group ->
                val first = group.first()
                ExerciseCard(
                    exercise = exById[first.exerciseId],
                    sets = group,
                    previous = previous[first.exerciseId].orEmpty(),
                    targetReps = targets[first.exerciseId],
                    onAddSet = { repo.launch { addSet(workout.id, first.exerciseOrder) } },
                    onRemoveSet = {
                        val last = group.lastOrNull { !it.done } ?: group.last()
                        if (group.size > 1) repo.launch { deleteSet(last) }
                    },
                    onRemoveExercise = { repo.launch { workouts.deleteExerciseFromWorkout(workout.id, first.exerciseOrder) } },
                    onRestChange = { sec -> repo.launch { setRestForExercise(workout.id, first.exerciseOrder, sec) } },
                )
            }
            item {
                OutlinedButton(onClick = { picker = true }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Adicionar exercício")
                }
                TextButton(onClick = { confirmDiscard = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("Descartar treino", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }

    if (picker) {
        ExercisePickerDialog(
            exercises = exercises,
            onDismiss = { picker = false },
            onPick = { e -> picker = false; repo.launch { addExerciseToWorkout(workout.id, e.id) } },
        )
    }
    if (confirmFinish) {
        val none = doneSets.isEmpty()
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finalizar treino?") },
            text = {
                Text(
                    if (none) "Nenhuma série foi marcada como feita. O treino será salvo vazio."
                    else "Séries não marcadas como feitas serão descartadas."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmFinish = false
                    scope.launch {
                        repo.finishWorkout(workout.id)
                        nav.navigate(Routes.workoutDetail(workout.id)) { popUpTo("home") }
                    }
                }) { Text("Finalizar") }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Continuar treinando") } },
        )
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Descartar treino?") },
            text = { Text("Tudo o que foi registrado neste treino será apagado.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    scope.launch { repo.discardWorkout(workout.id) }
                }) { Text("Descartar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise?,
    sets: List<WorkoutSet>,
    previous: List<WorkoutSet>,
    targetReps: Int?,
    onAddSet: () -> Unit,
    onRemoveSet: () -> Unit,
    onRemoveExercise: () -> Unit,
    onRestChange: (Int) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var restDialog by remember { mutableStateOf(false) }
    val rest = sets.first().restSeconds
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(exercise?.name ?: "Exercício", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    if (exercise != null) {
                        Text(exercise.muscle + " · " + exercise.equipment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = { restDialog = true }) {
                    Icon(Icons.Filled.Timer, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    Text(if (rest > 0) formatClock(rest.toLong()) else "Off")
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Opções") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Remover exercício") },
                            leadingIcon = { Icon(Icons.Filled.Delete, null) },
                            onClick = { menu = false; onRemoveExercise() },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(end = 8.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                HeaderCell("Série", Modifier.width(36.dp))
                HeaderCell("Anterior", Modifier.weight(1.3f))
                HeaderCell("kg", Modifier.weight(1f))
                HeaderCell("Reps", Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
            sets.forEachIndexed { i, set ->
                val prev = previous.getOrNull(set.setIndex)
                val earlier = sets.take(i).lastOrNull { it.weightKg != null }
                SetRow(
                    set = set,
                    previous = prev,
                    suggestedWeight = prev?.weightKg ?: earlier?.weightKg,
                    suggestedReps = prev?.reps ?: targetReps ?: earlier?.reps,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = onRemoveSet, enabled = sets.size > 1) { Icon(Icons.Filled.Remove, null); Text("Série") }
                TextButton(onClick = onAddSet) { Icon(Icons.Filled.Add, null); Text("Série") }
            }
        }
    }
    if (restDialog) {
        var text by remember { mutableStateOf(rest.toString()) }
        AlertDialog(
            onDismissRequest = { restDialog = false },
            title = { Text("Descanso entre séries") },
            text = {
                Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.filter(Char::isDigit).take(3) },
                        label = { Text("Segundos (0 desliga)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 8.dp)) {
                        listOf(60, 90, 120, 180).forEach { s -> TextButton(onClick = { text = s.toString() }) { Text(formatClock(s.toLong())) } }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { restDialog = false; onRestChange(text.toIntOrNull() ?: rest) }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { restDialog = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
}

@Composable
private fun SetRow(set: WorkoutSet, previous: WorkoutSet?, suggestedWeight: Double?, suggestedReps: Int?) {
    val repo = LocalContext.current.treinoApp.repo
    var kg by remember(set.id) { mutableStateOf(set.weightKg?.let { formatKg(it) } ?: "") }
    var reps by remember(set.id) { mutableStateOf(set.reps?.toString() ?: "") }
    // Quando o app preenche os valores sugeridos ao marcar a série, atualiza os campos
    LaunchedEffect(set.weightKg) { if (parseDecimal(kg) != set.weightKg) kg = set.weightKg?.let { formatKg(it) } ?: "" }
    LaunchedEffect(set.reps) { if (reps.toIntOrNull() != set.reps) reps = set.reps?.toString() ?: "" }

    val rowColor = if (set.done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else androidx.compose.ui.graphics.Color.Transparent
    Row(
        Modifier
            .fillMaxWidth()
            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
            .background(rowColor, RoundedCornerShape(8.dp))
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${set.setIndex + 1}", Modifier.width(36.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
        Text(
            previous?.let { "${formatKg(it.weightKg)} × ${it.reps ?: "–"}" } ?: "–",
            Modifier.weight(1.3f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CompactField(
            value = kg,
            placeholder = suggestedWeight?.let { formatKg(it) } ?: "kg",
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
            onValueChange = { v ->
                kg = v.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
                repo.launch { workouts.updateSet(set.copy(weightKg = parseDecimal(kg), reps = reps.toIntOrNull())) }
            },
        )
        CompactField(
            value = reps,
            placeholder = suggestedReps?.toString() ?: "reps",
            keyboardType = KeyboardType.Number,
            modifier = Modifier.weight(1f),
            onValueChange = { v ->
                reps = v.filter(Char::isDigit).take(3)
                repo.launch { workouts.updateSet(set.copy(weightKg = parseDecimal(kg), reps = reps.toIntOrNull())) }
            },
        )
        FilledIconToggleButton(
            checked = set.done,
            onCheckedChange = {
                repo.launch {
                    toggleSetDone(set.copy(weightKg = parseDecimal(kg), reps = reps.toIntOrNull()), suggestedWeight, suggestedReps)
                }
            },
            colors = IconButtonDefaults.filledIconToggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                checkedContainerColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.padding(start = 4.dp).size(44.dp),
        ) {
            Icon(Icons.Filled.Check, contentDescription = "Série feita")
        }
    }
}

@Composable
private fun CompactField(
    value: String,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier,
    onValueChange: (String) -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = textColor, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, fontSize = MaterialTheme.typography.bodyLarge.fontSize),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        modifier = modifier.padding(horizontal = 3.dp),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                }
                inner()
            }
        },
    )
}
