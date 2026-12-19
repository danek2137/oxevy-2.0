package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.call.body
import com.oxevy.bundle.libs.ktor.client.plugins.ResponseException
import com.oxevy.bundle.libs.ktor.client.request.HttpRequestBuilder
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.client.statement.HttpResponse
import com.oxevy.bundle.libs.ktor.client.statement.bodyAsText
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.HttpMethod
import com.oxevy.bundle.libs.ktor.http.HttpStatusCode
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.libs.ktor.http.isSuccess
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.ApiErrorBody
import com.oxevy.bundle.client.network.http.responses.HostedJoinRequest
import com.oxevy.bundle.client.network.http.responses.Party
import com.oxevy.bundle.client.network.http.responses.PartyAcceptRequest
import com.oxevy.bundle.client.network.http.responses.PartyHardMuteRequest
import com.oxevy.bundle.client.network.http.responses.PartyInvite
import com.oxevy.bundle.client.network.http.responses.PartyInvitePolicy
import com.oxevy.bundle.client.network.http.responses.PartyPlayerRequest
import com.oxevy.bundle.client.network.http.responses.PartySettingsRequest
import com.oxevy.bundle.client.network.http.responses.PartyVoiceMode
import com.oxevy.bundle.client.network.http.responses.SessionInvite
import com.oxevy.bundle.client.network.http.responses.VoicePass
import com.oxevy.bundle.client.network.http.responses.VoiceToken
import com.oxevy.bundle.client.utils.runSuspendCatching

class PartyApiException(val status: Int, val code: String?, message: String?, cause: Throwable? = null) : RuntimeException(message ?: code ?: "HTTP $status", cause)

object PartyApi {
    private val base: String get() = "${OxevyBundleConfig.apiUrl}/v1/party"

    private suspend fun send(path: String, method: HttpMethod, block: HttpRequestBuilder.() -> Unit = {}): HttpResponse {
        val response = try {
            OxevyBundleClient.HTTP.requestAuthorized("$base$path", method, block)
        } catch (exception: ResponseException) {
            val text = runSuspendCatching { exception.response.bodyAsText() }.getOrNull()
            val error = parseError(text) ?: parseError(exception.message?.substringAfter("Text: \"", "")?.removeSuffix("\""))
            throw PartyApiException(exception.response.status.value, error?.error, error?.message, exception)
        }
        if (response.status.isSuccess()) return response
        val error = parseError(runSuspendCatching { response.bodyAsText() }.getOrNull())
        throw PartyApiException(response.status.value, error?.error, error?.message)
    }

    private fun parseError(text: String?): ApiErrorBody? {
        if (text.isNullOrBlank()) return null
        return runCatching { OxevyBundleClient.JSON.decodeFromString(ApiErrorBody.serializer(), text) }.getOrNull()
    }

    private suspend inline fun <reified T> call(path: String, method: HttpMethod, noinline block: HttpRequestBuilder.() -> Unit = {}): Result<T> =
        runSuspendCatching { send(path, method, block).body<T>() }

    private suspend fun unit(path: String, method: HttpMethod, block: HttpRequestBuilder.() -> Unit = {}): Result<Unit> =
        runSuspendCatching { send(path, method, block) }.map { }

    private fun HttpRequestBuilder.json(body: Any) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    suspend fun current(): Result<Party?> = runSuspendCatching {
        val response = send("", HttpMethod.Get)
        if (response.status == HttpStatusCode.NoContent) null else response.body<Party>()
    }

    suspend fun create(voiceMode: PartyVoiceMode? = null, invitePolicy: PartyInvitePolicy? = null): Result<Party> =
        call("", HttpMethod.Post) { json(PartySettingsRequest(voiceMode, invitePolicy)) }

    suspend fun updateSettings(voiceMode: PartyVoiceMode? = null, invitePolicy: PartyInvitePolicy? = null): Result<Party> =
        call("/settings", HttpMethod.Put) { json(PartySettingsRequest(voiceMode, invitePolicy)) }

    suspend fun leave(): Result<Unit> = unit("/leave", HttpMethod.Post)

    suspend fun disband(): Result<Unit> = unit("", HttpMethod.Delete)

    suspend fun transferLeader(player: String): Result<Party> =
        call("/leader", HttpMethod.Post) { json(PartyPlayerRequest(player)) }

    suspend fun kick(player: String): Result<Unit> = unit("/members/$player", HttpMethod.Delete)

    suspend fun setHardMuted(player: String, hardMuted: Boolean): Result<Unit> =
        unit("/members/$player/voice", HttpMethod.Put) { json(PartyHardMuteRequest(hardMuted)) }

    suspend fun invite(player: String): Result<PartyInvite> =
        call("/invites", HttpMethod.Post) { json(PartyPlayerRequest(player)) }

    suspend fun incomingInvites(): Result<List<PartyInvite>> = call("/invites/incoming", HttpMethod.Get)

    suspend fun outgoingInvites(): Result<List<PartyInvite>> = call("/invites/outgoing", HttpMethod.Get)

    suspend fun acceptInvite(id: String, leaveCurrent: Boolean): Result<Party> =
        call("/invites/$id/accept", HttpMethod.Post) { json(PartyAcceptRequest(leaveCurrent)) }

    suspend fun declineInvite(id: String): Result<Unit> = unit("/invites/$id/decline", HttpMethod.Post)

    suspend fun cancelInvite(id: String): Result<Unit> = unit("/invites/$id", HttpMethod.Delete)

    suspend fun voiceToken(): Result<VoiceToken> = call("/voice/token", HttpMethod.Post)

    suspend fun voicePass(): Result<VoicePass> = call("/voice/pass", HttpMethod.Post)

    suspend fun inviteSession(sessionId: String): Result<List<SessionInvite>> = call("/sessions/$sessionId/invite", HttpMethod.Post)

    suspend fun requestHostedJoin(sessionId: String): Result<HostedJoinRequest> = call("/sessions/$sessionId/join-requests", HttpMethod.Post)

    suspend fun allowHostedJoin(requestId: String): Result<Unit> = unit("/join-requests/$requestId/allow", HttpMethod.Post)

    suspend fun denyHostedJoin(requestId: String): Result<Unit> = unit("/join-requests/$requestId/deny", HttpMethod.Post)
}
