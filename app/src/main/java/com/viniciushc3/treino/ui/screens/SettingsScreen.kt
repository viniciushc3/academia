package com.viniciushc3.treino.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.navigation.NavController
import com.viniciushc3.treino.health.SyncStatus
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.util.formatDay
import com.viniciushc3.treino.util.formatTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import com.viniciushc3.treino.ui.components.Screen

@Composable
fun SettingsScreen(nav: NavController) {
    val context = LocalContext.current
    val app = context.treinoApp
    val health = app.health
    val scope = rememberCoroutineScope()
    val status by health.status.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val granted by produceState(initialValue = emptySet<String>(), refresh, status) { value = health.grantedPermissions() }
    val sdk = remember(refresh) { health.sdkStatus() }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        refresh++
        scope.launch { health.sync(fullResync = true) }
    }
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { writeText(context, uri) { app.repo.exportBackup() } }
    }
    val exportSetsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { writeText(context, uri) { app.repo.exportSetsCsv() } }
    }
    val exportRunsCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { writeText(context, uri) { app.repo.exportRunsCsv() } }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }

    Screen(title = "Ajustes", onBack = { nav.popBackStack() }) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCard("Relógio (Health Connect)") {
                val connected = granted.containsAll(health.permissions - HealthConnectManagerHistory)
                val partial = granted.isNotEmpty() && !connected
                Text(
                    when {
                        sdk == HealthConnectClient.SDK_UNAVAILABLE -> "O Health Connect não está disponível neste celular."
                        sdk == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "O Health Connect precisa ser instalado ou atualizado."
                        connected -> "Conectado. Corridas e treinos de força do relógio são importados ao abrir o app."
                        partial -> "Conectado com permissões parciais. Conceda todas para trazer distância, FC, calorias e percurso."
                        else -> "Não conectado."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (health.lastSyncAt > 0) {
                    Text(
                        "Última busca: ${formatDay(health.lastSyncAt)} às ${formatTime(health.lastSyncAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (val s = status) {
                    is SyncStatus.Running -> Text("Buscando…", style = MaterialTheme.typography.bodySmall)
                    is SyncStatus.Done -> Text(
                        "${s.result.sessionsSeen} sessão(ões) lida(s): ${s.result.newRuns} corrida(s) nova(s), ${s.result.matchedWorkouts} treino(s) associado(s).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    is SyncStatus.Failed -> Text("Erro: ${s.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    else -> {}
                }
                when (sdk) {
                    HealthConnectClient.SDK_AVAILABLE -> {
                        if (!connected) {
                            Button(onClick = { permissionLauncher.launch(health.permissions) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Conectar ao Health Connect")
                            }
                        } else {
                            Button(onClick = { scope.launch { health.sync() } }, enabled = status !is SyncStatus.Running, modifier = Modifier.fillMaxWidth()) {
                                Text("Buscar treinos agora")
                            }
                            OutlinedButton(onClick = { scope.launch { health.sync(fullResync = true) } }, enabled = status !is SyncStatus.Running, modifier = Modifier.fillMaxWidth()) {
                                Text("Reimportar tudo (último ano)")
                            }
                        }
                        OutlinedButton(
                            onClick = { runCatching { context.startActivity(health.settingsIntent()) } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Abrir o Health Connect") }
                    }
                    HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                        Button(onClick = { runCatching { context.startActivity(health.installIntent()) } }, modifier = Modifier.fillMaxWidth()) {
                            Text("Instalar Health Connect")
                        }
                    }
                }
                Text(
                    "Para os dados do Redmi Watch chegarem aqui: no app Mi Fitness, vá em Perfil > Dados de terceiros (ou Configurações > Health Connect) e ative o envio de exercícios, frequência cardíaca e distância. Os treinos aparecem depois que o relógio sincronizar com o Mi Fitness.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HomeAssistantCard()

            SettingsCard("Backup") {
                Text(
                    "Os dados ficam só neste celular. Exporte um backup para trocar de aparelho ou guardar no Google Drive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { exportJson.launch("treino-backup-${LocalDate.now()}.json") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Exportar backup")
                }
                OutlinedButton(onClick = { importJson.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Restaurar backup")
                }
            }

            SettingsCard("Exportar planilha (CSV)") {
                OutlinedButton(onClick = { exportSetsCsv.launch("treino-series-${LocalDate.now()}.csv") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Séries de musculação")
                }
                OutlinedButton(onClick = { exportRunsCsv.launch("treino-corridas-${LocalDate.now()}.csv") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Corridas")
                }
            }

            val version = remember {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
            }
            Text("Treino $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Restaurar backup?") },
            text = { Text("Todos os dados atuais do app serão substituídos pelos do arquivo.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    scope.launch {
                        val ok = runCatching {
                            val text = withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                            }
                            app.repo.importBackup(text)
                        }
                        Toast.makeText(context, if (ok.isSuccess) "Backup restaurado" else "Arquivo inválido: ${ok.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancelar") } },
        )
    }
}

private val HealthConnectManagerHistory = setOf(com.viniciushc3.treino.health.HealthConnectManager.PERMISSION_READ_HISTORY)

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

private suspend fun writeText(context: Context, uri: Uri, produce: suspend () -> String) {
    val ok = runCatching {
        val text = produce()
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
        }
    }
    Toast.makeText(context, if (ok.isSuccess) "Arquivo salvo" else "Erro ao salvar: ${ok.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
}
