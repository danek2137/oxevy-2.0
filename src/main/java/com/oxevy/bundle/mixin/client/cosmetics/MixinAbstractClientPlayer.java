package com.oxevy.bundle.mixin.client.cosmetics;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import com.oxevy.bundle.client.cosmetics.CosmeticEquipment;
import com.oxevy.bundle.client.cosmetics.PlayerSkinCache;
import com.oxevy.bundle.client.cosmetics.access.PlayerCosmeticsAccess;
import com.oxevy.bundle.client.cosmetics.access.PlayerEmotesAccess;
import com.oxevy.bundle.client.emotes.playback.EmoteController;
import com.oxevy.bundle.compat.LinkedModOutfits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

import net.minecraft.world.entity.player.PlayerSkin;


@Mixin(value = AbstractClientPlayer.class, priority = 1500)
public abstract class MixinAbstractClientPlayer implements PlayerEmotesAccess, PlayerCosmeticsAccess {
    @Shadow
    private PlayerInfo playerInfo;

    @Unique
    private EmoteController oxevybundle$emoteController;

    @Unique
    private CosmeticEquipment oxevybundle$cosmeticEquipment;

    @Unique
    private final PlayerSkinCache oxevybundle$skinCache = new PlayerSkinCache();

    @Override
    public EmoteController oxevybundle$emoteController() {
        EmoteController controller = oxevybundle$emoteController;
        if (controller == null) {
            controller = new EmoteController();
            oxevybundle$emoteController = controller;
        }
        return controller;
    }

    @Override
    public CosmeticEquipment oxevybundle$cosmeticEquipment() {
        CosmeticEquipment equipment = oxevybundle$cosmeticEquipment;
        if (equipment == null) {
            equipment = new CosmeticEquipment();
            oxevybundle$cosmeticEquipment = equipment;
        }
        return equipment;
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void oxevybundle$tickEmote(CallbackInfo ci) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        oxevybundle$emoteController().tick(self);
        LinkedModOutfits.tick(self, self.getUUID(), self.tickCount);
    }

    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
    private PlayerSkin oxevybundle$replaceCapeTexture(PlayerSkin original) {
        if (this.playerInfo == null) {
            return original;
        }

        GameProfile profile = this.playerInfo.getProfile();
        //~ if >= 1.21.10 'getId' -> 'id'
        UUID player = profile.id();
        return oxevybundle$skinCache.apply(player, profile, original);
    }
}
