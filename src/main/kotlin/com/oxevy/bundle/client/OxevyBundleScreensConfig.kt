package com.oxevy.bundle.client

import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.annotations.Include
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import com.oxevy.bundle.OxevyBundleConstants

object OxevyBundleScreensConfig : Config(
    "${OxevyBundleConstants.ID}-screens.json",
    "Screens (Oxevy bundle)",
    Category.OTHER,
) {
    @JvmStatic
    @Switch(
        title = "Settings",
        description = "Uses Oxevy bundle's settings, controls and resource packs pages.",
        subcategory = "Screens",
    )
    var customSettings = false

    @JvmStatic
    @Switch(
        title = "Create and edit world",
        description = "Uses Oxevy bundle's screens for making and editing worlds.",
        subcategory = "Screens",
    )
    var customWorlds = true

    @JvmStatic
    @Switch(
        title = "Connecting",
        description = "Uses Oxevy bundle's screens while joining and leaving servers and worlds.",
        subcategory = "Screens",
    )
    var customConnecting = true

    @JvmStatic
    //? if > 1.8.9 {
    @Switch(
        title = "Realms",
        description = "Uses Oxevy bundle's Realms screens.",
        subcategory = "Screens",
    )
    //?} else {
    /*@Include
    *///?}
    var customRealms = true

    @JvmStatic
    //? if = 1.8.9 {
    /*@Switch(
        title = "Modern Options layout",
        description = "Lays out the vanilla Options screen like newer versions do. Turn it off to keep it centered like 1.8.9.",
        subcategory = "Screens",
    )
    *///?} else {
    @Include
    //?}
    var modernOptionsLayout = true

    @JvmStatic @Include
    var onboardingAsked = false

    @JvmStatic @Include
    var vanillaHintShows = 0

    init {
        preload()
    }
}
