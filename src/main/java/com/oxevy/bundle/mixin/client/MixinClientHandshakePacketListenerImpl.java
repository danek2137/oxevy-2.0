package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import com.oxevy.bundle.client.launcher.SessionRefresh;
import com.oxevy.bundle.client.network.http.MinecraftLoginGate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ClientHandshakePacketListenerImpl.class)
public class MixinClientHandshakePacketListenerImpl {
    @Shadow
    @Final
    private ServerData serverData;

    @Shadow
    @Final
    private Connection connection;

    @WrapMethod(method = "authenticateServer")
    private Component oxevybundle$refreshExpiredSession(String digest, Operation<Component> original) {
        SessionRefresh.beforeAuthenticate();
        boolean held = MinecraftLoginGate.begin(this.connection);
        try {
            Component error = original.call(digest);
            boolean disconnects = this.serverData == null || !this.serverData.isLan();
            if (!disconnects) {
                return error;
            }
            while (error != null) {
                if (SessionRefresh.isInvalidSession(error)) {
                    if (!SessionRefresh.refreshAfterRejection()) {
                        SessionRefresh.onInvalidSession();
                        return error;
                    }
                } else if (SessionRefresh.isServersUnavailable(error)) {
                    if (!SessionRefresh.retryAfterUnavailable()) {
                        SessionRefresh.onServersUnavailable();
                        return error;
                    }
                } else {
                    return error;
                }
                error = original.call(digest);
            }
            return null;
        } finally {
            MinecraftLoginGate.end(this.connection, held);
        }
    }
}
