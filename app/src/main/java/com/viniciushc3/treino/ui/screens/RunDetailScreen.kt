package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.AppJson
import com.viniciushc3.treino.data.HrPoint
import com.viniciushc3.treino.data.RoutePoint
import com.viniciushc3.treino.data.Run
import com.viniciushc3.treino.data.durationSec
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.components.HeartRateChart
import com.viniciushc3.treino.ui.components.RouteMap
import com.viniciushc3.treino.ui.components.SectionTitle
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.ui.components.StatRow
import com.viniciushc3.treino.util.formatClock
import com.viniciushc3.treino.util.formatDay
import com.viniciushc3.treino.util.formatKm
import com.viniciushc3.treino.util.formatPace
import com.viniciushc3.treino.util.formatTime
import kotlinx.serialization.builtins.ListSerializer

@Composable
fun RunDetailScreen(nav: NavController, runId: Long) {
    val repo = LocalContext.current.treinoApp.repo
    val run by remember { repo.runs.observe(runId) }.collectAsState(initial = null)
    var confirmDelete by remember { mutableStateOf(false) }
    val r = run

    Screen(
        title = r?.title ?: "Corrida",
        onBack = { nav.popBackStack() },
        actions = { IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir") } },
    ) { padding ->
        if (r == null) return@Screen
        val route = remember(r.routeJson) {
            r.routeJson?.let { runCatching { AppJson.decodeFromString(ListSerializer(RoutePoint.serializer()), it) }.getOrNull() }.orEmpty()
        }
        val hr = remember(r.hrJson) {
            r.hrJson?.let { runCatching { AppJson.decodeFromString(ListSerializer(HrPoint.serializer()), it) }.getOrNull() }.orEmpty()
        }
        Column(Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Text(
                "${formatDay(r.startTime)} · ${formatTime(r.startTime)} · " + if (r.source == Run.SOURCE_WATCH) "do relógio" else "manual",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            StatRow(
                "Distância" to formatKm(r.distanceMeters),
                "Tempo" to formatClock(r.durationSec()),
                "Ritmo" to formatPace(r.distanceMeters, r.durationSec()).removeSuffix(" /km"),
            )
            Spacer(Modifier.height(8.dp))
            StatRow(
                "FC média" to (r.avgHr?.let { "$it" } ?: "–"),
                "FC máx." to (r.maxHr?.let { "$it" } ?: "–"),
                "Calorias" to (r.calories?.let { "$it" } ?: "–"),
            )
            if (route.size >= 2) {
                SectionTitle("Percurso")
                RouteMap(route)
            }
            if (hr.size >= 2) {
                SectionTitle("Frequência cardíaca")
                HeartRateChart(hr)
            }
            if (r.source == Run.SOURCE_WATCH && route.isEmpty()) {
                Text(
                    "Sem percurso: o Mi Fitness não enviou o GPS desta corrida ao Health Connect, ou a permissão de rotas não foi concedida.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir corrida?") },
            text = {
                Text(
                    if (r?.source == Run.SOURCE_WATCH) "Ela pode voltar na próxima importação do relógio se ainda estiver no Health Connect."
                    else "A corrida será apagada."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    r?.let { x -> repo.launch { runs.delete(x) } }
                    nav.popBackStack()
                }) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
