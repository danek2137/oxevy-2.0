package com.oxevy.bundle.client.emotes.playback

import com.oxevy.bundle.client.bedrock.playback.BoneTransform
import com.oxevy.bundle.client.emotes.Emote

data class EmotePlaybackSnapshot(
    val emote: Emote,
    val sample: Map<String, BoneTransform>,
    val playerWeight: Float,
    val effectPoseWeight: Float = playerWeight,
)
