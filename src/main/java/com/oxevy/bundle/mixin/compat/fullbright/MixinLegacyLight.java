package com.oxevy.bundle.mixin.compat.fullbright;

import net.minecraft.client.Minecraft;
import com.oxevy.bundle.api.lobby.LobbyApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.polyfrost.fullbright.legacy.LegacyLight", remap = false)
public class MixinLegacyLight {
    @Inject(method = {"shouldBrighten", "shouldBrightenOnClient"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private static void oxevybundle$keepLobbyLighting(CallbackInfoReturnable<Boolean> cir) {
        if (oxevybundle$outsideWorld()) cir.setReturnValue(false);
    }

    @Unique
    private static boolean oxevybundle$outsideWorld() {
        return LobbyApi.isRendering() || LobbyApi.isBuilding() || Minecraft.getInstance().level == null;
    }
}
