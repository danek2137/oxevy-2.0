package com.oxevy.bundle.client.lobby.shader

//? if iris {
import com.oxevy.bundle.compat.Mods
import com.oxevy.bundle.compat.iris.IrisProbe
//?}
import com.oxevy.bundle.client.lobby.LOBBY_LOGGER

enum class Capability { LOBBY_PIPELINE, SSBO_GUARD, TERRAIN_REVEAL, WAVE_UNIFORM, DEPTH_MODEL }

enum class DepthModel { FORWARD, REVERSE, UNKNOWN }

interface LobbyShaderBridge {
    val capabilities: Set<Capability>
    fun packActive(): Boolean
    fun engagedThisFrame(): Boolean
    fun prewarm()
    fun release()
    fun revealInTerrain(): Boolean
    fun ringInPost(): Boolean
    fun depthModel(): DepthModel
    fun packDepthOfField(): Boolean
}

object NoBridge : LobbyShaderBridge {
    override val capabilities: Set<Capability> = emptySet()
    override fun packActive(): Boolean = false
    override fun engagedThisFrame(): Boolean = false
    override fun prewarm() {}
    override fun release() {}
    override fun revealInTerrain(): Boolean = false
    override fun ringInPost(): Boolean = false
    override fun depthModel(): DepthModel = DepthModel.UNKNOWN
    override fun packDepthOfField(): Boolean = false
}

object LobbyShaderBridges {
    @JvmStatic
    val current: LobbyShaderBridge by lazy {
        val probed = runCatching { probe() }
            .onFailure { LOBBY_LOGGER.warn("Shader bridge probe failed, lobby uses no shader bridge", it) }
            .getOrNull()
        probed ?: NoBridge
    }

    private fun probe(): LobbyShaderBridge? {
        //? if iris {
        if (Mods.iris) return IrisProbe.bridge()
        //?}
        return null
    }
}
