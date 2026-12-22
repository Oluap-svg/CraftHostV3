package com.crafthost.mobile

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

object ServerManager {
    var process: Process? = null
    var onLog: ((String) -> Unit)? = null

    fun serverDir(context: Context, name: String): File {
        val dir = File(context.getExternalFilesDir(null), "servers/" + name)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun ensureEula(context: Context, config: ServerConfig) {
        val dir = serverDir(context, config.name)
        File(dir, "eula.txt").writeText("eula=true")
        val props = File(dir, "server.properties")
        if (!props.exists()) {
            props.writeText("server-port=25565\nmax-players=" + config.maxPlayers + "\nmotd=" + config.motd + "\nview-distance=6\nonline-mode=true\ngamemode=survival\ndifficulty=normal\npvp=true\nallow-nether=true\n")
        }
    }

    suspend fun downloadPaper(context: Context, config: ServerConfig) = withContext(Dispatchers.IO) {
        val dir = serverDir(context, config.name)
        val jar = File(dir, "server.jar")
        if (jar.exists() && jar.length() > 1000000) return@withContext jar
        onLog?.invoke("Baixando Paper " + config.version + "...")
        try {
            val direct = if (config.version == "1.12.2") "https://api.papermc.io/v2/projects/paper/versions/1.12.2/builds/1618/downloads/paper-1.12.2-1618.jar"
            else "https://api.papermc.io/v2/projects/paper/versions/1.20.1/builds/196/downloads/paper-1.20.1-196.jar"
            URL(direct).openStream().use { input ->
                FileOutputStream(jar).use { out ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) out.write(buf, 0, read)
                }
            }
            onLog?.invoke("Download Paper concluido: " + jar.length() + " bytes")
        } catch (e: Exception) {
            onLog?.invoke("Erro no download Paper: " + e.message)
        }
        jar
    }

    suspend fun startServerFull(context: Context, config: ServerConfig, onProgress: (Int) -> Unit) {
        // Fluxo completo v3: Java + Paper + Start
        val javaVersion = javaForVersion(config.version)
        val javaBin = JavaRuntimeManager.ensureJava(context, javaVersion, { msg -> onLog?.invoke(msg) }, onProgress)
        if (javaBin == null) {
            onLog?.invoke("Nao foi possivel instalar Java $javaVersion, abortando")
            return
        }
        downloadPaper(context, config)
        ensureEula(context, config)
        val dir = serverDir(context, config.name)
        try {
            val pb = ProcessBuilder(javaBin.absolutePath, "-Xmx" + config.ramMb + "M", "-Xms512M", "-jar", "server.jar", "nogui")
            pb.directory(dir)
            pb.redirectErrorStream(true)
            process = pb.start()
            CoroutineScope(Dispatchers.IO).launch {
                process?.inputStream?.bufferedReader()?.forEachLine { line -> onLog?.invoke(line) }
            }
            onLog?.invoke("Servidor iniciado: " + config.name + " Java " + javaVersion + " RAM " + config.ramMb + "MB")
        } catch (e: Exception) {
            onLog?.invoke("Erro ao iniciar: " + e.message)
        }
    }

    fun sendCommand(cmd: String) {
        try {
            process?.outputStream?.write((cmd + "\n").toByteArray())
            process?.outputStream?.flush()
        } catch (e: Exception) { }
    }

    fun stopServer() {
        sendCommand("stop")
        try { process?.waitFor(10, java.util.concurrent.TimeUnit.SECONDS) } catch (e: Exception) { }
        try { process?.destroy() } catch (e: Exception) { }
        process = null
        TunnelManager.stopTunnel()
        onLog?.invoke("Servidor parado com seguranca.")
    }
}
