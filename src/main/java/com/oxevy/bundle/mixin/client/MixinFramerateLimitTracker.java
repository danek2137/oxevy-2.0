package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.oxevy.bundle.client.OxevyBundleMainMenuConfig;
import com.oxevy.bundle.client.features.AdaptiveBlurDefaults;
import com.oxevy.bundle.client.gui.MainMenuReplacement;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.mojang.blaze3d.platform.FramerateLimitTracker;



@Mixin(FramerateLimitTracker.class)
public class MixinFramerateLimitTracker {
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int oxevybundle$mainMenuFpsLimit(int original) {
        if (AdaptiveBlurDefaults.isSampling()) {
            return ClientPlatform.INSTANCE.getUnlimitedFramerate();
        }
        if (MainMenuReplacement.isMenu(ClientPlatform.INSTANCE.currentScreen())) {
            return OxevyBundleMainMenuConfig.activeMainMenuFpsLimit();
        }
        return original;
    }
}
