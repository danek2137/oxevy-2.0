package com.oxevy.bundle.client.gui

import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
//? if > 1.8.9
import com.mojang.realmsclient.RealmsMainScreen
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.OxevyBundleMainMenuConfig
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen
import com.oxevy.bundle.client.gui.lobbyshell.LobbyPage
import com.oxevy.bundle.client.gui.lobbyshell.onboardingPending
import com.oxevy.bundle.client.lobby.LOBBY_LOGGER
import com.oxevy.bundle.client.lobby.LobbyScene
import com.oxevy.bundle.client.utils.ClientPlatform

object MainMenuReplacement {
    private var playing = false
    private var lobbyFailed = false
    private var vanillaServerList = false

    @JvmStatic
    fun enabled(): Boolean = !lobbyFailed

    @JvmStatic
    fun replacesTitleScreen(): Boolean = !lobbyFailed

    @JvmStatic
    fun isMenu(screen: Screen?): Boolean = screen is OxevyBundleLobbyScreen

    @JvmStatic
    fun alreadyOpen(): Boolean = ClientPlatform.currentScreen().let { isMenu(it) || it is OxevyBundleOnboardingScreen }

    @JvmStatic
    fun create(): Screen = if (onboardingPending()) OxevyBundleOnboardingScreen() else OxevyBundleLobbyScreen()

    @JvmStatic
    fun open() {
        // A manual retry clears the failed flag so replaceLists() cannot revert the lobby; tick() falls back again if it still cannot run.
        lobbyFailed = false
        ClientPlatform.setScreen(create())
    }

    @JvmStatic
    fun switchToLobby() = open()

    fun fallBackToVanilla() {
        LOBBY_LOGGER.warn("The lobby can't run, using the vanilla title screen until the next launch")
        lobbyFailed = true
        LobbyScene.stop()
        ClientPlatform.setScreen(
            when {
                ClientPlatform.inWorld() -> null
                onboardingPending() -> OxevyBundleOnboardingScreen()
                else -> TitleScreen()
            },
        )
    }

    fun openVanillaServerList(screen: JoinMultiplayerScreen) {
        vanillaServerList = true
        try {
            ClientPlatform.setScreen(screen)
        } finally {
            vanillaServerList = false
        }
    }

    private fun keepsVanillaServerList(): Boolean =
        vanillaServerList || ClientPlatform.currentScreen() is JoinMultiplayerScreen

    @JvmStatic
    fun replaceLists(screen: Screen?): Screen? {
        val inWorld = ClientPlatform.inWorld() && !LobbyScene.terrainActive()
        if (inWorld) playing = true
        val left = playing && !inWorld
        if (left && screen is TitleScreen) playing = false
        if (!enabled()) {
            if (inWorld || screen !is OxevyBundleLobbyScreen) return screen
            playing = false
            LobbyScene.stop()
            return TitleScreen()
        }
        if (left && screen is OxevyBundleLobbyScreen) {
            playing = false
            screen.showPage(LobbyPage.Home)
            return screen
        }
        if (inWorld) return screen
        //? if > 1.8.9 {
        if (left && screen is RealmsMainScreen) {
            playing = false
            return lobbyPage(LobbyPage.Home)
        }
        //?}
        when (screen?.javaClass) {
            JoinMultiplayerScreen::class.java -> {
                if (!left && keepsVanillaServerList()) return screen
                if (!left) return lobbyPage(LobbyPage.Multiplayer)
                playing = false
                return lobbyPage(LobbyPage.Home)
            }
            SelectWorldScreen::class.java -> return lobbyPage(LobbyPage.Singleplayer)
        }
        return screen
    }

    private fun lobbyPage(page: LobbyPage): Screen {
        val open = ClientPlatform.currentScreen() as? OxevyBundleLobbyScreen ?: return OxevyBundleLobbyScreen(page)
        open.showPage(page)
        return open
    }
}
