package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.client.lobby.StartupOverlay;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(value = LoadingOverlay.class, priority = 1500)
public class MixinLoadingOverlay {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private ReloadInstance reload;

    @Shadow
    @Final
    private boolean fadeIn;

    @Shadow
    private long fadeOutStart;

    @Shadow
    @Final
    private Consumer<Optional<Throwable>> onFinish;

    @Unique
    private boolean oxevybundle$branded;

    @Unique
    private StartupOverlay.ReloadState oxevybundle$reloadState;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oxevybundle$claimInitialLoad(CallbackInfo ci) {
        LobbyScene.noteReload(reload::isDone);
        oxevybundle$branded = StartupOverlay.begin(fadeIn, minecraft.isGameLoadFinished());
        if (!oxevybundle$branded && StartupOverlay.ownsReload(fadeIn)) oxevybundle$reloadState = new StartupOverlay.ReloadState();
    }

    @WrapMethod(method = "extractRenderState")
    private void oxevybundle$drawReload(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, Operation<Void> original) {
        if (oxevybundle$reloadState == null) {
            original.call(graphics, mouseX, mouseY, partial);
            return;
        }
        oxevybundle$finishReload(graphics.guiWidth(), graphics.guiHeight());
        if (StartupOverlay.reloadFrame(minecraft, graphics, partial, oxevybundle$reloadState, reload.getActualProgress(), fadeOutStart > -1L)) {
            oxevybundle$close();
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$drawStartup(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (!oxevybundle$branded) return;
        boolean oxevybundle$visible = graphics.getClass() == GuiGraphicsExtractor.class;
        if (!oxevybundle$visible) {
            oxevybundle$branded = false;
            StartupOverlay.abandon(reload.done());
            return;
        }
        ci.cancel();
        StartupOverlay.frame(minecraft, graphics, partial, reload.getActualProgress(), fadeOutStart > -1L);
    }

    @Unique
    private void oxevybundle$finishReload(int width, int height) {
        if (fadeOutStart != -1L || !reload.isDone()) return;
        try {
            reload.checkExceptions();
            onFinish.accept(Optional.empty());
        } catch (Throwable error) {
            onFinish.accept(Optional.of(error));
        }
        fadeOutStart = System.currentTimeMillis();
        Screen screen = ClientPlatform.INSTANCE.currentScreen();
        if (screen == null) return;
        screen.init(width, height);
    }

    @Unique
    private void oxevybundle$close() {
        if (minecraft.gui.overlay() == (Object) this) minecraft.gui.setOverlay(null);
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(value = LoadingOverlay.class, priority = 1500)
public class MixinLoadingOverlay {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private ReloadInstance reload;

    @Shadow
    @Final
    private boolean fadeIn;

    @Shadow
    private long fadeOutStart;

    @Shadow
    @Final
    private Consumer<Optional<Throwable>> onFinish;

    @Unique
    private boolean oxevybundle$branded;

    @Unique
    private StartupOverlay.ReloadState oxevybundle$reloadState;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oxevybundle$claimInitialLoad(CallbackInfo ci) {
        LobbyScene.noteReload(reload::isDone);
        oxevybundle$branded = StartupOverlay.begin(fadeIn, minecraft.isGameLoadFinished());
        if (!oxevybundle$branded && StartupOverlay.ownsReload(fadeIn)) oxevybundle$reloadState = new StartupOverlay.ReloadState();
    }

    @WrapMethod(method = "render")
    private void oxevybundle$drawReload(GuiGraphics graphics, int mouseX, int mouseY, float partial, Operation<Void> original) {
        if (oxevybundle$reloadState == null) {
            original.call(graphics, mouseX, mouseY, partial);
            return;
        }
        oxevybundle$finishReload(graphics.guiWidth(), graphics.guiHeight());
        if (StartupOverlay.reloadFrame(minecraft, graphics, partial, oxevybundle$reloadState, reload.getActualProgress(), fadeOutStart > -1L)) {
            oxevybundle$close();
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$drawStartup(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (!oxevybundle$branded) return;
        boolean oxevybundle$visible = graphics.getClass() == GuiGraphics.class;
        if (!oxevybundle$visible) {
            oxevybundle$branded = false;
            StartupOverlay.abandon(reload.done());
            return;
        }
        ci.cancel();
        StartupOverlay.frame(minecraft, graphics, partial, reload.getActualProgress(), fadeOutStart > -1L);
    }

    @Unique
    private void oxevybundle$finishReload(int width, int height) {
        if (fadeOutStart != -1L || !reload.isDone()) return;
        try {
            reload.checkExceptions();
            onFinish.accept(Optional.empty());
        } catch (Throwable error) {
            onFinish.accept(Optional.of(error));
        }
        fadeOutStart = System.currentTimeMillis();
        Screen screen = ClientPlatform.INSTANCE.currentScreen();
        if (screen == null) return;
        screen.init(width, height);
    }

    @Unique
    private void oxevybundle$close() {
        if (minecraft.getOverlay() == (Object) this) minecraft.setOverlay(null);
    }
}
//?}
