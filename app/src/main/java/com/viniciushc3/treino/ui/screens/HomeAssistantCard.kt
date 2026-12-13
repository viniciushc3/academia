package com.viniciushc3.treino.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.viniciushc3.treino.ha.HaStatus
import com.viniciushc3.treino.treinoApp
import com.viniciushc3.treino.util.formatTime
import kotlinx.coroutines.launch

@Composable
fun HomeAssistantCard() {
    val ha = LocalContext.current.treinoApp.homeAssistant
    val scope = rememberCoroutineScope()
    val status by ha.status.collectAsState()
    var url by remember { mutableStateOf(ha.url) }
    var token by remember { mutableStateOf(ha.token) }
    var enabled by remember { mutableStateOf(ha.enabled) }
    var testMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Home Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = { enabled = it; ha.save(url, token, it); if (it) ha.refresh() })
            }
            Text(
                "Envia treino em andamento, último treino, última corrida e totais da semana como sensores, " +
                    "e os eventos treino_iniciado, treino_finalizado e treino_corrida_nova.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; testMsg = null },
                label = { Text("URL (ex.: http://192.168.0.10:8123)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = token,
                onValueChange = { token = it; testMsg = null },
                label = { Text("Token de acesso de longa duração") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Crie o token no HA em Perfil > Segurança > Tokens de acesso de longa duração. Ele fica guardado só neste celular.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    testing = true
                    scope.launch {
                        val r = ha.test(url, token)
                        testing = false
                        testMsg = r.isSuccess to (r.getOrNull() ?: r.exceptionOrNull()?.message ?: "Erro")
                        if (r.isSuccess) {
                            enabled = true
                            ha.save(url, token, true)
                            ha.refresh()
                        }
                    }
                },
                enabled = !testing && url.isNotBlank() && token.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (testing) "Testando…" else "Salvar e testar conexão") }
            if (ha.configured) {
                OutlinedButton(onClick = { ha.refresh() }, enabled = status !is HaStatus.Sending, modifier = Modifier.fillMaxWidth()) {
                    Text("Enviar dados agora")
                }
            }
            testMsg?.let { (ok, msg) ->
                Text(
                    if (ok) "Conectado: $msg" else "Falhou: $msg",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
            when (val s = status) {
                is HaStatus.Sending -> Text("Enviando…", style = MaterialTheme.typography.bodySmall)
                is HaStatus.Ok -> Text("Último envio às ${formatTime(s.at)}", style = MaterialTheme.typography.bodySmall)
                is HaStatus.Failed -> Text("Erro no envio às ${formatTime(s.at)}: ${s.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                else -> {}
            }
        }
    }
}
