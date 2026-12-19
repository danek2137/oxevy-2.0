package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.OxevyBundleConstants
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.CreateSessionRequest
import com.oxevy.bundle.client.network.http.responses.SessionInvite
import com.oxevy.bundle.client.network.http.responses.SessionResponse
import com.oxevy.bundle.client.network.http.responses.UpdateSessionRequest
import com.oxevy.bundle.client.utils.runSuspendCatching

object SessionsApi {
    suspend fun create(eosSessionId: String? = null): Result<SessionResponse> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/sessions") {
            contentType(ContentType.Application.Json)
            setBody(CreateSessionRequest(eosSessionId, OxevyBundleConstants.MINECRAFT_VERSION, OxevyBundleConstants.LOADER))
        }

    suspend fun updateEosSessionId(sessionId: String, eosSessionId: String): Result<SessionResponse> =
        OxevyBundleClient.HTTP.patchBodyAuthorized("${OxevyBundleConfig.apiUrl}/sessions/$sessionId") {
            contentType(ContentType.Application.Json)
            setBody(UpdateSessionRequest(eosSessionId))
        }

    suspend fun close(sessionId: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/sessions/$sessionId")
        Unit
    }

    suspend fun invite(sessionId: String, player: String): Result<SessionInvite> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/sessions/$sessionId/invites/$player")

    suspend fun incomingInvites(): Result<List<SessionInvite>> =
        OxevyBundleClient.HTTP.getBodyAuthorized("${OxevyBundleConfig.apiUrl}/sessions/invites/incoming")

    suspend fun acceptInvite(inviteId: Int): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/sessions/invites/$inviteId/accept")
        Unit
    }

    suspend fun declineInvite(inviteId: Int): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/sessions/invites/$inviteId/decline")
        Unit
    }
}
