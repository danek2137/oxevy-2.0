package com.oxevy.bundle.mixin.client.access;

import com.mojang.authlib.minecraft.UserApiService;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.concurrent.CompletableFuture;


//? if >= 26.3 {
/*import com.mojang.authlib.services.ProfileResult;
*///?} else {
import com.mojang.authlib.yggdrasil.ProfileResult;
//?}

import net.minecraft.client.particle.ParticleEngine;


@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("missTime")
    void oxevybundle$setAttackDelay(int ticks);

    @Mutable
    @Accessor("user")
    void oxevybundle$setUser(User user);

    @Mutable
    @Accessor("profileFuture")
    void oxevybundle$setProfileFuture(CompletableFuture<ProfileResult> profileFuture);

    @Mutable
    @Accessor("userApiService")
    void oxevybundle$setUserApiService(UserApiService userApiService);

    @Mutable
    @Accessor("userPropertiesFuture")
    void oxevybundle$setUserPropertiesFuture(CompletableFuture<UserApiService.UserProperties> userPropertiesFuture);

    @Mutable
    @Accessor("profileKeyPairManager")
    void oxevybundle$setProfileKeyPairManager(ProfileKeyPairManager profileKeyPairManager);


    @Mutable
    @Accessor("particleEngine")
    void oxevybundle$setParticleEngine(ParticleEngine engine);

}
