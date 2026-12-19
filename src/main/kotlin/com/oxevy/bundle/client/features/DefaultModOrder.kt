@file:OptIn(org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.features

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.ui.v1.ModCardOrder
import java.nio.charset.StandardCharsets

/** Applies the bundled mod order silently; there is no user-facing sort choice. */
object DefaultModOrder {
    private const val RESOURCE = "/assets/oxevybundle/mod-order"
    private val logger = LogManager.getLogger("Oxevy bundle/ModOrder")

    fun initialize() {
        val defaults = bundledOrder()
        if (defaults.isEmpty()) {
            logger.warn("Bundled mod order is missing or empty, leaving Oxevy's order alone")
            return
        }
        ModCardOrder.replace(defaults)
    }

    internal fun bundledOrder(): List<String> =
        runCatching {
            javaClass.getResourceAsStream(RESOURCE)
                ?.bufferedReader(StandardCharsets.UTF_8)
                ?.use { it.readLines() }
                .orEmpty()
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
        }.onFailure { logger.error("Could not read the bundled mod order", it) }.getOrDefault(emptyList())
}
