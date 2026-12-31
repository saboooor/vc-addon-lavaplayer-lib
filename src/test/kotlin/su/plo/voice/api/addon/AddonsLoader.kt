package su.plo.voice.api.addon

interface AddonsLoader {
    fun load(addon: Any)
    fun unload(addon: Any)
}
