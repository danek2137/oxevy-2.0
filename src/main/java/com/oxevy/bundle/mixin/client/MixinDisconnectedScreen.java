package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.oxevy.bundle.client.launcher.SessionRefresh;
import com.oxevy.bundle.client.launcher.SessionRefreshPrompt;
import com.oxevy.bundle.client.network.p2p.P2PSessionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
public abstract class MixinDisconnectedScreen extends Screen {
    private MixinDisconnectedScreen(Component title) {
        super(title);
    }

    @Shadow
    @Final
    private LinearLayout layout;

    @Unique
    private boolean oxevybundle$promptResolved;

    @Unique
    private SessionRefreshPrompt oxevybundle$prompt;

    @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;allowsMultiplayer()Z"))
    private void oxevybundle$addRefreshSessionButton(CallbackInfo ci) {
        if (!this.oxevybundle$promptResolved) {
            this.oxevybundle$promptResolved = true;
            this.oxevybundle$prompt = SessionRefresh.createPrompt();
        }
        SessionRefreshPrompt prompt = this.oxevybundle$prompt;
        if (prompt == null) {
            return;
        }
        Button button = Button.builder(prompt.label(), pressed -> prompt.onPress()).width(200).build();
        this.layout.addChild(button);
        prompt.attach(button, this);
    }

    @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;allowsMultiplayer()Z"))
    private void oxevybundle$addRejoinButton(CallbackInfo ci) {
        if (!P2PSessionManager.canRejoin()) {
            return;
        }
        this.layout.addChild(Button.builder(Component.literal("Rejoin world"), pressed -> {
            P2PSessionManager.rejoin();
        }).width(200).build());
    }
}
