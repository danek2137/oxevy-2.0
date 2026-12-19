package com.oxevy.bundle.client.lobby

import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import com.oxevy.bundle.client.OxevyBundleLobbyConfig
import com.oxevy.bundle.client.gui.pausescreen.PauseEvergreenMedia
import com.oxevy.bundle.client.utils.ClientPlatform
import com.oxevy.bundle.compat.Mods

object AmbienceQuiet {
    private const val CHECK_TICKS = 10

    private var ticks = 0
    private var watching = false

    @JvmStatic
    var quiet = false
        private set

    fun tick() {
        if (++ticks < CHECK_TICKS) return
        ticks = 0
        val watch = OxevyBundleLobbyConfig.muteAmbienceDuringMedia && Mods.evergreenHud && PauseEvergreenMedia.supported() && menusOpen()
        if (watch != watching) {
            watching = watch
            if (watch) PauseEvergreenMedia.acquire() else PauseEvergreenMedia.release()
        }
        val now = OxevyBundleLobbyConfig.lobbyMusicMuted || watching && PauseEvergreenMedia.playing()
        if (now == quiet) return
        quiet = now
        runCatching { (UiSounds as Any as UiAmbienceAccess).`oxevybundle$setQuiet`(now) }
    }

    private fun menusOpen(): Boolean = Minecraft.getInstance().level == null || ClientPlatform.currentScreen() != null
}
