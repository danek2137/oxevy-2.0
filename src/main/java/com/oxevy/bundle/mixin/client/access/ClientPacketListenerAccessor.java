package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ClientPacketListenerAccessor {
    @Mutable
    @Accessor("registryAccess")
    void oxevybundle$setRegistryAccess(RegistryAccess.Frozen registryAccess);

    @Mutable
    @Accessor("scoreboard")
    void oxevybundle$setScoreboard(Scoreboard scoreboard);
}
