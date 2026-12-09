package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.Equipments
import com.viniciushc3.treino.data.Exercise
import com.viniciushc3.treino.data.Muscles
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.Dropdown
import com.viniciushc3.treino.ui.components.MuscleFilter
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.ui.components.filterExercises

@Composable
fun ExercisesScreen(nav: NavController) {
    val repo = LocalContext.current.treinoApp.repo
    val allExercises by remember { repo.exercises.observeAll() }.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }

    Screen(
        title = "Exercícios",
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { creating = true }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Novo") })
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Buscar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            MuscleFilter(muscle, { muscle = it }, Modifier.padding(vertical = 8.dp))
            val list = filterExercises(allExercises, query, muscle)
            Text("${list.size} exercícios", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { e ->
                    ListItem(
                        headlineContent = { Text(e.name) },
                        supportingContent = { Text("${e.muscle} · ${e.equipment}" + if (e.custom) " · personalizado" else "") },
                        modifier = Modifier.clickable { nav.navigate(Routes.exercise(e.id)) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    if (creating) {
        ExerciseFormDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { e -> creating = false; repo.launch { exercises.insert(e) } },
        )
    }
}

@Composable
fun ExerciseFormDialog(initial: Exercise?, onDismiss: () -> Unit, onSave: (Exercise) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var muscle by remember { mutableStateOf(initial?.muscle ?: Muscles.all.first()) }
    var equipment by remember { mutableStateOf(initial?.equipment ?: Equipments.all.first()) }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var rest by remember { mutableStateOf((initial?.restSeconds ?: 90).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo exercício" else "Editar exercício") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                Dropdown("Músculo", Muscles.all, muscle, { muscle = it })
                Dropdown("Equipamento", Equipments.all, equipment, { equipment = it })
                OutlinedTextField(
                    rest, { rest = it.filter(Char::isDigit).take(3) }, label = { Text("Descanso padrão (s)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(instructions, { instructions = it }, label = { Text("Como fazer (opcional)") }, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                val base = initial ?: Exercise(name = "", muscle = muscle, equipment = equipment, custom = true)
                onSave(
                    base.copy(
                        name = name.trim(),
                        muscle = muscle,
                        equipment = equipment,
                        instructions = instructions.trim(),
                        restSeconds = rest.toIntOrNull() ?: 90,
                    )
                )
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
