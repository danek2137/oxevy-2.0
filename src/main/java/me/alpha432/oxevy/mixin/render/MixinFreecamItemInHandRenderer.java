package me.alpha432.oxevy.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.movement.FreeCam;
import net.minecraft.client.player.LocalPlayer;
//? if < 26.3
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if >= 26.3
//import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
//? if >= 26.3
//import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
//? if >= 26.3
//import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if < 26.3
@Mixin(ItemInHandRenderer.class)
//? if >= 26.3
//@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class MixinFreecamItemInHandRenderer {

    //? if < 26.3 {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void onRenderHandsWithItems(float tickProgress, PoseStack matrices, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int light, CallbackInfo ci) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.shouldHideHand()) {
            ci.cancel();
        }
    }
    //?} else {
    /*
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void onRenderHandsWithItems(float tickProgress, PoseStack matrices, SubmitNodeCollector submitNodeCollector,
                                        PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState handState,
                                        CallbackInfo ci) {
        FreeCam freecam = Oxevy.moduleManager.getModuleByClass(FreeCam.class);
        if (freecam.shouldHideHand()) {
            ci.cancel();
        }
    }
    *///?}
}
