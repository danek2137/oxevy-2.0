package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.request.parameter
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.GlobalChatMessage
import com.oxevy.bundle.client.network.http.responses.SendGlobalChatMessageRequest

object GlobalChatApi {
    suspend fun history(before: Long? = null, limit: Long? = null): Result<List<GlobalChatMessage>> =
        OxevyBundleClient.HTTP.getBodyAuthorized("${OxevyBundleConfig.apiUrl}/chat/global") {
            if (before != null) parameter("before", before)
            if (limit != null) parameter("limit", limit)
        }

    suspend fun send(content: String): Result<GlobalChatMessage> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/chat/global") {
            contentType(ContentType.Application.Json)
            setBody(SendGlobalChatMessageRequest(content))
        }
}
