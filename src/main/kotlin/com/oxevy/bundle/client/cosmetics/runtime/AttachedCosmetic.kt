package com.oxevy.bundle.client.cosmetics.runtime

import net.minecraft.resources.Identifier
import com.oxevy.bundle.client.bedrock.animation.BedrockAnimation
import com.oxevy.bundle.client.bedrock.model.BedrockEffectModel
import com.oxevy.bundle.client.network.http.responses.BodySlot

data class AttachedCosmetic(
    val id: Identifier,
    val slot: BodySlot,
    val texture: Identifier,
    val model: BedrockEffectModel,
    val animation: BedrockAnimation? = null,
    val scale: Float = 1f,
    val textureFrameCount: Int = 1,
)
