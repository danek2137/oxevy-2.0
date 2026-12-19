package com.oxevy.bundle.mixin.client.privacy;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
//? if >= 26.3
//import net.minecraft.world.level.block.entity.SignTextSlot;
import java.util.List;
import com.oxevy.bundle.client.privacy.RichTextPrivacy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(AbstractSignEditScreen.class)
public class MixinAbstractSignEditScreen {
    @Shadow
    @Final
    private String[] messages;

    //? if >= 26.3 {
    /*@Inject(
            method = "<init>(Lnet/minecraft/world/level/block/entity/SignBlockEntity;Lnet/minecraft/world/level/block/entity/SignTextSlot;ZLnet/minecraft/network/chat/Component;)V",
            at = @At("RETURN")
    )
    private void oxevybundle$dontResolveSignText(SignBlockEntity sign, SignTextSlot slot, boolean filtered, Component title, CallbackInfo ci) {
        List<Component> lines = sign.getText(slot).getMessages(filtered);
        for (int i = 0; i < this.messages.length && i < lines.size(); i++) {
            this.messages[i] = RichTextPrivacy.unresolved(lines.get(i), this.messages[i]);
        }
    }
    *///?} else {
    @Inject(
            method = "<init>(Lnet/minecraft/world/level/block/entity/SignBlockEntity;ZZLnet/minecraft/network/chat/Component;)V",
            at = @At("RETURN")
    )
    private void oxevybundle$dontResolveSignText(SignBlockEntity sign, boolean frontText, boolean filtered, Component title, CallbackInfo ci) {
        SignText text = sign.getText(frontText);
        for (int i = 0; i < this.messages.length; i++) {
            this.messages[i] = RichTextPrivacy.unresolved(text.getMessage(i, filtered), this.messages[i]);
        }
    }
    //?}
}
