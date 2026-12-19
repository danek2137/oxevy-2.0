package com.oxevy.bundle.client.emotes.effects

import net.minecraft.resources.Identifier
import com.oxevy.bundle.client.bedrock.model.BedrockEffectModel

data class EmoteEffect(
    val texture: Identifier,
    val model: BedrockEffectModel,
)
