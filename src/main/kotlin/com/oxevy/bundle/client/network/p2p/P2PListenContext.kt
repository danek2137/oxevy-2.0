package com.oxevy.bundle.client.network.p2p

import com.oxevy.bundle.client.network.eos.EosP2PSocketId
import com.oxevy.bundle.client.network.eos.EosProductUserId

object P2PListenContext {
    @Volatile private var pendingSocket: EosP2PSocketId? = null
    @Volatile private var localUser: EosProductUserId? = null

    fun setPendingListen(socket: EosP2PSocketId, localUser: EosProductUserId) {
        pendingSocket = socket
        this.localUser = localUser
    }

    fun clearPendingListen() {
        pendingSocket = null
    }

    @JvmStatic
    fun hasPendingListen(): Boolean = pendingSocket != null

    @JvmStatic
    fun consumeSocketOverride(): EosP2PSocketId? {
        val socket = pendingSocket ?: return null
        pendingSocket = null
        return socket
    }

    @JvmStatic
    fun requireLocalUser(): EosProductUserId =
        requireNotNull(localUser) { "P2PListenContext.setPendingListen must be called before a listen redirect fires" }
}
