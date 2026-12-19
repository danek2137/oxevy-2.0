package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import com.oxevy.bundle.client.gui.MainMenuReplacement;
import com.oxevy.bundle.client.gui.pausescreen.PauseRouter;
import com.oxevy.bundle.client.gui.pausescreen.PauseStage;
import com.oxevy.bundle.client.gui.screens.Routed;
import com.oxevy.bundle.client.gui.screens.ScreenRouter;
import com.oxevy.bundle.client.gui.screens.settings.SettingsMemory;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.mixin.client.access.MinecraftAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.oxevy.bundle.client.OxevyBundlePauseConfig;
import com.oxevy.bundle.client.social.SocialOverlay;
import com.oxevy.bundle.client.utils.ClientPlatform;
import com.oxevy.bundle.privacy.PrivacyConsent;

//? if >= 26.3 {
/*import net.minecraft.client.gui.Gui;

@Mixin(Gui.class)
*///?} else {
import net.minecraft.client.gui.screens.ShareToLanScreen;

@Mixin(Minecraft.class)
//?}
public class MixinGui {
    @WrapMethod(method = "setScreen")
    private void oxevybundle$replaceScreen(Screen screen, Operation<Void> original) {
        // 26.3 moved the LAN controls into World Options (handled by the Kotlin side); this branch has no ShareToLanScreen.
        //? if < 26.3 {
        if (OxevyBundlePauseConfig.getReplacePauseLanButton() && PrivacyConsent.allowsOnlineServices() && screen instanceof ShareToLanScreen) {
            SocialOverlay.INSTANCE.openHostCurrentWorld(ClientPlatform.INSTANCE.currentScreen());
            return;
        }
        //?}
        if (screen == null) screen = SettingsMemory.returning();
        screen = PauseRouter.replace(screen);
        PauseStage.onScreen(screen);
        screen = MainMenuReplacement.replaceLists(screen);
        Routed routed = ScreenRouter.route(screen);
        if (routed.getConsumed()) return;
        screen = routed.getScreen();
        if (MainMenuReplacement.enabled() && oxevybundle$opensTitleScreen(screen)) {
            if (!MainMenuReplacement.alreadyOpen()) {
                original.call(MainMenuReplacement.create());
            }
            return;
        }
        boolean leavingPause = PauseRouter.leaving(screen);
        original.call(screen);
        if (leavingPause) ((MinecraftAccessor) Minecraft.getInstance()).oxevybundle$setAttackDelay(0);
    }

    @Unique
    private static boolean oxevybundle$opensTitleScreen(Screen screen) {
        return screen instanceof TitleScreen || (screen == null && !LobbyScene.hasRealPlayer());
    }
}
