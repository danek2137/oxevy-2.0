package com.oxevy.bundle.events

import org.polyfrost.oneconfig.api.event.v1.events.Event
import com.oxevy.bundle.client.network.websocket.ClientboundPacket

class WebSocketMessage(val packet: ClientboundPacket) : Event