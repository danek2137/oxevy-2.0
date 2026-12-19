package com.oxevy.bundle.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import com.oxevy.bundle.client.OxevyBundleRecentServers;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.oxevy.bundle.client.gui.screens.connection.ConnectingScreen;
import com.oxevy.bundle.client.gui.screens.connection.ConnectionTarget;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.client.launcher.SessionRefresh;
import com.oxevy.bundle.client.network.p2p.P2PConnectionContext;
import com.oxevy.bundle.client.network.p2p.P2PSessionManager;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public class MixinConnectScreen {
    @Inject(method = "startConnecting", at = @At("HEAD"), cancellable = true)
    private static void oxevybundle$blockWhileConnecting(
        Screen screen,
        Minecraft minecraft,
        ServerAddress address,
        ServerData serverData,
        boolean quickPlay,
        TransferState transferState,
        CallbackInfo ci
    ) {
        if (ClientPlatform.INSTANCE.currentScreen() instanceof ConnectingScreen) {
            ci.cancel();
            return;
        }
        ConnectionTarget.note(serverData, address);
    }

    @WrapWithCondition(
        method = "startConnecting",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;disconnectWithProgressScreen(Z)V")
    )
    private static boolean oxevybundle$keepLobbyScene(Minecraft minecraft, boolean stopSound) {
        return !LobbyScene.holdForJoin();
    }

    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void oxevybundle$trackConnectAttempt(
        Screen screen,
        Minecraft minecraft,
        ServerAddress address,
        ServerData serverData,
        boolean quickPlay,
        TransferState transferState,
        CallbackInfo ci
    ) {
        SessionRefresh.onConnectStarted(screen, address, serverData, quickPlay, transferState);
        if (serverData == null || !P2PSessionManager.P2P_PLACEHOLDER_IP.equals(serverData.ip)) {
            P2PConnectionContext.clearPendingJoin();
            if (serverData != null) {
                OxevyBundleRecentServers.record(serverData.name, serverData.ip);
            }
        }
    }
}
