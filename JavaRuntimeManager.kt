package com.crafthost.mobile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

object JavaRuntimeManager {
    // Usa os runtimes do PojavLauncher, compilados para ARM64 Android. Sao os mesmos que o Pojav usa.
    fun jreDir(context: Context, javaVersion: Int): File {
        return File(context.filesDir, "jre-$javaVersion")
    }
    fun javaBin(context: Context, javaVersion: Int): File {
        return File(jreDir(context, javaVersion), "bin/java")
    }
    fun isInstalled(context: Context, javaVersion: Int): Boolean {
        val bin = javaBin(context, javaVersion)
        return bin.exists() && bin.canExecute()
    }
    fun downloadUrl(javaVersion: Int): String {
        return when (javaVersion) {
            8 -> "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/8.0.402-20240213/jre8-aarch64-20240213-release.tar.xz"
            17 -> "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/17.0.10-20240213/jre17-aarch64-20240213-release.tar.xz"
            else -> "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/21.0.2-20240213/jre21-aarch64-20240213-release.tar.xz"
        }
    }
    suspend fun ensureJava(context: Context, javaVersion: Int, onLog: (String) -> Unit, onProgress: (Int) -> Unit): File? = withContext(Dispatchers.IO) {
        if (isInstalled(context, javaVersion)) {
            onLog("Java $javaVersion ja instalado")
            return@withContext javaBin(context, javaVersion)
        }
        onLog("Baixando Java $javaVersion para ARM64...")
        val dir = File(context.filesDir, "tmp-jre")
        if (!dir.exists()) dir.mkdirs()
        val archive = File(dir, "jre-$javaVersion.tar.xz")
        try {
            URL(downloadUrl(javaVersion)).openStream().use { input ->
                FileOutputStream(archive).use { out ->
                    val buf = ByteArray(16384)
                    var read: Int
                    var total = 0L
                    while (input.read(buf).also { read = it } != -1) {
                        out.write(buf, 0, read)
                        total += read
                        if (total % 500000L < 16384) onProgress(((total / 1024 / 1024) % 100).toInt())
                    }
                }
            }
            onLog("Extraindo Java $javaVersion...")
            val target = jreDir(context, javaVersion)
            if (target.exists()) target.deleteRecursively()
            target.mkdirs()
            // Usa o tar do proprio Android para extrair .tar.xz
            val proc = ProcessBuilder("tar", "-xf", archive.absolutePath, "-C", target.absolutePath).start()
            proc.waitFor()
            // Alguns pacotes vem com pasta interna, ajusta o caminho do bin
            var bin = javaBin(context, javaVersion)
            if (!bin.exists()) {
                val inner = target.listFiles()?.firstOrNull { it.isDirectory }
                if (inner != null) {
                    val innerBin = File(inner, "bin/java")
                    if (innerBin.exists()) bin = innerBin
                }
            }
            if (bin.exists()) {
                ProcessBuilder("chmod", "+x", bin.absolutePath).start().waitFor()
                onLog("Java $javaVersion pronto")
                archive.delete()
                return@withContext bin
            } else {
                onLog("Erro: nao achei bin/java depois de extrair")
                return@withContext null
            }
        } catch (e: Exception) {
            onLog("Erro ao baixar Java: " + e.message)
            return@withContext null
        }
    }
}
