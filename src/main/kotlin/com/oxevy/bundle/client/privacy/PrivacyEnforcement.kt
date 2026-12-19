package com.oxevy.bundle.client.privacy

import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.OxevyBundleSentry
import com.oxevy.bundle.client.featured.FeaturedServers
import com.oxevy.bundle.client.features.BadMods
import com.oxevy.bundle.client.network.p2p.P2PSessionManager
import com.oxevy.bundle.client.network.websocket.PolyConnection
import com.oxevy.bundle.privacy.PrivacyConsent
import java.util.concurrent.atomic.AtomicBoolean

object PrivacyEnforcement {
    private val LOGGER = LogManager.getLogger("Oxevy bundle/Privacy")

    private val syncing = AtomicBoolean(false)

    private val bootstrapped = AtomicBoolean(false)

    fun apply() {
        val allowed = PrivacyConsent.allowsOnlineServices()
        LOGGER.info(
            "Applying privacy consent: state={}, launcherManaged={}, onlineServices={}",
            PrivacyConsent.state(),
            PrivacyConsent.managedByLauncher,
            if (allowed) "enabled" else "disabled",
        )
        if (allowed) OxevyBundleSentry.initialize() else OxevyBundleSentry.shutdown()
        PolyConnection.applyConsent()
        P2PSessionManager.applyConsent()
        FeaturedServers.applyConsent()

        if (allowed) {
            if (bootstrapped.compareAndSet(false, true)) {
                LOGGER.info("Consent granted; bootstrapping Oxevy bundle online services.")
                OxevyBundleClient.refreshCosmetics()
            }
            BadMods.checkAsync()
        } else {
            bootstrapped.set(false)
        }
    }

    fun syncConfig() {
        syncing.set(true)
        try {
            OxevyBundleConfig.acceptedLegalTerms = PrivacyConsent.allowsOnlineServices()
        } finally {
            syncing.set(false)
        }
    }

    fun onConfigChanged(accepted: Boolean) {
        if (syncing.get()) return
        if (accepted == PrivacyConsent.allowsOnlineServices()) return
        if (accepted) PrivacyConsent.accept() else PrivacyConsent.decline()
        apply()
    }

    fun acceptDocuments(terms: Int, privacy: Int) {
        PrivacyConsent.accept(terms, privacy)
        syncConfig()
        apply()
    }
}
