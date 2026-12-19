package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.server.MinecraftServer;
import com.oxevy.bundle.client.lobby.LobbyCapture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
public class MixinMinecraftServer {
    @Inject(method = "saveEverything(ZZZ)Z", at = @At("RETURN"))
    private void oxevybundle$captureAfterSave(boolean suppressLogs, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        LobbyCapture.onWorldSaved();
    }
}
