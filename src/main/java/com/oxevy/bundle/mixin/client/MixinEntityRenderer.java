package com.oxevy.bundle.mixin.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import com.oxevy.bundle.client.OxevyBundleBadge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;


@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {
    @ModifyReturnValue(method = "getNameTag", at = @At("RETURN"))
    private Component oxevybundle$badgeNameTag(Component original, Entity entity) {
        if (original != null && entity instanceof AbstractClientPlayer player) {
            return OxevyBundleBadge.decorate(original, player.getUUID());
        }
        return original;
    }
}
