package com.oxevy.bundle.mixin.client;

import net.minecraft.client.server.IntegratedServer;
//import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;


@Mixin(IntegratedServer.class)
public class MixinIntegratedServer {
    // 26.3 no longer touches the client player from the server thread here
}
