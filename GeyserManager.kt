package com.crafthost.mobile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeyserManager {
    // GeyserMC oficial: Geyser faz Bedrock entrar no servidor Java, Floodgate deixa entrar sem conta Java
    const val GEYSER_URL = "https://download.geysermc.org/v2/projects/geyser/versions/latest/builds/latest/downloads/spigot"
    const val FLOODGATE_URL = "https://download.geysermc.org/v2/projects/floodgate/versions/latest/builds/latest/downloads/spigot"

    suspend fun installCrossplay(context: Context, serverName: String, onLog: (String) -> Unit) = withContext(Dispatchers.IO) {
        onLog("Baixando Geyser + Floodgate para crossplay...")
        val ok1 = PluginManager.downloadPlugin(context, serverName, GEYSER_URL, "Geyser-Spigot.jar", onLog)
        val ok2 = PluginManager.downloadPlugin(context, serverName, FLOODGATE_URL, "floodgate-spigot.jar", onLog)
        if (ok1 && ok2) {
            // Geyser usa porta 19132 UDP por padrao para Bedrock
            onLog("Crossplay pronto. Bedrock entra com o mesmo IP, porta 19132. Reinicie o servidor.")
        } else {
            onLog("Falha em um dos downloads, tente de novo.")
        }
        ok1 && ok2
    }
    fun isInstalled(context: Context, serverName: String): Boolean {
        val list = PluginManager.listPlugins(context, serverName)
        return list.any { it.fileName.contains("Geyser") } && list.any { it.fileName.contains("floodgate", ignoreCase = true) }
    }
}
