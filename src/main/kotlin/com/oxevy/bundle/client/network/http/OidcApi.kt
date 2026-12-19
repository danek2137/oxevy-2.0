package com.oxevy.bundle.client.network.http

import com.oxevy.bundle.libs.ktor.client.request.post
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.contentType
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.OidcAuthorizeRequest
import com.oxevy.bundle.client.network.http.responses.OidcAuthorizeResponse
import com.oxevy.bundle.client.network.http.responses.OidcTokenRequest
import com.oxevy.bundle.client.network.http.responses.OidcTokenResponse
import com.oxevy.bundle.client.utils.runSuspendCatching

object OidcApi {
    suspend fun authorize(clientId: String, redirectUri: String, codeChallenge: String): Result<OidcAuthorizeResponse> =
        OxevyBundleClient.HTTP.postBodyAuthorized("${OxevyBundleConfig.apiUrl}/oidc/authorize") {
            contentType(ContentType.Application.Json)
            setBody(OidcAuthorizeRequest(clientId, redirectUri, codeChallenge, "S256"))
        }

    suspend fun token(clientId: String, redirectUri: String, code: String, codeVerifier: String): Result<OidcTokenResponse> = runSuspendCatching {
        OxevyBundleClient.HTTP.post("${OxevyBundleConfig.apiUrl}/oidc/token") {
            contentType(ContentType.Application.Json)
            setBody(OidcTokenRequest(code = code, clientId = clientId, redirectUri = redirectUri, codeVerifier = codeVerifier))
        }.bodyOrThrow()
    }
}
