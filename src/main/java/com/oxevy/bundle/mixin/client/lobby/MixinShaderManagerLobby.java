package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;

// 26.3 removed ShaderManager.getShader and the post-chain recovery hook; shader patches are skipped there.
//? if >= 26.3 {
/*@Mixin(ShaderManager.class)
public class MixinShaderManagerLobby {
}
*///?} else {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.Identifier;
import com.oxevy.bundle.client.lobby.LobbySky;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.shaders.ShaderType;
import com.oxevy.bundle.client.lobby.LobbyVulkanFlip;

@Mixin(ShaderManager.class)
public class MixinShaderManagerLobby {
    @WrapWithCondition(method = "getPostChain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderManager;tryTriggerRecovery(Ljava/lang/Exception;)V"))
    private boolean oxevybundle$keepPacksOnLobbyFailure(ShaderManager manager, Exception exception, @Local(argsOnly = true) Identifier id) {
        return !LobbySky.ownsPostEffect(id);
    }

    @ModifyReturnValue(method = "getShader", at = @At("RETURN"))
    private String oxevybundle$flipLobbyForVulkan(String original, Identifier id, ShaderType type) {
        return LobbyVulkanFlip.patch(id.getNamespace(), id.getPath(), type == ShaderType.FRAGMENT, original);
    }

}
//?}
