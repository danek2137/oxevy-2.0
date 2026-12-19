package com.oxevy.bundle.client.network.p2p

import com.oxevy.bundle.client.network.eos.EosProductUserId
import java.net.SocketAddress

internal data class EosVoicechatAddress(val remote: EosProductUserId) : SocketAddress()
