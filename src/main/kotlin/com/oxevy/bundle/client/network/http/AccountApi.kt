package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.plugins.ClientRequestException
import com.oxevy.bundle.libs.ktor.client.plugins.ServerResponseException
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.client.statement.bodyAsText
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.HttpMethod
import com.oxevy.bundle.libs.ktor.http.HttpStatusCode
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.libs.ktor.http.isSuccess
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import com.oxevy.bundle.client.network.http.responses.LinkedAccountInfo
import com.oxevy.bundle.client.network.http.responses.PlayerStatus
import com.oxevy.bundle.client.network.http.responses.PlayerStatusBody
import com.oxevy.bundle.client.network.http.responses.StartLinkResponse
import com.oxevy.bundle.client.utils.runSuspendCatching

@Serializable
private data class LinkPuidRequest(@SerialName("product_user_id") val productUserId: String)

object AccountApi {
    suspend fun linkPuid(productUserId: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/account/link-puid") {
            contentType(ContentType.Application.Json)
            setBody(LinkPuidRequest(productUserId))
        }
        Unit
    }

    suspend fun status(): Result<PlayerStatus> =
        OxevyBundleClient.HTTP.getBodyAuthorized<PlayerStatusBody>("${OxevyBundleConfig.apiUrl}/account/status").map { it.status }

    suspend fun setStatus(status: PlayerStatus): Result<Unit> = runSuspendCatching {
        val response = OxevyBundleClient.HTTP.requestAuthorized("${OxevyBundleConfig.apiUrl}/account/status", HttpMethod.Put) {
            contentType(ContentType.Application.Json)
            setBody(PlayerStatusBody(status))
        }
        check(response.status.isSuccess()) { "HTTP ${response.status.value}: ${response.bodyAsText()}" }
    }

    suspend fun links(): Result<List<LinkedAccountInfo>> =
        OxevyBundleClient.HTTP.getBodyAuthorized<List<LinkedAccountInfo>>("${OxevyBundleConfig.apiUrl}/account/links")

    suspend fun startDiscordLink(): Result<String> =
        OxevyBundleClient.HTTP.postBodyAuthorized<StartLinkResponse>("${OxevyBundleConfig.apiUrl}/account/links/discord").map { it.url }

    suspend fun unlink(provider: String): Result<Unit> = runSuspendCatching {
        val response = OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/account/links/$provider")
        if (!response.status.isSuccess() && response.status != HttpStatusCode.NotFound) {
            val text = response.bodyAsText()
            throw if (response.status.value >= 500) ServerResponseException(response, text) else ClientRequestException(response, text)
        }
    }
}
