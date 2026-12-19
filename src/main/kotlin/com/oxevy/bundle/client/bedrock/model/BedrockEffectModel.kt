package com.oxevy.bundle.client.bedrock.model

import com.oxevy.bundle.client.bedrock.geometry.BedrockGeometry
import com.oxevy.bundle.client.bedrock.geometry.PlayerModelBone
import com.oxevy.bundle.client.bedrock.geometry.initialEffectPosition
import com.oxevy.bundle.client.bedrock.geometry.renderableBoneNames
import com.oxevy.bundle.client.bedrock.geometry.topLevelBoneName
import com.oxevy.bundle.client.bedrock.playback.BoneTransform
import com.oxevy.bundle.client.bedrock.render.BedrockBoneRenderer

class BedrockEffectModel private constructor(
    val geometry: BedrockGeometry,
    val attachments: List<EffectAttachment>,
    private val bonesByName: Map<String, BedrockBoneRenderer>,
) {
    data class EffectAttachment(
        val attachBone: PlayerModelBone,
        val rootBoneName: String,
        val rootBone: BedrockBoneRenderer,
    )

    fun resetPose() {
        bonesByName.values.forEach(BedrockBoneRenderer::resetPose)
    }

    fun applyPose(sample: Map<String, BoneTransform>, weight: Float) {
        BedrockBoneRenderer.applyPose(bonesByName, geometry.bones.keys, sample, weight)
    }

    companion object {
        fun build(geometry: BedrockGeometry, playerGeometry: BedrockGeometry): BedrockEffectModel {
            val boneTree = BedrockBoneTreeBuilder(geometry, propagateLightLevels = true) { bone ->
                bone.initialEffectPosition(geometry.bones, playerGeometry)
            }
            val attachments = buildEffectAttachments(geometry, boneTree::buildBone)
            return BedrockEffectModel(geometry, attachments, boneTree.bones)
        }

        private fun buildEffectAttachments(
            geometry: BedrockGeometry,
            buildBone: (String) -> BedrockBoneRenderer,
        ): List<EffectAttachment> {
            val renderableBones = geometry.renderableBoneNames()

            val attachments = geometry.bones.mapNotNull { (boneName, bone) ->
                val attachBone = PlayerModelBone.fromBedrockNameOrNull(bone.parent) ?: return@mapNotNull null
                if (boneName !in renderableBones) return@mapNotNull null

                EffectAttachment(attachBone, boneName, buildBone(boneName))
            }

            if (attachments.isNotEmpty())
                return attachments

            val fallbackRoot = geometry.topLevelBoneName() ?: return emptyList()

            return listOf(
                EffectAttachment(PlayerModelBone.ROOT, fallbackRoot, buildBone(fallbackRoot)),
            )
        }
    }
}
