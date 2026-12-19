@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.emotes

import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.gui.EmoteWheelOverlay
import com.oxevy.bundle.client.gui.WheelOverlay
import com.oxevy.bundle.client.utils.ClientPlatform

object EmoteWheelKeybind {
    @Volatile
    private var held = false

    fun isHeld(): Boolean = held

    fun onKeybindState(pressed: Boolean) {
        held = pressed
        if (!pressed || WheelOverlay.isOpen) return
        if (Minecraft.getInstance().player == null || ClientPlatform.currentScreen() != null) return
        EmoteWheelOverlay.open()
    }

    fun isBound(): Boolean = OxevyBundleConfig.emoteWheelKeybind.isBound

    fun conflictingKeybindNames(): List<String> {
        val wheel = OxevyBundleConfig.emoteWheelKeybind
        if (!wheel.isBound) return emptyList()
        return runCatching {
            KeybindManager.configKeybinds().asSequence()
                .mapNotNull { entry ->
                    if (entry.keybind === wheel || !wheel.conflictsWith(entry.keybind)) return@mapNotNull null
                    entry.title
                }
                .distinct()
                .toList()
        }.getOrDefault(emptyList())
    }
}
