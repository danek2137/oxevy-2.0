package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.plugins.ClientRequestException
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.HttpStatusCode
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.PlayerLookupResponse
import com.oxevy.bundle.client.network.http.responses.ResolvePlayersRequest
import com.oxevy.bundle.client.network.http.responses.ResolvePlayersResponse

object PlayersApi {
    suspend fun resolve(ids: List<String>): Result<Map<String, String>> =
        OxevyBundleClient.HTTP.postBodyAuthorized<ResolvePlayersResponse>("${OxevyBundleConfig.apiUrl}/players/resolve") {
            contentType(ContentType.Application.Json)
            setBody(ResolvePlayersRequest(ids))
        }.map { response -> response.players.associate { it.id to it.username } }

    suspend fun lookupByUsername(username: String): Result<String?> =
        OxevyBundleClient.HTTP.getBodyAuthorized<PlayerLookupResponse>("${OxevyBundleConfig.apiUrl}/players/by-username/$username")
            .map<String?, PlayerLookupResponse> { it.id }
            .recoverCatching { error ->
                if (error is ClientRequestException && error.response.status == HttpStatusCode.NotFound) {
                    null
                } else {
                    throw error
                }
            }
}
