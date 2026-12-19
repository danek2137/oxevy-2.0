package com.oxevy.bundle

import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory
import java.util.Properties

object OxevyBundleConstants {
    const val ID = "oxevybundle"
    const val NAME = "Oxevy bundle"

    val IS_DEV_ENV: Boolean = FabricLoader.getInstance().isDevelopmentEnvironment

    val IS_TESTER: Boolean = OxevyBundleConstants::class.java.getResourceAsStream("/oxevybundle-tester.properties")
        ?.use { stream -> Properties().apply { load(stream) }.getProperty("tester")?.trim().toBoolean() }
        ?: false

    init {
        if (IS_TESTER) {
            LoggerFactory.getLogger(ID).info("Tester build: using the staging backend and the testing EOS app")
        }
    }

    val VERSION: String = FabricLoader.getInstance()
        .getModContainer(ID)
        .map { it.metadata.version.friendlyString }
        .orElse("unknown")

    val MINECRAFT_VERSION: String = FabricLoader.getInstance()
        .getModContainer("minecraft")
        .map { it.metadata.version.friendlyString }
        .orElse("unknown")

    //? if ornithe {
    /*const val LOADER = "ornithe"
    *///?} else {
    const val LOADER = "fabric"
    //?}

    const val DISCORD_URL = "https://discord.com/channels/1570584531348488242/1570584532825014367"
    const val DISCORD_OAUTH_AUTHORIZE_URL = "https://discord.com/oauth2/authorize?client_id=1503936816305143819"
}
