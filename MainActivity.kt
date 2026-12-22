package com.crafthost.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CraftHostApp() }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun CraftHostApp() {
        var serverName by remember { mutableStateOf("meu-servidor") }
        var version by remember { mutableStateOf("1.12.2") }
        var type by remember { mutableStateOf("Paper") }
        var ram by remember { mutableStateOf(1500f) }
        var crossplay by remember { mutableStateOf(false) }
        var tunnelOn by remember { mutableStateOf(false) }
        var logs by remember { mutableStateOf(listOf<String>()) }
        var plugins by remember { mutableStateOf(listOf<PluginInfo>()) }
        var command by remember { mutableStateOf("") }
        var isOnline by remember { mutableStateOf(false) }
        var publicAddr by remember { mutableStateOf("") }
        var javaStatus by remember { mutableStateOf("Java nao verificado") }
        val scope = rememberCoroutineScope()
        ServerManager.onLog = { line -> logs = (logs + line).takeLast(200) }
        TunnelManager.onLog = { line -> logs = (logs + line).takeLast(200) }

        fun refreshPlugins() {
            plugins = PluginManager.listPlugins(this@MainActivity, serverName)
        }

        MaterialTheme(colorScheme = darkColorScheme()) {
            Scaffold(topBar = { TopAppBar(title = { Text("CraftHost Mobile v3") }) }) { pad ->
                LazyColumn(modifier = Modifier.padding(pad).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("Criar Servidor", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(value = serverName, onValueChange = { serverName = it }, label = { Text("Nome do servidor") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("Versao: " + version + "  |  Tipo: " + type + "  |  Java: " + javaForVersion(version))
                        Text(javaStatus, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1.12.2", "1.16.5", "1.20.1").forEach { v ->
                                FilterChip(selected = version == v, onClick = { version = v }, label = { Text(v) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Paper", "Vanilla", "Fabric").forEach { t ->
                                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                            }
                        }
                        Text("RAM: " + ram.toInt() + " MB - Ideal para celular 4GB, nao passe de 2048MB")
                        Slider(value = ram, onValueChange = { ram = it }, valueRange = 512f..2048f)
                        Row { Switch(checked = crossplay, onCheckedChange = { crossplay = it }); Text("  Crossplay Bedrock (Geyser + Floodgate)") }
                        Row { Switch(checked = tunnelOn, onCheckedChange = { tunnelOn = it }); Text("  Tunel Publico playit.gg") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val cfg = ServerConfig(serverName, type, version, ram.toInt(), 4, crossplay)
                                scope.launch {
                                    javaStatus = "Baixando Java " + javaForVersion(version) + "..."
                                    ServerManager.startServerFull(this@MainActivity, cfg) {}
                                    javaStatus = "Java " + javaForVersion(version) + " pronto"
                                    startService(Intent(this@MainActivity, ServerService::class.java))
                                    isOnline = true
                                    if (tunnelOn) {
                                        TunnelManager.startTunnel(this@MainActivity, 25565)
                                        publicAddr = "Gerando endereco publico..."
                                    } else {
                                        publicAddr = TunnelManager.localIp() + ":25565"
                                    }
                                    refreshPlugins()
                                }
                            }) { Text("INICIAR SERVIDOR") }
                            Button(onClick = { ServerManager.stopServer(); isOnline = false; stopService(Intent(this@MainActivity, ServerService::class.java)) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("PARAR") }
                        }
                        Text(if (isOnline) "ONLINE - Endereco: " + publicAddr else "OFFLINE", color = if (isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        Text(TunnelManager.hint(), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("Crossplay e Plugins", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    GeyserManager.installCrossplay(this@MainActivity, serverName) { msg -> logs = (logs + msg).takeLast(200) }
                                    refreshPlugins()
                                }
                            }) { Text("Baixar Geyser + Floodgate") }
                            Button(onClick = { refreshPlugins() }) { Text("Atualizar Plugins") }
                        }
                        Text("Bedrock entra com mesmo IP, porta 19132, quando Geyser instalado.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Text("Console", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = command, onValueChange = { command = it }, label = { Text("Comando ex: say oi") }, modifier = Modifier.weight(1f))
                            Button(onClick = { ServerManager.sendCommand(command); command = "" }) { Text("Enviar") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Plugins instalados: " + plugins.size, style = MaterialTheme.typography.titleSmall)
                    }
                    items(plugins) { p ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.fileName)
                                    Text(if (p.enabled) "Ativo - " + p.sizeKb + " KB" else "Desativado - " + p.sizeKb + " KB", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = {
                                    PluginManager.setEnabled(this@MainActivity, serverName, p.fileName, !p.enabled)
                                    refreshPlugins()
                                }) { Text(if (p.enabled) "Desativar" else "Ativar") }
                            }
                        }
                    }
                    items(logs) { log -> Text(log, style = MaterialTheme.typography.bodySmall) }
                    item {
                        Spacer(Modifier.height(16.dp))
                        Text("Como entrar:", style = MaterialTheme.typography.titleMedium)
                        Text("Java / Pojav: mesma versao, Multiplayer, Adicionar Servidor, cole o endereco")
                        Text("Bedrock: Adicionar Servidor, mesmo IP, porta 19132")
                        Text("Mesma Wi-Fi: use IP local. Outra casa: use endereco playit.gg")
                    }
                }
            }
        }
    }
}
