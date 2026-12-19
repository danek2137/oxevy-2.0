package com.oxevy.bundle.mixin.client.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.oxevy.bundle.client.lobby.LobbyAntics;
import com.oxevy.bundle.client.lobby.LobbyHerobrine;
import com.oxevy.bundle.client.lobby.LobbyHerobrineLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import com.oxevy.bundle.client.cosmetics.render.CosmeticRenderLayer;
import com.oxevy.bundle.client.emotes.effects.EmoteEffectRenderLayer;
import com.oxevy.bundle.compat.EntityModelFeaturesCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.player.PlayerModel;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import com.oxevy.bundle.client.cosmetics.render.PreviewCapeLayer;

import com.oxevy.bundle.client.cosmetics.access.AvatarEmoteRenderAccess;
import com.oxevy.bundle.client.cosmetics.access.PlayerEmotesAccess;
import com.oxevy.bundle.client.emotes.playback.EmoteController;
import com.oxevy.bundle.client.gui.pausescreen.PauseAvatar;
import com.oxevy.bundle.client.lobby.LobbyAvatar;
import com.oxevy.bundle.compat.NotEnoughAnimationsCompat;

import com.oxevy.bundle.client.gui.preview.PlayerPreviewRenderer;





@Mixin(AvatarRenderer.class)
public class MixinAvatarRenderer {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void oxevybundle$addEffectLayer(EntityRendererProvider.Context context, boolean slimSteve, CallbackInfo ci) {
        EntityModelFeaturesCompat.register();
        LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) this;

        @SuppressWarnings("unchecked")
        RenderLayerParent<AvatarRenderState, PlayerModel> parent =
            (RenderLayerParent<AvatarRenderState, PlayerModel>) this;

        invoker.oxevybundle$invokeAddLayer(new EmoteEffectRenderLayer(parent));
        invoker.oxevybundle$invokeAddLayer(new CosmeticRenderLayer(parent));
        invoker.oxevybundle$invokeAddLayer(new LobbyHerobrineLayer(parent));

        if (FabricLoader.getInstance().isModLoaded("waveycapes")) {
            invoker.oxevybundle$layers().add(
                new PreviewCapeLayer(parent, context.getModelSet(), context.getEquipmentAssets()));
        }
    }

    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("RETURN")
    )
    private void oxevybundle$bindEmoteState(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        PauseAvatar.apply(entity, state);
        if (entity instanceof LobbyAvatar || PlayerPreviewRenderer.isPreviewEntity(entity)) {
            NotEnoughAnimationsCompat.detach(state);
        }
        if (!(state instanceof AvatarEmoteRenderAccess renderAccess)) {
            return;
        }

        EmoteController controller = entity instanceof PlayerEmotesAccess playerAccess
            ? playerAccess.oxevybundle$emoteController()
            : null;

        if (controller != null) {
            renderAccess.oxevybundle$bindEmoteController(controller);
        }
    }

    @Inject(
        method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
        at = @At("HEAD")
    )
    private void oxevybundle$leanHerobrine(AvatarRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        LobbyHerobrine.lean(state.id, poseStack);
        LobbyAntics.spin(state.id, poseStack);
    }
}

