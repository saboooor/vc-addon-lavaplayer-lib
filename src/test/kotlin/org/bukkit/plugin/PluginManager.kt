package org.bukkit.plugin

fun interface PluginManager {
    fun getPlugin(name: String): Plugin?
    fun isPluginEnabled(name: String) = getPlugin(name)?.isEnabled == true
}

interface Plugin {
    val isEnabled: Boolean
}
