package com.oxevy.bundle.client.gui

/**
 * Runtime-configurable logo source. Point this at any GitHub raw PNG to change
 * the menu logo without rebuilding the mod.
 *
 * Override with -Doxevy.logo.url=<url> or OXEVY_LOGO_URL=<url>.
 */
object RemoteLogo {
    const val DEFAULT_URL =
        "https://raw.githubusercontent.com/danek123321/oxevy-2.0/main/oxevy-logo-transparent.png"

    val url: String by lazy {
        listOf(
            System.getProperty("oxevy.logo.url"),
            System.getenv("OXEVY_LOGO_URL"),
        ).firstNotNullOfOrNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } } ?: DEFAULT_URL
    }
}
