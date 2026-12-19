package com.oxevy.bundle.mixin.client;

import com.oxevy.bundle.client.gui.MainMenuReplacement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands the vanilla title screen over to the custom lobby/onboarding screen. */
@Mixin(TitleScreen.class)
public abstract class MixinTitleScreen extends Screen {
    protected MixinTitleScreen(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$openLobby(CallbackInfo ci) {
        if (MainMenuReplacement.replacesTitleScreen() && !MainMenuReplacement.alreadyOpen()) {
            MainMenuReplacement.open();
            ci.cancel();
        }
    }
}
