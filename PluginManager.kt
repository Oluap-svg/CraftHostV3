package com.crafthost.mobile

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

object PluginManager {
    fun pluginsDir(context: Context, serverName: String): File {
        val dir = File(ServerManager.serverDir(context, serverName), "plugins")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
    fun listPlugins(context: Context, serverName: String): List<PluginInfo> {
        val dir = pluginsDir(context, serverName)
        val files = dir.listFiles() ?: return emptyList()
        return files.filter { it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled") }.map {
            PluginInfo(it.name, it.name.endsWith(".jar"), it.length() / 1024)
        }.sortedBy { it.fileName }
    }
    fun setEnabled(context: Context, serverName: String, fileName: String, enabled: Boolean): Boolean {
        val dir = pluginsDir(context, serverName)
        val current = File(dir, fileName)
        if (!current.exists()) return false
        val targetName = if (enabled) fileName.removeSuffix(".disabled") else if (fileName.endsWith(".jar")) fileName + ".disabled" else fileName
        return current.renameTo(File(dir, targetName))
    }
    fun delete(context: Context, serverName: String, fileName: String): Boolean {
        return File(pluginsDir(context, serverName), fileName).delete()
    }
    suspend fun installFromStream(context: Context, serverName: String, uri: Uri, fileName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val outFile = File(pluginsDir(context, serverName), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { out ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) out.write(buf, 0, read)
                }
            }
            true
        } catch (e: Exception) { false }
    }
    suspend fun downloadPlugin(context: Context, serverName: String, url: String, fileName: String, onLog: (String) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            onLog("Baixando plugin $fileName...")
            val outFile = File(pluginsDir(context, serverName), fileName)
            URL(url).openStream().use { input ->
                FileOutputStream(outFile).use { out ->
                    val buf = ByteArray(8192)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) out.write(buf, 0, read)
                }
            }
            onLog("Plugin $fileName instalado, reinicie o servidor")
            true
        } catch (e: Exception) {
            onLog("Erro plugin $fileName: " + e.message)
            false
        }
    }
}
