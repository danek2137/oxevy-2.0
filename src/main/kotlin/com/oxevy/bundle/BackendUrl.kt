package com.oxevy.bundle

enum class BackendUrl(private val defaultUrl: String) {
    PRODUCTION("https://oxevy-backend.daneq.workers.dev"),
    STAGING("https://plus-staging.polyfrost.org"),
    LOCAL("http://localhost:8080");

    val url: String get() = OVERRIDE ?: defaultUrl

    override fun toString(): String {
        return url
    }

    companion object {
        private val OVERRIDE: String? by lazy {
            listOf(
                System.getProperty("oxevy.backend.url"),
                System.getenv("OXEVY_BACKEND_URL"),
                System.getProperty("oxevybundle.apiUrl"), // legacy override
            ).firstNotNullOfOrNull { it?.trim()?.takeIf { s -> s.isNotEmpty() }?.trimEnd('/') }
        }
    }
}
