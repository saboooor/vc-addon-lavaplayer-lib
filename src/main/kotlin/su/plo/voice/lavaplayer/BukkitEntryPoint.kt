package su.plo.voice.lavaplayer

import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import su.plo.voice.api.server.PlasmoVoiceServer
import java.util.logging.Level

class BukkitEntryPoint : JavaPlugin() {

    private var registration: Registration? = null

    override fun onEnable() {
        if (registration != null) return
        if (!Bukkit.getPluginManager().isPluginEnabled("PlasmoVoice")) {
            logger.info("LavaPlayer library loaded in standalone mode")
            return
        }

        try {
            val pending = Registration()
            pending.load()
            registration = pending
        } catch (failure: Throwable) {
            reportFailure("load", failure)
        }
    }

    override fun onDisable() {
        val active = registration ?: return
        registration = null
        try {
            active.unload()
        } catch (failure: Throwable) {
            reportFailure("unload", failure)
        }
    }

    private fun reportFailure(action: String, failure: Throwable) {
        if (failure !is Exception && failure !is LinkageError) throw failure
        logger.log(Level.WARNING, "Failed to $action Plasmo Voice addon", failure)
    }

    // Keep optional API types out of the plugin class when Plasmo Voice is absent.
    private class Registration {
        private val loader = PlasmoVoiceServer.getAddonsLoader()
        private val addon = LavaPlayerAddon()

        fun load() = loader.load(addon)
        fun unload() = loader.unload(addon)
    }
}
