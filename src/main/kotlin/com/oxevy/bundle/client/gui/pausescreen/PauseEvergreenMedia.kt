package com.oxevy.bundle.client.gui.pausescreen

// Stubbed: the external EvergreenHUD mod is not bundled here.
internal object PauseEvergreenMedia {
    fun supported(): Boolean = false
    fun keepWarmInWorld(widgetId: String) {}
    fun acquire() {}
    fun release() {}
    fun playing(): Boolean = false
    fun read(): PauseMediaTrack? = null
    fun previous() {}
    fun toggle() {}
    fun next() {}
}
