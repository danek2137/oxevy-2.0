package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
//? if >= 26.3 {
/*import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.MessageSignature;
*///?}
import com.oxevy.bundle.client.emoji.EmojiRegistry;
import com.oxevy.bundle.client.utils.ServerUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;


@Mixin(ChatComponent.class)
public class MixinChatComponent {

    //? if >= 26.3 {
    /*@WrapMethod(
        method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"
    )
    private void hideBobbyUpgradeMessage(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, Operation<Void> original) {
        if (oxevybundle$isBobbyUpgradeMessage(message) && ServerUtils.isOnHypixel()) {
            return;
        }
        original.call(message, signature, source, tag);
    }
    *///?} else {
    @WrapMethod(
        method = "addMessage(Lnet/minecraft/network/chat/Component;)V"
    )
    private void hideBobbyUpgradeMessage(Component message, Operation<Void> original) {
        if (oxevybundle$isBobbyUpgradeMessage(message) && ServerUtils.isOnHypixel()) {
            return;
        }
        original.call(message);
    }
    //?}

    @Unique
    private static boolean oxevybundle$isBobbyUpgradeMessage(Component message) {
        if (!(message.getContents() instanceof TranslatableContents contents)) {
            return false;
        }
        String key = contents.getKey();
        return "bobby.upgrade.required".equals(key) || "bobby.upgrade.fallback_world".equals(key);
    }
}
