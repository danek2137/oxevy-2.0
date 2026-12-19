package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.SpecialChatStatus
import com.oxevy.bundle.client.social.ChatIdentity.applyActAs

object SpecialChatApi {
    suspend fun status(): Result<SpecialChatStatus> =
        OxevyBundleClient.HTTP.getBodyAuthorized("${OxevyBundleConfig.apiUrl}/special-chat") { applyActAs() }
}
