package com.oxevy.bundle.client.network.http.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CosmeticList(@SerialName("cosmetics") val contents: List<CosmeticGroupResponse>)
