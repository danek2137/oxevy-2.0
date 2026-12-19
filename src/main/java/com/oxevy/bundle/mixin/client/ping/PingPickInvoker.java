package com.oxevy.bundle.mixin.client.ping;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface PingPickInvoker {
    @Invoker("pickBlock")
    void oxevybundle$pick();
}
