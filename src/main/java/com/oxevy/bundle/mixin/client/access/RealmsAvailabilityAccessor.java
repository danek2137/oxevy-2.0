package com.oxevy.bundle.mixin.client.access;

import com.mojang.realmsclient.RealmsAvailability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.concurrent.CompletableFuture;

@Mixin(RealmsAvailability.class)
public interface RealmsAvailabilityAccessor {
    @Accessor("future")
    static void oxevybundle$setFuture(CompletableFuture<RealmsAvailability.Result> future) {
        throw new AssertionError();
    }
}
