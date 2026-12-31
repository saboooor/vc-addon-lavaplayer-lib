package su.plo.voice.api.server

import su.plo.voice.api.addon.AddonsLoader

interface PlasmoVoiceServer {
    companion object {
        @JvmStatic lateinit var addonsLoader: AddonsLoader
    }
}
