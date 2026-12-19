package com.oxevy.bundle.client.emotes

import net.minecraft.resources.Identifier
import com.oxevy.bundle.client.bedrock.animation.BedrockAnimation
import com.oxevy.bundle.client.emotes.conditions.EmoteRules
import com.oxevy.bundle.client.emotes.effects.EmoteEffect

data class Emote(
    val id: Identifier,
    val animation: BedrockAnimation,
    val effects: List<EmoteEffect> = emptyList(),
    val rules: EmoteRules = EmoteRules.DEFAULT,
)
