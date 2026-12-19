package com.oxevy.bundle.api.lobby

import net.minecraft.world.level.Level
import org.jetbrains.annotations.ApiStatus
import com.oxevy.bundle.client.lobby.LobbyEvents
import com.oxevy.bundle.client.lobby.LobbyScene
import java.util.Optional

@ApiStatus.Experimental
object LobbyApi {
    const val API_VERSION = 1

    @JvmStatic
    fun isAvailable(): Boolean = LobbyScene.available()

    @JvmStatic
    fun phase(): LobbyPhase = LobbyScene.apiPhase()

    @JvmStatic
    fun addListener(listener: LobbyListener) {
        LobbyEvents.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: LobbyListener) {
        LobbyEvents.remove(listener)
    }

    @JvmStatic
    fun isLobbyLevel(level: Level?): Boolean = LobbyScene.isSceneLevel(level)

    @JvmStatic
    fun isRendering(): Boolean = LobbyScene.terrainActive()

    @JvmStatic
    fun isBuilding(): Boolean = LobbyScene.building

    @JvmStatic
    fun state(): Optional<LobbyState> = Optional.ofNullable(LobbyScene.state())

    @JvmStatic
    fun isSceneAvailable(sceneId: String): Boolean = LobbyScene.findScene(sceneId) != null

    @JvmStatic
    fun start(sceneId: String, inputs: LobbyInputs, mode: LobbyMode): Optional<LobbyHandle> =
        Optional.ofNullable(LobbyScene.startSession(sceneId, inputs, mode))
}
