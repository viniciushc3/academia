package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.viniciushc3.treino.data.Run
import com.viniciushc3.treino.data.WorkoutSummary
import com.viniciushc3.treino.data.durationSec
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.ui.Blue
import com.viniciushc3.treino.ui.Green
import com.viniciushc3.treino.ui.Routes
import com.viniciushc3.treino.ui.components.Dot
import com.viniciushc3.treino.ui.components.EmptyState
import com.viniciushc3.treino.ui.components.Screen
import com.viniciushc3.treino.util.formatDay
import com.viniciushc3.treino.util.formatDuration
import com.viniciushc3.treino.util.formatKm
import com.viniciushc3.treino.util.formatMonth
import com.viniciushc3.treino.util.formatNumber
import com.viniciushc3.treino.util.formatPace
import com.viniciushc3.treino.util.formatShortDay
import com.viniciushc3.treino.util.formatTime
import com.viniciushc3.treino.util.startOfWeek
import com.viniciushc3.treino.util.toLocalDate
import java.time.LocalDate
import java.time.YearMonth

sealed interface Activity {
    val start: Long
    data class Gym(val s: WorkoutSummary) : Activity { override val start: Long get() = s.workout.startedAt }
    data class Running(val r: Run) : Activity { override val start: Long get() = r.startTime }
}

@Composable
fun HistoryScreen(nav: NavController) {
    val repo = LocalContext.current.treinoApp.repo
    val workouts by remember { repo.workouts.observeFinished() }.collectAsState(initial = emptyList())
    val runs by remember { repo.runs.observeAll() }.collectAsState(initial = emptyList())
    var month by remember { mutableStateOf(YearMonth.now()) }

    val all: List<Activity> = remember(workouts, runs) {
        (workouts.map { Activity.Gym(it) } + runs.map { Activity.Running(it) }).sortedByDescending { it.start }
    }
    val byDay = remember(all) { all.groupBy { it.start.toLocalDate() } }
    val byWeek = remember(all) { all.groupBy { it.start.toLocalDate().startOfWeek() }.toSortedMap(compareByDescending { it }) }

    Screen(title = "Histórico") { padding ->
        LazyColumn(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            item {
                MonthCalendar(month, byDay, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
            }
            if (all.isEmpty()) {
                item { EmptyState("Nada por aqui ainda", "Os treinos finalizados e as corridas importadas do relógio aparecem aqui.") }
            }
            byWeek.forEach { (weekStart, list) ->
                item(key = "w$weekStart") {
                    val gym = list.count { it is Activity.Gym }
                    val km = list.filterIsInstance<Activity.Running>().sumOf { it.r.distanceMeters }
                    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Semana de ${formatShortDay(weekStart)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$gym treino" + (if (gym == 1) "" else "s") + " · " + formatKm(km),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(list, key = { a -> if (a is Activity.Gym) "g${a.s.workout.id}" else "r${(a as Activity.Running).r.id}" }) { a ->
                    ActivityCard(a) {
                        when (a) {
                            is Activity.Gym -> nav.navigate(Routes.workoutDetail(a.s.workout.id))
                            is Activity.Running -> nav.navigate(Routes.run(a.r.id))
                        }
                    }
                }
            }
            item { Box(Modifier.padding(bottom = 24.dp)) }
        }
    }
}

@Composable
fun ActivityCard(a: Activity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val (icon, color) = when (a) {
                is Activity.Gym -> Icons.Filled.FitnessCenter to Green
                is Activity.Running -> Icons.AutoMirrored.Filled.DirectionsRun to Blue
            }
            Box(Modifier.size(40.dp).background(color.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                when (a) {
                    is Activity.Gym -> {
                        val w = a.s.workout
                        Text(w.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${formatDay(w.startedAt)} · ${formatTime(w.startedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val dur = ((w.endedAt ?: w.startedAt) - w.startedAt) / 1000
                        val extra = buildList {
                            add(formatDuration(dur))
                            add("${a.s.setCount} séries")
                            add("${formatNumber(a.s.volume, 0)} kg")
                            w.avgHr?.let { add("♥ $it") }
                        }
                        Text(extra.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                    is Activity.Running -> {
                        val r = a.r
                        Text(r.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${formatDay(r.startTime)} · ${formatTime(r.startTime)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val extra = buildList {
                            add(formatKm(r.distanceMeters))
                            add(formatDuration(r.durationSec()))
                            add(formatPace(r.distanceMeters, r.durationSec()))
                            r.avgHr?.let { add("♥ $it") }
                        }
                        Text(extra.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    byDay: Map<LocalDate, List<Activity>>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val today = LocalDate.now()
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Mês anterior") }
            Text(formatMonth(month.atDay(1)), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = onNext) { Icon(Icons.Filled.ChevronRight, contentDescription = "Próximo mês") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1 // segunda = 0
        val days = month.lengthOfMonth()
        val cells = ((offset + days + 6) / 7) * 7
        for (week in 0 until cells / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (d in 0 until 7) {
                    val dayNum = week * 7 + d - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1.1f), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..days) {
                            val date = month.atDay(dayNum)
                            val acts = byDay[date].orEmpty()
                            val isToday = date == today
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.size(30.dp).background(if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$dayNum", style = MaterialTheme.typography.bodyMedium, fontWeight = if (acts.isNotEmpty()) FontWeight.Bold else FontWeight.Normal)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 2.dp)) {
                                    if (acts.any { it is Activity.Gym }) Dot(Green)
                                    if (acts.any { it is Activity.Running }) Dot(Blue)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Dot(Green); Text("  Academia", style = MaterialTheme.typography.labelSmall) }
            Row(verticalAlignment = Alignment.CenterVertically) { Dot(Blue); Text("  Corrida", style = MaterialTheme.typography.labelSmall) }
        }
    }
}
