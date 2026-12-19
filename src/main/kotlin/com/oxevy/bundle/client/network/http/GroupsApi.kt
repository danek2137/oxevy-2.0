package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.request.parameter
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.CreateGroupRequest
import com.oxevy.bundle.client.network.http.responses.EditGroupMessageRequest
import com.oxevy.bundle.client.network.http.responses.GroupMessage
import com.oxevy.bundle.client.network.http.responses.GroupSummary
import com.oxevy.bundle.client.network.http.responses.SendGroupMessageRequest
import com.oxevy.bundle.client.social.ChatIdentity.applyActAs
import com.oxevy.bundle.client.utils.runSuspendCatching

object GroupsApi {
    suspend fun listPage(cursor: String?): Result<CursorPage<GroupSummary>> =
        OxevyBundleClient.HTTP.pageAuthorized("${OxevyBundleConfig.apiUrl}/v1/groups", cursor) { applyActAs() }

    suspend fun delegations(): Result<List<String>> =
        OxevyBundleClient.HTTP.getBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/delegations")

    suspend fun openDirectMessage(player: String): Result<GroupSummary> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/dm/$player")

    suspend fun createGroup(name: String, members: List<String>): Result<GroupSummary> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups") {
            contentType(ContentType.Application.Json)
            setBody(CreateGroupRequest(name, members))
        }

    suspend fun addMember(groupId: Int, player: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/members/$player")
        Unit
    }

    suspend fun removeMember(groupId: Int, player: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/members/$player")
        Unit
    }

    suspend fun messages(groupId: Int, before: Long? = null, limit: Long? = null): Result<List<GroupMessage>> =
        OxevyBundleClient.HTTP.getBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/messages") {
            applyActAs()
            if (before != null) parameter("before", before)
            if (limit != null) parameter("limit", limit)
        }

    suspend fun sendMessage(groupId: Int, content: String, idempotencyKey: String? = null): Result<GroupMessage> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/messages") {
            applyActAs()
            contentType(ContentType.Application.Json)
            setBody(SendGroupMessageRequest(content, idempotencyKey))
        }

    suspend fun editMessage(groupId: Int, messageId: Long, content: String): Result<GroupMessage> =
        OxevyBundleClient.HTTP.patchBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/messages/$messageId") {
            applyActAs()
            contentType(ContentType.Application.Json)
            setBody(EditGroupMessageRequest(content))
        }

    suspend fun deleteMessage(groupId: Int, messageId: Long): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/messages/$messageId") { applyActAs() }
        Unit
    }

    suspend fun markRead(groupId: Int, messageId: Long): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/read/$messageId") { applyActAs() }
        Unit
    }

    suspend fun claim(groupId: Int): Result<GroupSummary> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/groups/$groupId/claim") { applyActAs() }
}
