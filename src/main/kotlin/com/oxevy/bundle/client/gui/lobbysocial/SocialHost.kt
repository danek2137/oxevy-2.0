@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.gui.lobbysocial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import net.minecraft.client.multiplayer.ServerData
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.compose.host.BackStack
import com.oxevy.bundle.client.party.LeaderFollow

internal interface SocialHost {
    fun join(data: ServerData)
}

internal fun SocialHost.joinAddress(address: String, name: String = address) = join(ServerData(name, address, ServerData.Type.OTHER))

@Composable
internal fun LeaderJoinEffect(host: SocialHost) {
    val card = LeaderFollow.card ?: return
    LaunchedEffect(card, card.cleared) {
        if (card.cleared) {
            LeaderFollow.dismiss()
            host.joinAddress(card.address)
        }
    }
}

internal object SocialEscape {
    val popupOpen: Boolean
        get() = BackStack.hasOpen

    fun closePopup(): Boolean = BackStack.closeTop()

    fun closeDialog(): Boolean {
        if (!SocialPageState.dialogOpen) return false
        SocialPageState.closeDialog()
        return true
    }

    fun back(frame: () -> Boolean = { false }): Boolean = closePopup() || frame() || closeDialog()

    fun window(frame: () -> Boolean): Boolean = closePopup() || closeDialog() || frame()
}
