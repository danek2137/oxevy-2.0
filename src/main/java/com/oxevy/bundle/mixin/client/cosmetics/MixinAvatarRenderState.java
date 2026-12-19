package com.oxevy.bundle.mixin.client.cosmetics;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import com.oxevy.bundle.client.bedrock.playback.BoneTransform;
import com.oxevy.bundle.client.cosmetics.access.AvatarEmoteRenderAccess;
import com.oxevy.bundle.client.emotes.playback.EmoteController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.util.Collections;
import java.util.Map;


@Mixin(AvatarRenderState.class)
public class MixinAvatarRenderState
    implements AvatarEmoteRenderAccess
{
    @Unique
    private EmoteController oxevybundle$boundEmoteController;

    @Unique
    private Map<String, BoneTransform> oxevybundle$lastEmoteSample;

    @Override
    public EmoteController oxevybundle$boundEmoteController() {
        EmoteController controller = oxevybundle$boundEmoteController;
        if (controller == null) {
            controller = new EmoteController();
            oxevybundle$boundEmoteController = controller;
        }
        return controller;
    }

    @Override
    public void oxevybundle$bindEmoteController(EmoteController controller) {
        oxevybundle$boundEmoteController = controller;
    }

    @Override
    public Map<String, BoneTransform> oxevybundle$lastEmoteSample() {
        Map<String, BoneTransform> sample = oxevybundle$lastEmoteSample;
        return sample == null ? Collections.emptyMap() : sample;
    }

    @Override
    public void oxevybundle$setLastEmoteSample(Map<String, BoneTransform> sample) {
        oxevybundle$lastEmoteSample = sample == null ? Collections.emptyMap() : sample;
    }
}
