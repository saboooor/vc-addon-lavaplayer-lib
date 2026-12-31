package su.plo.voice.lavaplayer

import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.PluginManager
import org.bukkit.plugin.java.JavaPlugin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import su.plo.voice.api.addon.AddonsLoader
import su.plo.voice.api.server.PlasmoVoiceServer
import java.io.File
import java.net.URLClassLoader
import java.util.logging.Level

class BukkitEntryPointTest {
    private val loader = RecordingLoader()
    private var voicePlugin: Plugin? = VoicePlugin(true)

    @BeforeEach
    fun setUp() {
        Bukkit.pluginManager = PluginManager { if (it == "PlasmoVoice") voicePlugin else null }
        PlasmoVoiceServer.addonsLoader = loader
    }

    @Test
    fun `standalone startup needs only Bukkit and the JDK`() = withPlugin(voiceApi = false) { plugin ->
        voicePlugin = null
        plugin.onEnable()
        plugin.onDisable()
        assertEquals(Level.INFO, plugin.records.single().level)
    }

    @Test
    fun `disabled Plasmo Voice does not acquire a registration`() = withPlugin { plugin ->
        voicePlugin = VoicePlugin(false)
        plugin.onEnable()
        voicePlugin = VoicePlugin(true)
        plugin.onDisable()
        assertTrue(loader.loads.isEmpty())
        assertTrue(loader.unloads.isEmpty())
    }

    @Test
    fun `missing API on an installed plugin is reported without breaking startup`() = withPlugin(voiceApi = false) { plugin ->
        plugin.onEnable()
        plugin.onDisable()
        val warning = plugin.records.single()
        assertEquals(Level.WARNING, warning.level)
        assertInstanceOf(NoClassDefFoundError::class.java, warning.thrown)
    }

    @Test
    fun `shutdown uses the original loader and instance exactly once`() = withPlugin { plugin ->
        plugin.onEnable()
        plugin.onEnable()
        val replacement = RecordingLoader()
        PlasmoVoiceServer.addonsLoader = replacement
        voicePlugin = null
        plugin.onDisable()
        plugin.onDisable()
        assertSame(loader.loads.single(), loader.unloads.single())
        assertTrue(replacement.unloads.isEmpty())
    }

    @Test
    fun `a failed load is never unloaded and can be retried`() = withPlugin { plugin ->
        val failure = IllegalStateException("load failed")
        loader.loadFailure = failure
        plugin.onEnable()
        plugin.onDisable()
        assertSame(failure, plugin.records.single().thrown)
        assertTrue(loader.unloads.isEmpty())

        loader.loadFailure = null
        plugin.onEnable()
        plugin.onDisable()
        assertSame(loader.loads.last(), loader.unloads.single())
    }

    @Test
    fun `unload failure is reported once and does not prevent a new registration`() = withPlugin { plugin ->
        val failure = NoSuchMethodError("unload")
        loader.unloadFailure = failure
        plugin.onEnable()
        plugin.onDisable()
        plugin.onDisable()
        assertSame(failure, plugin.records.single().thrown)
        assertSame(loader.loads.single(), loader.unloads.single())

        loader.unloadFailure = null
        plugin.onEnable()
        plugin.onDisable()
        assertEquals(2, loader.loads.size)
        assertEquals(loader.loads, loader.unloads)
    }

    @Test
    fun `unrelated errors propagate`() = withPlugin { plugin ->
        loader.loadFailure = AssertionError("unexpected")
        assertThrows(AssertionError::class.java) { plugin.onEnable() }
    }

    // Load the actual distribution without the test classpath's Kotlin runtime or unshaded classes.
    private fun withPlugin(voiceApi: Boolean = true, test: (JavaPlugin) -> Unit) {
        val jar = File(System.getProperty("addon.jar")).toURI().toURL()
        val isolated = object : URLClassLoader(arrayOf(jar), ClassLoader.getPlatformClassLoader()) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> {
                if (name.startsWith("org.bukkit.") || (voiceApi && name.startsWith("su.plo.voice.api."))) {
                    return BukkitEntryPointTest::class.java.classLoader.loadClass(name)
                }
                return super.loadClass(name, resolve)
            }
        }
        isolated.use {
            val main = checkNotNull(it.getResourceAsStream("plugin.yml")).bufferedReader().useLines { lines ->
                lines.single { line -> line.startsWith("main:") }.substringAfter(':').trim()
            }
            test(it.loadClass(main).getDeclaredConstructor().newInstance() as JavaPlugin)
        }
    }

    private class VoicePlugin(override val isEnabled: Boolean) : Plugin

    private class RecordingLoader : AddonsLoader {
        val loads = mutableListOf<Any>()
        val unloads = mutableListOf<Any>()
        var loadFailure: Throwable? = null
        var unloadFailure: Throwable? = null

        override fun load(addon: Any) {
            loads.add(addon)
            loadFailure?.let { throw it }
        }

        override fun unload(addon: Any) {
            unloads.add(addon)
            unloadFailure?.let { throw it }
        }
    }
}
