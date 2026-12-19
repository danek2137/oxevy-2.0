package com.oxevy.bundle.client.cosmetics.access;

import com.oxevy.bundle.client.bedrock.playback.BoneTransform;
import com.oxevy.bundle.client.emotes.playback.EmoteController;
import java.util.Map;

public interface AvatarEmoteRenderAccess {

    EmoteController oxevybundle$boundEmoteController();

    void oxevybundle$bindEmoteController(EmoteController controller);

    Map<String, BoneTransform> oxevybundle$lastEmoteSample();

    void oxevybundle$setLastEmoteSample(Map<String, BoneTransform> sample);
}
