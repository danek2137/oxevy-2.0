package com.oxevy.bundle.client.gui.screens.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.oxevy.bundle.client.gui.lobbyshell.LobbyLayout
import com.oxevy.bundle.client.gui.lobbyshell.LobbyPage
import com.oxevy.bundle.client.gui.lobbyshell.LobbyShell
import com.oxevy.bundle.client.gui.lobbyshell.PageScrim
import com.oxevy.bundle.client.gui.screens.ScreenShell
import com.oxevy.bundle.client.gui.screens.ShellPanel
import com.oxevy.bundle.client.utils.ClientPlatform

@Composable
internal fun SettingsLobbyPage(lobby: LobbyShell) {
    Box(Modifier.fillMaxSize()) {
        PageScrim()
        ShellPanel(
            "Settings",
            { lobby.show(LobbyPage.Home) },
            ScreenShell.Lobby,
            Modifier
                .padding(start = LobbyLayout.Margin, end = LobbyLayout.Margin, top = LobbyLayout.Top, bottom = LobbyLayout.PageBottom)
                .fillMaxSize(),
        ) {
            SettingsBody({ ClientPlatform.currentScreen() })
        }
    }
}
