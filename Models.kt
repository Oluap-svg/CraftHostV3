package com.crafthost.mobile

data class ServerConfig(
    val name: String,
    val type: String = "Paper",
    val version: String = "1.12.2",
    val ramMb: Int = 1500,
    val maxPlayers: Int = 4,
    val crossplay: Boolean = false,
    val motd: String = "Servidor CraftHost"
)

data class PluginInfo(
    val fileName: String,
    val enabled: Boolean,
    val sizeKb: Long
)

fun javaForVersion(version: String): Int {
    return when {
        version.startsWith("1.12") || version.startsWith("1.16") -> 8
        version.startsWith("1.18") || version.startsWith("1.19") || version == "1.20.1" || version == "1.20.4" -> 17
        else -> 21
    }
}
