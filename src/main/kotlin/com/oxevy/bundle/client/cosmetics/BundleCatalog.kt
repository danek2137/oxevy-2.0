package com.oxevy.bundle.client.cosmetics

import com.oxevy.bundle.libs.ktor.client.call.body
import com.oxevy.bundle.libs.ktor.client.request.get
import com.oxevy.bundle.libs.ktor.client.request.parameter
import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.responses.BundleInfo
import com.oxevy.bundle.client.network.http.responses.BundleSearchResponse
import com.oxevy.bundle.client.network.http.responses.BundleViewResponse
import com.oxevy.bundle.client.utils.runSuspendCatching

class FeaturedBundle(val info: BundleInfo, val cosmetics: List<Int>, val emotes: List<Int>)

object BundleCatalog {
    private val LOGGER = LogManager.getLogger()

    const val MAX_PAGE_SIZE = 100

    suspend fun search(
        page: Int = 1,
        perPage: Int = 50,
        text: String? = null,
    ): Result<BundleSearchResponse> = runSuspendCatching {
        OxevyBundleClient.HTTP.get("${OxevyBundleConfig.apiUrl}/bundles/search") {
            parameter("page", page.coerceAtLeast(1))
            parameter("nb", perPage.coerceIn(1, MAX_PAGE_SIZE))
            if (!text.isNullOrBlank()) parameter("text", text)
        }.body<BundleSearchResponse>()
    }.onFailure { LOGGER.error("Failed to search bundles", it) }

    suspend fun view(id: Int): Result<BundleViewResponse> = runSuspendCatching {
        OxevyBundleClient.HTTP.get("${OxevyBundleConfig.apiUrl}/bundles/view/$id").body<BundleViewResponse>()
    }.onFailure { LOGGER.error("Failed to view bundle {}", id, it) }

    suspend fun featured(): FeaturedBundle? {
        val info = search(perPage = MAX_PAGE_SIZE).getOrNull()?.bundles?.firstOrNull { it.purchasable } ?: return null
        val contents = view(info.id).getOrNull() ?: return null
        return FeaturedBundle(info, contents.cosmetics, contents.emotes)
    }
}
