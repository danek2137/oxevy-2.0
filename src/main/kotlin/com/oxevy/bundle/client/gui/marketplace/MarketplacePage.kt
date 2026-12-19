@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.gui.marketplace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.oxevy.bundle.client.OxevyBundleClient
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.ControlSize
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.TextButton
import com.oxevy.bundle.client.gui.lobbyshell.ConsentStep
import com.oxevy.bundle.client.gui.lobbyshell.ConsentWidth
import com.oxevy.bundle.client.gui.lobbyshell.EmptyState
import com.oxevy.bundle.client.gui.lobbyshell.LobbyIcons
import com.oxevy.bundle.client.gui.lobbyshell.PageScrim
import com.oxevy.bundle.client.gui.lobbyshell.centerColumn
import com.oxevy.bundle.client.gui.lobbyshell.panel
import com.oxevy.bundle.client.gui.lobbyshell.rememberOnlineConsent

private const val PLAYER_SYNC_MILLIS = 1_500L

@Composable
internal fun BoxScope.MarketplacePage(onBack: () -> Unit, onWardrobe: () -> Unit) {
    val state = remember { MarketplaceState() }
    var consent by rememberOnlineConsent()
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(state, consent, attempt) {
        if (!consent) return@LaunchedEffect
        OxevyBundleClient.refreshCosmeticsIfNeeded()
        state.load()
        while (true) {
            delay(PLAYER_SYNC_MILLIS)
            state.syncPlayer()
        }
    }
    PageScrim()
    when {
        !consent -> Box(centerColumn(), contentAlignment = Alignment.Center) {
            ConsentStep("The Marketplace needs online services.", Modifier.width(ConsentWidth), onBack) { consent = true }
        }
        state.phase == MarketPhase.Failed ->
            EmptyState(
                "Couldn't reach the store",
                centerColumn().panel(),
                text = "Check your connection and try again.",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = "Back", onClick = onBack, modifier = Modifier, style = ControlStyle.Secondary, size = ControlSize.Large)
                        TextButton(text = "Try again", icon = LobbyIcons.REFRESH, onClick = { attempt++ }, modifier = Modifier, style = ControlStyle.Primary, size = ControlSize.Large)
                    }
                },
            )
        state.phase == MarketPhase.Loading -> EmptyState("Loading the store", centerColumn().panel())
        else -> MarketplaceLayout(state, onBack, onWardrobe)
    }
}
