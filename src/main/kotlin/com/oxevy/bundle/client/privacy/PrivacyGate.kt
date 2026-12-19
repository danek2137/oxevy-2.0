package com.oxevy.bundle.client.privacy

import com.oxevy.bundle.libs.ktor.client.plugins.api.createClientPlugin
import com.oxevy.bundle.libs.ktor.http.Url
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.privacy.PrivacyConsent

class OnlineServicesDisabledException(url: String) : IllegalStateException(
    "Oxevy bundle online features are disabled (Terms of Service / Privacy Policy not accepted): $url",
) {
    override fun fillInStackTrace(): Throwable = this
}

private const val POLYFROST_DOMAIN = "polyfrost.org"

fun isPolyfrostHost(host: String, backendHost: String?): Boolean {
    val normalized = host.lowercase().trimEnd('.')
    if (normalized == backendHost?.lowercase()?.trimEnd('.')) return true
    return normalized == POLYFROST_DOMAIN || normalized.endsWith(".$POLYFROST_DOMAIN")
}

private fun backendHost(): String? =
    runCatching { Url(OxevyBundleConfig.apiUrl.url).host }.getOrNull()

val PrivacyGate = createClientPlugin("OxevyBundlePrivacyGate") {
    onRequest { request, _ ->
        if (!isPolyfrostHost(request.url.host, backendHost())) return@onRequest
        if (!PrivacyConsent.allowsOnlineServices()) {
            throw OnlineServicesDisabledException(request.url.buildString())
        }
    }
}
