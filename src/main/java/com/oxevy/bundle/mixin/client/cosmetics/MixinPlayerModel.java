package com.oxevy.bundle.mixin.client.cosmetics;

import com.oxevy.bundle.client.emotes.playback.EmoteController;
import com.oxevy.bundle.client.gui.pausescreen.PauseAvatar;
import com.oxevy.bundle.client.lobby.LobbyHerobrine;
import com.oxevy.bundle.client.render.PlayerRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.player.PlayerModel;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import com.oxevy.bundle.client.cosmetics.access.AvatarEmoteRenderAccess;




@Mixin(PlayerModel.class)
public class MixinPlayerModel
{


    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void oxevybundle$tiltHerobrine(AvatarRenderState state, CallbackInfo ci) {
        ((PlayerModel) (Object) this).head.zRot += LobbyHerobrine.tilt(state.id);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void oxevybundle$applyEmote(AvatarRenderState state, CallbackInfo ci) {
        PauseAvatar.breathe((PlayerModel) (Object) this, state);
        if (!(state instanceof AvatarEmoteRenderAccess renderAccess))
            return;

        EmoteController controller = renderAccess.oxevybundle$boundEmoteController();
        if (!controller.isActive())
            return;

        PlayerModel model = (PlayerModel) (Object) this;
        renderAccess.oxevybundle$setLastEmoteSample(controller.applyToModel(model, PlayerRenderContext.Companion.from(state)));
    }
}
