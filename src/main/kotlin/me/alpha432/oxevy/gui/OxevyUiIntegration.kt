@file:OptIn(ExperimentalOneConfigUiApi::class)

package me.alpha432.oxevy.gui

import androidx.compose.runtime.Composable
import net.minecraft.client.gui.screens.TitleScreen
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSources
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.ModCardIcons
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.components.ProvidePopupSounds
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.oneconfig.internal.ThemeConfig
import org.polyfrost.oneconfig.internal.OneConfigConfig
import com.oxevy.bundle.client.gui.MainMenuReplacement
import com.oxevy.bundle.client.gui.ModpackChangelog
import com.oxevy.bundle.client.gui.OxevyBundleCosmeticsScreen
import com.oxevy.bundle.client.gui.OxevyBundleLobbyScreen
import com.oxevy.bundle.client.gui.lobbyshell.LobbyPage
import com.oxevy.bundle.client.gui.screens.settings.SettingsMemory
import com.oxevy.bundle.client.utils.ClientPlatform

object OxevyUiIntegration {
    private const val BRAND_LOGO = "assets/oxevybundle/brand/oxevylogo.svg"
    private const val BRAND_LOGO_BOX = "assets/oxevybundle/brand/oxevybox.svg"
    private const val MOD_ICONS = "assets/oxevybundle/modicons/"

    private val modIcons = setOf(
        "betterhurtcam", "betternightvision", "betterscreens", "blur", "confirmdisconnect", "countdown", "crosshairtweaks",
        "custom-block-highlight", "droppeditemtweaks", "fastquit", "fovchanger", "freelook", "gammautils", "itemphysiclite",
        "lambdynlights", "mountopacity", "numericalenchantments", "overlaytweaks", "polydium", "rendertweaks", "sciophobia",
        "scrolltweaks", "shaketweaks", "shieldstatus", "simplenickhider", "smoothskies", "tipper", "tooltipscroll",
        "waveycapes", "zoomify",
    )

    private val wardrobePage = object : OneConfigPage(
        "oxevybundle:wardrobe",
        PageText.translatable("oxevybundle.page.wardrobe", "Wardrobe"),
        "assets/oxevybundle/ico/stars.svg",
        PageGroup.PERSONALIZATION,
    ) {
        override val order: Int get() = 150

        @Composable
        override fun Content() = ProvidePopupSounds(false) { OxevyBundleCosmeticsScreen() }
    }

    fun register() {
        if (OneConfigPages.byId(wardrobePage.id) == null) OneConfigPages.register(wardrobePage)
        ModCardIcons.register { modId, defaultIcon -> modCardIcon(modId, defaultIcon) }
        ChangelogSources.register(ModpackChangelog)
        OneConfigTheme.overrideLogo(BRAND_LOGO)
        forceOxevyAccent()
        rebrandConfigTrees()
        // every Oxevy bundle card gets the box logo instead of the placeholder
        runCatching {
            ConfigManager.active().trees()
                .filter { it.id != null && (it.id == "oxevybundle.json" || it.id.startsWith("oxevybundle-")) }
                .forEach { it.addMetadata("icon_path", BRAND_LOGO_BOX) }
        }
    }

    @JvmStatic
    fun openCosmetics() = OneConfigUI.open(wardrobePage)

    fun openCosmeticsFromKeybind() {
        val screen = ClientPlatform.currentScreen()
        if (screen is OxevyBundleLobbyScreen) {
            screen.showPage(LobbyPage.Wardrobe)
        } else if (screen == null || screen is TitleScreen || MainMenuReplacement.isMenu(screen)) {
            openCosmetics()
        }
    }

    @JvmStatic
    fun openSettings() = OneConfigUI.open().also { forceOxevyAccent() }

    fun openSettingsReturning() = openReturning { OneConfigUI.open() }.also { forceOxevyAccent() }

    fun openClickGui() {
        val page = OxevyModuleBridge.clickGuiPage()
        forceOxevyAccent()
        if (page != null) openReturning { OneConfigUI.open(page) } else openSettingsReturning()
    }

    /**
     * OneConfig loads its stored (blue) accent after our entrypoint runs, so the
     * green is re-applied every time the UI opens — after the theme has loaded.
     */
    private var uiScaled = false

    private fun forceOxevyAccent() {
        rebrandConfigTrees()
        runCatching {
            if (!uiScaled) {
                uiScaled = true
                ThemeConfig.uiScale = 85f // smaller menu: three module cards fit per row
            }
            ThemeConfig.accentColor = PolyColor(0xFF05B473.toInt())
            ThemeConfig.INSTANCE?.save()
        }
        // delete the Changelog page from the About menu (runs after builtins register)
        runCatching {
            net.minecraft.client.Minecraft.getInstance().execute {
                OneConfigPages.unregister("oneconfig:changelog")
            }
        }
    }

    /** Rebrand the OneConfig trees to Oxevy and remove its quick-search/duplicate keybinds. */
    private fun rebrandConfigTrees() {
        runCatching {
            // setReferential fires the config callbacks that unregister live keybinds;
            // assigning keyCodes directly would leave KeybindManager's registered copy bound.
            val unbound = OneConfigKeybind(intArrayOf(), null, KeyModifiers.NONE, 0L) { true }
            ConfigManager.active().trees().forEach { tree ->
                when (tree.id) {
                    "oneconfig.json" -> {
                        tree.addMetadata("mod_card_title", "Oxevy")
                        val keybinds = listOf("oneConfigKeybind", "minimalMenuKeybind", "searchKeybind")
                        keybinds.forEach { id ->
                            @Suppress("UNCHECKED_CAST")
                            (tree.getProp(id) as? Property<Any?>)?.setReferential(unbound)
                        }
                        OneConfigConfig.instantSearch = false
                        (keybinds + listOf("instantSearch", "animateSearchResults", "searchDistance"))
                            .forEach(tree::remove)
                    }
                    "oxevybundle.json" -> tree.addMetadata("mod_card_title", "Oxevy")
                }
            }
        }
    }

    private fun openReturning(open: () -> Unit) {
        val host = ClientPlatform.currentScreen()?.takeUnless { OneConfigUI.isOneConfigScreen(it) }
        SettingsMemory.openReturningTo(host, open)
    }

    private fun modCardIcon(modId: String, defaultIcon: String?): String? {
        val id = when (val base = modId.replaceFirst(Regex("(v\\d+)?\\.(json|toml)$"), "")) {
            "fullbright", "polyfullbright" -> "gammautils"
            "legacy_waveycapes" -> "waveycapes"
            "tntcountdown" -> "countdown"
            "itemphysicliteconfig.mixins", "oitemphysic" -> "itemphysiclite"
            "hypixelautotip" -> "tipper"
            else -> base
        }
        if (id.startsWith("oxevybundle")) return MOD_ICONS + "oxevybundle.svg"
        return if (id in modIcons) "$MOD_ICONS$id.svg" else defaultIcon
    }
}
