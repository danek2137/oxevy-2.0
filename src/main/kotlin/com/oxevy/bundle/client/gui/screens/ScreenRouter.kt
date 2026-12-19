package com.oxevy.bundle.client.gui.screens

//? if > 1.8.9 {
import net.minecraft.client.gui.screens.Screen
//?} else {
/*import net.minecraft.client.gui.screens.Screen
*///?}
import com.oxevy.bundle.client.OxevyBundleScreensConfig
import com.oxevy.bundle.client.gui.MainMenuReplacement
import com.oxevy.bundle.client.gui.OxevyBundleLobbyScreen
import com.oxevy.bundle.client.gui.pausescreen.OxevyBundlePauseScreen
import com.oxevy.bundle.client.gui.screens.connection.ConnectionRoutes
import com.oxevy.bundle.client.gui.screens.packs.PackRoutes
import com.oxevy.bundle.client.gui.screens.realms.RealmsRoutes
import com.oxevy.bundle.client.gui.screens.settings.SettingsRoutes
import com.oxevy.bundle.client.gui.screens.world.WorldRoutes
import com.oxevy.bundle.client.gui.screens.worldoptions.WorldOptionsRoutes
import com.oxevy.bundle.client.lobby.LobbyScene
import com.oxevy.bundle.client.utils.ClientPlatform

enum class ScreenShell { Lobby, Menu, InGame }

class Routed(val screen: Screen?, val consumed: Boolean) {
    companion object {
        fun show(screen: Screen?) = Routed(screen, false)
        val Consumed = Routed(null, true)
    }
}

object ScreenRouter {
    @JvmStatic
    fun route(screen: Screen?): Routed {
        if (screen == null) WorldRoutes.forget()
        if (screen == null || screen is ShellScreen) return Routed.show(screen)
        WorldRoutes.wrapperOf(screen)?.let { return it }
        RealmsRoutes.wrapperOf(screen)?.let { return it }
        val current = ClientPlatform.currentScreen()
        val origin = originOf(current)
        val inLobby = origin == ScreenShell.Lobby
        val config = OxevyBundleScreensConfig
        return (if (config.customSettings) SettingsRoutes.route(screen, origin) else null)
            ?: (if (config.customWorlds || inLobby) WorldRoutes.route(screen, origin) else null)
            ?: (if (config.customConnecting) ConnectionRoutes.route(screen, origin) else null)
            ?: (if (config.customSettings) PackRoutes.route(screen, origin) else null)
            ?: (if (config.customSettings) WorldOptionsRoutes.route(screen, origin) else null)
            ?: (if (config.customRealms) RealmsRoutes.route(screen, origin) else null)
            ?: Routed.show(screen)
    }

    fun originOf(current: Screen?): ScreenShell? = when (current) {
        is OxevyBundleLobbyScreen -> ScreenShell.Lobby
        is OxevyBundlePauseScreen -> ScreenShell.InGame
        is ShellScreen -> current.shell
        else -> null
    }

    fun contextShell(): ScreenShell =
        if (!inGame() && MainMenuReplacement.enabled()) ScreenShell.Lobby else fallbackShell()

    fun fallbackShell(): ScreenShell = if (inGame()) ScreenShell.InGame else ScreenShell.Menu

    private fun inGame(): Boolean = ClientPlatform.inWorld() && !LobbyScene.terrainActive()

    fun lobby(): OxevyBundleLobbyScreen? = ClientPlatform.currentScreen() as? OxevyBundleLobbyScreen
}
