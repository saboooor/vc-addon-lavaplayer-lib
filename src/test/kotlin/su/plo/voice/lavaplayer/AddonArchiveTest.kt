package su.plo.voice.lavaplayer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.jar.JarFile

class AddonArchiveTest {
    @Test
    fun `bundles the relocated libraries and preserves the native loader package`() {
        val libs = "su/plo/voice/lavaplayer/libs"
        JarFile(System.getProperty("addon.jar")).use { jar ->
            listOf(
                "$libs/com/sedmelluq/discord/lavaplayer/player/DefaultAudioPlayerManager.class",
                "$libs/dev/lavalink/youtube/YoutubeAudioSourceManager.class",
                "$libs/com/github/topi314/lavasrc/spotify/SpotifySourceManager.class",
                "com/sedmelluq/discord/lavaplayer/natives/ConnectorNativeLibLoader.class"
            ).forEach { path -> assertNotNull(jar.getJarEntry(path), path) }

            assertNull(jar.getJarEntry("org/bukkit/Bukkit.class"))
            assertNull(jar.getJarEntry("su/plo/voice/api/server/PlasmoVoiceServer.class"))
        }
    }

    @Test
    fun `script engine service points to a packaged provider`() {
        JarFile(System.getProperty("addon.jar")).use { jar ->
            val service = checkNotNull(jar.getJarEntry("META-INF/services/javax.script.ScriptEngineFactory"))
            val providers = jar.getInputStream(service).bufferedReader().useLines { lines ->
                lines.map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.toList()
            }
            assertFalse(providers.isEmpty())
            providers.forEach { provider ->
                assertNotNull(jar.getJarEntry(provider.replace('.', '/') + ".class"), provider)
            }
        }
    }
}
