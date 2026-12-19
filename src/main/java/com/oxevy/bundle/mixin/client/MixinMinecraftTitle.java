package com.oxevy.bundle.mixin.client;

import net.minecraft.client.Minecraft;
import com.oxevy.bundle.client.OxevyBundleWindowTitle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(Minecraft.class)
public class MixinMinecraftTitle {
    @ModifyReturnValue(method = "createTitle", at = @At("RETURN"))
    private String oxevybundle$oxevyTitle(String title) {
        return OxevyBundleWindowTitle.apply(title);
    }
}
