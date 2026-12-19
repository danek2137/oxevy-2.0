package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Renames the pause menu's dedicated LAN button, and on 1.8.9 adds the player panel's buttons (see PauseMenuPanel).
 * On 26.3 this is inside the World Options screen (see MixinWorldOptionsScreen).
 */
//? if >= 26.3 {
/*@Mixin(PauseScreen.class)
public class MixinPauseScreen {
}
*///?} else {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.objectweb.asm.Opcodes;
import com.oxevy.bundle.client.OxevyBundlePauseConfig;
import com.oxevy.bundle.privacy.PrivacyConsent;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PauseScreen.class)
public class MixinPauseScreen {
    @ModifyExpressionValue(
        method = "createPauseMenu",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/gui/screens/PauseScreen;SHARE_TO_LAN:Lnet/minecraft/network/chat/Component;",
            opcode = Opcodes.GETSTATIC
        )
    )
    private Component oxevybundle$hostWorldLabel(Component original) {
        // on a server this button is vanilla's disabled LAN entry; the host flow only ever opens the local world
        return Minecraft.getInstance().hasSingleplayerServer()
            && OxevyBundlePauseConfig.getReplacePauseLanButton()
            && PrivacyConsent.allowsOnlineServices()
            ? Component.translatable("oxevybundle.hostWorld")
            : original;
    }
}
//?}
