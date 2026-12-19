package com.oxevy.bundle.client.gui

/**
 * Registers the legacy HUD elements as OneConfig Huds (see OxevyHuds).
 */
object OxevyHudBridge {
    @JvmStatic
    fun register() {
        // deferred until the game window exists (the entrypoint runs too early for HUD code)
        OxevyHuds.registerAll()
    }
}
