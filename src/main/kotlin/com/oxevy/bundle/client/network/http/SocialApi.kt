package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.BlockedPlayer
import com.oxevy.bundle.client.network.http.responses.Friend
import com.oxevy.bundle.client.network.http.responses.FriendRequest
import com.oxevy.bundle.client.utils.runSuspendCatching

object SocialApi {
    suspend fun friendsPage(cursor: String?): Result<CursorPage<Friend>> =
        OxevyBundleClient.HTTP.pageAuthorized("${OxevyBundleConfig.apiUrl}/v1/social/friends", cursor)

    suspend fun removeFriend(player: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/social/friends/$player")
        Unit
    }

    suspend fun incomingRequestsPage(cursor: String?): Result<CursorPage<FriendRequest>> =
        OxevyBundleClient.HTTP.pageAuthorized("${OxevyBundleConfig.apiUrl}/v1/social/requests/incoming", cursor)

    suspend fun outgoingRequestsPage(cursor: String?): Result<CursorPage<FriendRequest>> =
        OxevyBundleClient.HTTP.pageAuthorized("${OxevyBundleConfig.apiUrl}/v1/social/requests/outgoing", cursor)

    suspend fun sendRequest(player: String): Result<FriendRequest?> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/social/requests/$player")

    suspend fun acceptRequest(id: Int): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/social/requests/$id/accept")
        Unit
    }

    suspend fun declineRequest(id: Int): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/social/requests/$id/decline")
        Unit
    }

    suspend fun cancelRequest(id: Int): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/social/requests/$id")
        Unit
    }

    suspend fun blockedPage(cursor: String?): Result<CursorPage<BlockedPlayer>> =
        OxevyBundleClient.HTTP.pageAuthorized("${OxevyBundleConfig.apiUrl}/v1/social/blocked", cursor)

    suspend fun block(player: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.postAuthorized("${OxevyBundleConfig.apiUrl}/social/blocked/$player")
        Unit
    }

    suspend fun unblock(player: String): Result<Unit> = runSuspendCatching {
        OxevyBundleClient.HTTP.deleteAuthorized("${OxevyBundleConfig.apiUrl}/social/blocked/$player")
        Unit
    }
}
