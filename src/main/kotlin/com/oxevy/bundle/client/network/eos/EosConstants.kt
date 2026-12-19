package com.oxevy.bundle.client.network.eos

import com.oxevy.bundle.OxevyBundleConstants
import com.oxevy.bundle.client.OxevyBundleConfig

object EosConstants {
    const val PRODUCT_NAME: String = "Oxevy bundle"
    const val PRODUCT_VERSION: String = "1.0"
}

enum class EosMode(
    val productId: String,
    val sandboxId: String,
    val deploymentId: String,
    val clientId: String,
    val clientSecret: String,
) {
    PRODUCTION(
        productId = "3774d3770b4c4916906ed1310569d0ee",
        sandboxId = "0252e4189b164c99a77f003a480de421",
        deploymentId = "ab8c03bb3ebe466bafd1e582ac7108bf",
        clientId = "xyza7891XFP78K2vtpBWeLGXFQEedMAG",
        clientSecret = "eGCQm/BRN7j3OA+E4l+irrFsXPzIybMD4gXB+V5graQ",
    ),
    TESTING(
        productId = "d15c21eafb304dc5a53ad6d08c39f370",
        sandboxId = "f7f54e093c944f31992f6fbea65a5d62",
        deploymentId = "d4bce4f9c8d948a49bfbc2ed778c1577",
        clientId = "xyza7891lRRPANUx4UBvPk7sPQKW4Bj3",
        clientSecret = "Yg0LrWERplfk73bGx4UObG2Rt+sqRRYbIZyPpmIZeBw",
    );

    companion object {
        private const val STAGING_URL = "https://plus-staging.polyfrost.org"

        val current: EosMode
            get() = when (System.getProperty("oxevybundle.eosMode")?.trim()?.lowercase()) {
                "production" -> PRODUCTION
                "testing" -> TESTING
                else -> if (OxevyBundleConstants.IS_TESTER || OxevyBundleConfig.apiUrl.url == STAGING_URL) TESTING else PRODUCTION
            }
    }
}
