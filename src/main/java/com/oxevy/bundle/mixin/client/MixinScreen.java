package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import com.oxevy.bundle.client.gui.MainMenuReplacement;
import com.oxevy.bundle.client.gui.MenuPanorama;
import com.oxevy.bundle.client.gui.PauseMenuPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(
        method = "extractBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinLeaveBackground(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        Screen self = (Screen) (Object) this;
        if (!MainMenuReplacement.enabled() || Minecraft.getInstance().level != null) return;
        if (self instanceof ConnectScreen || self instanceof DisconnectedScreen || self instanceof GenericMessageScreen || self instanceof ProgressScreen) {
            graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
            ci.cancel();
        }
    }

    @Inject(
        method = "extractBackground",
        at = @At("HEAD")
    )
    private void oxevybundle$beginBackgroundPass(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        MenuPanorama.beginPass();
    }

    @Inject(
        method = "extractPanorama",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$drawComposeBackdrop(
        GuiGraphicsExtractor graphics,
        float tickDelta, CallbackInfo ci
    ) {
        if (!MenuPanorama.drawComposeBackdrop(graphics, (Screen) (Object) this)) return;
        graphics.nextStratum();
        ci.cancel();
    }

    @Inject(
        method = "extractPanorama",
        at = @At("TAIL")
    )
    private void oxevybundle$drawBackdrop(
        GuiGraphicsExtractor graphics,
        float tickDelta, CallbackInfo ci
    ) {
        Screen self = (Screen) (Object) this;
        if (!MenuPanorama.panoramaPassNeedsBackdrop(self)) return;
        MenuPanorama.drawBackdrop(graphics, self, true);
    }

    // PauseScreen doesn't override extractRenderState on every version, so the vanilla pause menu's player panel hooks in here
    @Inject(
        method = "extractRenderState",
        at = @At("TAIL")
    )
    private void oxevybundle$drawPauseMenuPanel(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        PauseMenuPanel.render(graphics, (Screen) (Object) this);
    }

    @WrapMethod(
        method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"
    )
    private void oxevybundle$replaceMenuBackground(
        GuiGraphicsExtractor graphics,
        int x, int y, int width, int height, Operation<Void> original
    ) {
        Screen self = (Screen) (Object) this;
        if (MenuPanorama.active(self) && MenuPanorama.drawBackdrop(graphics, self, false)) return;
        original.call(graphics, x, y, width, height);
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(
        method = "renderBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinLeaveBackground(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        Screen self = (Screen) (Object) this;
        if (!MainMenuReplacement.enabled() || Minecraft.getInstance().level != null) return;
        if (self instanceof ConnectScreen || self instanceof DisconnectedScreen || self instanceof GenericMessageScreen || self instanceof ProgressScreen) {
            graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
            ci.cancel();
        }
    }

    @Inject(
        method = "renderBackground",
        at = @At("HEAD")
    )
    private void oxevybundle$beginBackgroundPass(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        MenuPanorama.beginPass();
    }

    @Inject(
        method = "renderPanorama",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$drawComposeBackdrop(
        GuiGraphics graphics,
        float tickDelta, CallbackInfo ci
    ) {
        if (!MenuPanorama.drawComposeBackdrop(graphics, (Screen) (Object) this)) return;
        graphics.nextStratum();
        ci.cancel();
    }

    @Inject(
        method = "renderPanorama",
        at = @At("TAIL")
    )
    private void oxevybundle$drawBackdrop(
        GuiGraphics graphics,
        float tickDelta, CallbackInfo ci
    ) {
        Screen self = (Screen) (Object) this;
        if (!MenuPanorama.panoramaPassNeedsBackdrop(self)) return;
        MenuPanorama.drawBackdrop(graphics, self, true);
    }

    // PauseScreen doesn't override render on every version, so the vanilla pause menu's player panel hooks in here
    @Inject(
        method = "render",
        at = @At("TAIL")
    )
    private void oxevybundle$drawPauseMenuPanel(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        PauseMenuPanel.render(graphics, (Screen) (Object) this);
    }

    @WrapMethod(
        method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"
    )
    private void oxevybundle$replaceMenuBackground(
        GuiGraphics graphics,
        int x, int y, int width, int height, Operation<Void> original
    ) {
        Screen self = (Screen) (Object) this;
        if (MenuPanorama.active(self) && MenuPanorama.drawBackdrop(graphics, self, false)) return;
        original.call(graphics, x, y, width, height);
    }
}
//?}
