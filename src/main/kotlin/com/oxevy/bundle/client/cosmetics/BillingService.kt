package com.oxevy.bundle.client.cosmetics

import com.oxevy.bundle.libs.ktor.client.plugins.ClientRequestException
import com.oxevy.bundle.libs.ktor.client.request.setBody
import com.oxevy.bundle.libs.ktor.http.ContentType
import com.oxevy.bundle.libs.ktor.http.HttpStatusCode
import com.oxevy.bundle.libs.ktor.http.contentType
import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.http.getBodyAuthorized
import com.oxevy.bundle.client.network.http.postBodyAuthorized
import com.oxevy.bundle.client.network.http.responses.CreateCheckoutRequest
import com.oxevy.bundle.client.network.http.responses.CreateCheckoutResponse
import com.oxevy.bundle.client.network.http.responses.TransactionInfo
import com.oxevy.bundle.client.network.http.responses.TransactionsResponse
import com.oxevy.bundle.client.utils.ClientPlatform

object BillingService {
    private val LOGGER = LogManager.getLogger()

    class AlreadyOwnedException(message: String) : Exception(message)

    enum class CheckoutOutcome { Opened, Completed }

    suspend fun createCheckout(productIds: List<String>): Result<CreateCheckoutResponse> {
        val products = productIds.filter { it.isNotBlank() }
        if (products.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nothing to check out"))
        }
        val player = ClientPlatform.localPlayerUuid().toString()
        val result = OxevyBundleClient.HTTP.postBodyAuthorized<CreateCheckoutResponse>(
            "${OxevyBundleConfig.apiUrl}/v1/checkout/create",
        ) {
            contentType(ContentType.Application.Json)
            setBody(CreateCheckoutRequest(player = player, products = products))
        }

        val error = result.exceptionOrNull() ?: return result
        alreadyOwned(error)?.let { message ->
            LOGGER.info("Checkout refused by the backend: {}", message)
            return Result.failure(AlreadyOwnedException(message))
        }
        LOGGER.error("Failed to create checkout", error)
        return result
    }

    private fun alreadyOwned(error: Throwable): String? {
        val conflict = error as? ClientRequestException ?: return null
        if (conflict.response.status != HttpStatusCode.Conflict) return null
        return conflict.message.substringAfter("Text: \"", "").substringBeforeLast('"')
            .takeIf { it.isNotBlank() }
            ?: "You already own this item."
    }

    suspend fun checkoutAndOpen(productIds: List<String>): Result<CheckoutOutcome> =
        createCheckout(productIds).map { response ->
            if (response.completed) {
                OxevyBundleClient.refreshCosmetics()
                CheckoutOutcome.Completed
            } else {
                ClientPlatform.openUri(response.url)
                CheckoutOutcome.Opened
            }
        }

    suspend fun fetchTransactions(): Result<List<TransactionInfo>> =
        OxevyBundleClient.HTTP
            .getBodyAuthorized<TransactionsResponse>("${OxevyBundleConfig.apiUrl}/transactions/player")
            .map { it.transactions.sortedByDescending { tx -> tx.id } }
            .onFailure { LOGGER.error("Failed to fetch transactions", it) }
}
