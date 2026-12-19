@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.gui
import me.alpha432.oxevy.gui.OxevyUiIntegration

import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.mojang.blaze3d.platform.InputConstants
//? if >= 26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor
*///?} elif > 1.8.9 {
import net.minecraft.client.gui.GuiGraphics
//?} else {
/*import net.minecraft.client.gui.screens.Screen
*///?}
import org.polyfrost.oneconfig.api.ui.v1.components.Confirm
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle
import org.polyfrost.oneconfig.api.ui.v1.components.ProvidePopupSounds
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.TextInputFocus
import org.polyfrost.oneconfig.internal.OneConfigConfig
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.gui.lobbyshell.LobbyShell
import com.oxevy.bundle.client.gui.lobbyshell.LobbyPage
import com.oxevy.bundle.client.gui.lobbyshell.LobbyRoot
import com.oxevy.bundle.client.gui.lobbyshell.StartupAccessibility
import com.oxevy.bundle.client.lobby.LobbyAntics
import com.oxevy.bundle.client.lobby.LobbyScene
import com.oxevy.bundle.client.lobby.StartupOverlay
//? if > 1.8.9 {
import java.nio.file.Path
import com.oxevy.bundle.client.gui.screens.packs.PackDrops
//?}

class OxevyBundleLobbyScreen internal constructor(firstPage: LobbyPage) : OneConfigComposeScreen(previous = null) {
    constructor() : this(LobbyPage.Home)

    internal val lobby = LobbyShell(this, firstPage)

    override val closeOnEscape: Boolean get() = false

    override val blurBackground: Boolean get() = false

    override val dimBackground: Boolean get() = false

    override fun init() {
        lobby.open()
        super.init()
    }

    //? if > 1.8.9 {
    override fun onFilesDrop(files: List<Path>) {
        if (!PackDrops.drop(files)) super.onFilesDrop(files)
    }
    //?}

    override fun removed() {
        lobby.close()
        super.removed()
    }

    override fun tick() {
        super.tick()
        if (LobbyScene.cannotRun()) MainMenuReplacement.fallBackToVanilla() else lobby.tick()
    }

    private var keyNavigated = false

    override fun handleMouseClicked(button: Int): Boolean {
        keyNavigated = false
        return StartupOverlay.active || lobby.skipIntro()
    }

    override fun handleKeyPressed(key: Int, modifiers: Int): Boolean {
        if (key in navigationKeys) keyNavigated = true
        LobbyAntics.key(key, lobby.calm())
        if (lobby.setup && StartupAccessibility.handleKey(key, modifiers)) return true
        if (lobby.setup && OnboardingKeyCapture.capture(key)) return true
        if (lobby.skipIntro()) return true
        if (!lobby.setup && !TextInputFocus.isTyping && opensOneConfig(key, modifiers)) {
            OxevyUiIntegration.openSettingsReturning()
            return true
        }
        if (key == InputConstants.KEY_ESCAPE) {
            if (lobby.escape()) return true
            //? if = 1.8.9 {
            /*return true
            *///?}
        }
        val enter = key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER
        if (enter && (lobby.tour != null || !keyNavigated || !LobbyA11y.keyboardFocused()) && lobby.openSocial()) return true
        return super.handleKeyPressed(key, modifiers)
    }

    //? if >= 26.1 {
    /*override fun extractRenderState(ctx: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tickDelta: Float) {
        LobbyScene.start()
        if (!LobbyScene.showing()) ctx.fill(0, 0, width, height, 0xFF11171C.toInt())
        lobby.feed.pull()
        super.extractRenderState(ctx, mouseX, mouseY, tickDelta)
        lobby.feed.push()
        StartupAccessibility.frame()
        LobbyA11y.frame()
        StartupOverlay.screenFrame(client, ctx)
    }

    override fun extractBackground(ctx: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, tickDelta: Float) {
    }
    *///?} elif = 1.8.9 {
    /*override fun render(mouseX: Int, mouseY: Int, tickDelta: Float) {
        LobbyScene.start()
        if (!LobbyScene.showing()) fill(0, 0, width, height, 0xFF11171C.toInt())
        lobby.feed.pull()
        super.render(mouseX, mouseY, tickDelta)
        lobby.feed.push()
        StartupAccessibility.frame()
        LobbyA11y.frame()
        StartupOverlay.legacyFrame()
    }
    *///?} else {
    override fun render(ctx: GuiGraphics, mouseX: Int, mouseY: Int, tickDelta: Float) {
        LobbyScene.start()
        if (!LobbyScene.showing()) ctx.fill(0, 0, width, height, 0xFF11171C.toInt())
        lobby.feed.pull()
        super.render(ctx, mouseX, mouseY, tickDelta)
        lobby.feed.push()
        StartupAccessibility.frame()
        LobbyA11y.frame()
        StartupOverlay.screenFrame(client, ctx)
    }

    override fun renderBackground(ctx: GuiGraphics, mouseX: Int, mouseY: Int, tickDelta: Float) {
    }
    //?}

    @Composable
    override fun Content() {
        // one-time prompt: consent to send additional stats to Discord
        LaunchedEffect(Unit) {
            if (!OxevyBundleConfig.statsPopupAsked) {
                Confirm.ask(
                    "Send additional stats?",
                    "Do you want to send additional stats to our Discord?",
                    "Accept",
                    {
                        OxevyBundleConfig.statsDiscordAccepted = true
                        OxevyBundleConfig.statsPopupAsked = true
                        OxevyBundleConfig.save()
                    },
                    style = ControlStyle.Primary,
                ) {
                    OxevyBundleConfig.statsDiscordAccepted = false
                    OxevyBundleConfig.statsPopupAsked = true
                    OxevyBundleConfig.save()
                }
            }
        }
        ProvidePopupSounds(false) { LobbyRoot(lobby, this) }
    }

    internal fun showPage(page: LobbyPage) = lobby.show(page)

    private fun opensOneConfig(key: Int, modifiers: Int): Boolean {
        val bind = OneConfigConfig.oneConfigKeybind
        if (bind.keyCodes?.contains(key) != true || bind.mouseBtns?.isNotEmpty() == true) return false
        return bind.test(KeybindManager.heldKeys + key, emptySet(), (modifiers and MODIFIER_MASK).toByte())
    }

    private companion object {
        const val MODIFIER_MASK = 0xF
        val navigationKeys = intArrayOf(
            InputConstants.KEY_TAB, InputConstants.KEY_UP, InputConstants.KEY_DOWN, InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT,
        )
    }
}
