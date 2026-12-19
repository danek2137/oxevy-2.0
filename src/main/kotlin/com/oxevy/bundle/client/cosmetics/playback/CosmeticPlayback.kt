package com.oxevy.bundle.client.cosmetics.playback

import com.oxevy.bundle.client.bedrock.playback.BedrockAnimationPlayback
import com.oxevy.bundle.client.bedrock.playback.BoneTransform
import com.oxevy.bundle.client.cosmetics.runtime.AttachedCosmetic
import com.oxevy.bundle.client.render.PlayerRenderContext

object CosmeticPlayback {
    fun sample(
        cosmetic: AttachedCosmetic,
        startTimeMs: Long,
        renderContext: PlayerRenderContext,
    ): Map<String, BoneTransform> {
        val animation = cosmetic.animation ?: return emptyMap()

        return BedrockAnimationPlayback.sampleTimed(
            animation = animation,
            startTimeMs = startTimeMs,
            renderContext = renderContext,
            clampOnce = true,
        )
    }
}
