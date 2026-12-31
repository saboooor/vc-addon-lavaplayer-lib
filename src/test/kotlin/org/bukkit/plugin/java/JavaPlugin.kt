package org.bukkit.plugin.java

import java.util.logging.Filter
import java.util.logging.LogRecord
import java.util.logging.Logger

// Only the Bukkit logging API is available on a non-Paper server.
abstract class JavaPlugin {
    val records = mutableListOf<LogRecord>()
    val logger: Logger = Logger.getAnonymousLogger().apply {
        useParentHandlers = false
        filter = Filter { records.add(it) }
    }

    abstract fun onEnable()
    abstract fun onDisable()
}
