package com.crafthost.mobile

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.URL

object TunnelManager {
    var process: Process? = null
    var publicAddress: String = ""
    var onLog: ((String) -> Unit)? = null

    fun localIp(): String {
        try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val addrs = interfaces.nextElement().inetAddresses
                while (addrs.hasMoreElements()) {
                    val a = addrs.nextElement()
                    if (a is java.net.Inet4Address && !a.isLoopbackAddress) return a.hostAddress ?: "127.0.0.1"
                }
            }
        } catch (e: Exception) { }
        return "127.0.0.1"
    }

    suspend fun ensurePlayit(context: Context): File? {
        val bin = File(context.filesDir, "playit")
        if (bin.exists() && bin.canExecute()) return bin
        onLog?.invoke("Baixando agente playit.gg...")
        try {
            val url = "https://github.com/playit-cloud/playit-agent/releases/download/v0.15.0/playit-linux-aarch64"
            URL(url).openStream().use { input ->
                FileOutputStream(bin).use { out ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) out.write(buf, 0, read)
                }
            }
            ProcessBuilder("chmod", "+x", bin.absolutePath).start().waitFor()
            return bin
        } catch (e: Exception) {
            onLog?.invoke("Erro playit: " + e.message)
            return null
        }
    }

    fun startTunnel(context: Context, serverPort: Int = 25565) {
        CoroutineScope(Dispatchers.IO).launch {
            val bin = ensurePlayit(context) ?: return@launch
            try {
                onLog?.invoke("Iniciando tunel publico playit.gg na porta $serverPort...")
                // playit cria tunel TCP. O usuario vincula a conta uma vez no site playit.gg
                // O app le a saida e procura por endereco tipo xxx.playit.gg:porta
                val pb = ProcessBuilder(bin.absolutePath, "--secret", "COLOQUE_SEU_SECRET_AQUI", "tunnel", "create", "tcp", "127.0.0.1:$serverPort")
                pb.redirectErrorStream(true)
                process = pb.start()
                process?.inputStream?.bufferedReader()?.forEachLine { line ->
                    onLog?.invoke("[TUNEL] $line")
                    // Exemplo de linha: Allocated: abc-123.playit.gg:12345
                    if (line.contains("playit.gg")) {
                        val parts = line.split(" ")
                        val found = parts.firstOrNull { it.contains("playit.gg") }?.trim()?.replace(",", "")?.replace(":", ":")
                        if (found != null) publicAddress = found
                    }
                    if (line.contains("Allocated") || line.contains("Address")) {
                        val regex = Regex("[a-z0-9-]+\\.playit\\.gg:[0-9]+")
                        val m = regex.find(line)
                        if (m != null) publicAddress = m.value
                    }
                }
            } catch (e: Exception) {
                onLog?.invoke("Erro tunel: " + e.message)
            }
        }
    }

    fun stopTunnel() {
        try { process?.destroy() } catch (e: Exception) { }
        process = null
        publicAddress = ""
    }
    fun hint(): String {
        return "Para tunel publico, crie conta em playit.gg, copie o Secret e cole no app. O app gera endereco tipo xxx.playit.gg:porta."
    }
}
