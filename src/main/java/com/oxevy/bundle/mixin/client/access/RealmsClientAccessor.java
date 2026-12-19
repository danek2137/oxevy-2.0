package com.oxevy.bundle.mixin.client.access;

import com.mojang.realmsclient.client.RealmsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RealmsClient.class)
public interface RealmsClientAccessor {
    @Accessor("realmsClientInstance")
    static void oxevybundle$setInstance(RealmsClient client) {
        throw new AssertionError();
    }
}
