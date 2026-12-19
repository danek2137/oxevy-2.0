package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.server.WorldStem;
//? if >= 26.3
//import java.util.Optional;
//? if >= 26.3
//import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.storage.LevelStorageSource;
import com.oxevy.bundle.client.gui.screens.connection.TerrainCard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinMinecraftWorldLoad {
    //? if >= 26.3 {
    /*@Inject(method = "doWorldLoad", at = @At("HEAD"))
    private void oxevybundle$noteWorldLoad(
        LevelStorageSource.LevelStorageAccess access,
        PackRepository packs,
        WorldStem stem,
        Optional<GameRules> gameRules,
        boolean newWorld,
        CallbackInfo ci
    ) {
        TerrainCard.noteWorldLoad(stem.worldDataAndGenSettings().data().getLevelName());
    }
    *///?} else {
    @Inject(method = "doWorldLoad", at = @At("HEAD"))
    private void oxevybundle$noteWorldLoad(
        LevelStorageSource.LevelStorageAccess access,
        PackRepository packs,
        WorldStem stem,
        boolean newWorld,
        CallbackInfo ci
    ) {
        TerrainCard.noteWorldLoad(stem.worldData().getLevelName());
    }
    //?}

    @WrapOperation(method = "doWorldLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;disconnectWithProgressScreen()V"))
    private void oxevybundle$preparingCard(Minecraft minecraft, Operation<Void> original) {
        if (TerrainCard.worldPending()) minecraft.disconnect(new GenericMessageScreen(TerrainCard.PREPARING), false);
        else original.call(minecraft);
    }
}
