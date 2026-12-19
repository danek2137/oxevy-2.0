package com.oxevy.bundle.client.launcher

//? if > 1.8.9
import net.minecraft.client.gui.components.Button
//? if = 1.8.9
//import net.minecraft.client.gui.widget.ButtonWidget as Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.utils.ClientPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SessionRefreshPrompt internal constructor(private val attempt: SessionRefresh.ConnectionAttempt) {
    private enum class Stage { IDLE, REFRESHING, RECONNECTING, FAILED }

    private var stage = Stage.IDLE
    private var button: Button? = null
    private var screen: Screen? = null

    fun attach(button: Button, screen: Screen) {
        this.button = button
        this.screen = screen
        update()
    }

    fun label(): Component = Component.translatable(
        when (stage) {
            Stage.IDLE -> "oxevybundle.session.refresh"
            Stage.REFRESHING -> "oxevybundle.session.refreshing"
            Stage.RECONNECTING -> "oxevybundle.session.reconnecting"
            Stage.FAILED -> "oxevybundle.session.refreshFailed"
        },
    )

    fun onPress() {
        if (stage == Stage.IDLE || stage == Stage.FAILED) start()
    }

    private fun start() {
        stage = Stage.REFRESHING
        update()
        OxevyBundleClient.SCOPE.launch(Dispatchers.IO) {
            val result = SessionRefresh.refreshActiveSession()
            ClientPlatform.runOnMain { finish(result.isSuccess) }
        }
    }

    private fun finish(refreshed: Boolean) {
        if (ClientPlatform.currentScreen() !== screen) return
        stage = if (refreshed) Stage.RECONNECTING else Stage.FAILED
        update()
        if (refreshed && !SessionRefresh.reconnect(attempt)) {
            stage = Stage.FAILED
            update()
        }
    }

    private fun update() {
        val button = button ?: return
        //? if > 1.8.9 {
        button.message = label()
        //?} else {
        /*button.message = label().string
        *///?}
        button.active = stage == Stage.IDLE || stage == Stage.FAILED
    }
}
